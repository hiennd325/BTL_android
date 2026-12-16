package com.hiennd325.btl_android.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TaskAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class UpcomingFragment extends Fragment implements TaskAdapter.OnTaskClickListener {

    private static final String KEY_FILTER_MODE = "KEY_FILTER_MODE";
    private static final String KEY_SEARCH_QUERY = "KEY_SEARCH_QUERY";

    private static final int FILTER_ALL = 0;
    private static final int FILTER_7_DAYS = 1;
    private static final int FILTER_UNSCHEDULED = 2;

    private TextView tvUpcomingCount;
    private TextView tvEmptyUpcoming;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private ChipGroup cgFilter;
    private ProgressBar progressLoading;
    private RecyclerView rvTasks;

    private TaskAdapter taskAdapter;
    private DatabaseHelper dbHelper;

    private String todayDate;
    private int filterMode = FILTER_ALL;
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_upcoming, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());
        if (savedInstanceState != null) {
            filterMode = savedInstanceState.getInt(KEY_FILTER_MODE, FILTER_ALL);
            searchQuery = savedInstanceState.getString(KEY_SEARCH_QUERY, "");
        }

        tvUpcomingCount = view.findViewById(R.id.tv_upcoming_count);
        tvEmptyUpcoming = view.findViewById(R.id.tv_empty_upcoming);
        etSearch = view.findViewById(R.id.et_upcoming_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_upcoming_search);
        cgFilter = view.findViewById(R.id.cg_upcoming_filter);
        progressLoading = view.findViewById(R.id.progress_loading);
        rvTasks = view.findViewById(R.id.rv_upcoming_tasks);

        view.findViewById(R.id.btn_upcoming_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(requireContext(), this);
        rvTasks.setAdapter(taskAdapter);

        todayDate = DateUtils.formatDbDate(new Date());
        setupSearch();
        setupFilterChips();
        setupSwipeToDelete();
        loadData();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_FILTER_MODE, filterMode);
        outState.putString(KEY_SEARCH_QUERY, searchQuery);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            todayDate = DateUtils.formatDbDate(new Date());
            loadData();
        }
    }

    private void setupSearch() {
        if (!searchQuery.isEmpty()) {
            etSearch.setText(searchQuery);
        }
        btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString().trim() : "";
                btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                loadData();
            }
        });
        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
    }

    private void setupFilterChips() {
        if (filterMode == FILTER_7_DAYS) {
            cgFilter.check(R.id.chip_upcoming_7days);
        } else if (filterMode == FILTER_UNSCHEDULED) {
            cgFilter.check(R.id.chip_upcoming_unscheduled);
        } else {
            cgFilter.check(R.id.chip_upcoming_all);
        }

        cgFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_upcoming_7days) {
                filterMode = FILTER_7_DAYS;
            } else if (id == R.id.chip_upcoming_unscheduled) {
                filterMode = FILTER_UNSCHEDULED;
            } else {
                filterMode = FILTER_ALL;
            }
            loadData();
        });
    }

    public void loadData() {
        if (dbHelper == null || !isAdded()) return;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            todayDate = DateUtils.formatDbDate(new Date());
            if (progressLoading != null && (taskAdapter == null || taskAdapter.getItemCount() == 0)) {
                progressLoading.setVisibility(View.VISIBLE);
            }
        }

        final String date = todayDate != null ? todayDate : DateUtils.formatDbDate(new Date());
        final String maxDate;
        if (filterMode == FILTER_7_DAYS) {
            Calendar cal = Calendar.getInstance();
            Date parsed = DateUtils.parseDbDate(date);
            if (parsed != null) cal.setTime(parsed);
            cal.add(Calendar.DAY_OF_MONTH, 7);
            maxDate = DateUtils.formatDbDate(cal.getTime());
        } else {
            maxDate = null;
        }
        final boolean unscheduledOnly = (filterMode == FILTER_UNSCHEDULED);
        final String query = searchQuery;

        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> tasks = dbHelper.getUpcomingOrSearchTasks(date, maxDate, unscheduledOnly, query);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                taskAdapter.setTasks(tasks);
                tvUpcomingCount.setText(getString(R.string.upcoming_count_format, tasks.size()));
                tvEmptyUpcoming.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void setupSwipeToDelete() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            private final Paint paint = new Paint();

            @Override
            public int getSwipeDirs(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                return vh instanceof TaskAdapter.TaskViewHolder ? super.getSwipeDirs(rv, vh) : 0;
            }

            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getAdapterPosition();
                Task deleted = taskAdapter.getTaskAt(pos);
                if (deleted == null) return;
                taskAdapter.removeTaskAt(pos);
                Context appCtx = requireContext().getApplicationContext();
                ReminderScheduler.cancelReminder(appCtx, deleted.getId());
                AppExecutors.getInstance().diskIO().execute(() -> {
                    dbHelper.deleteTask(deleted.getId());
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        if (isAdded()) loadData();
                    });
                });
                UiUtils.makeSnackbar(rvTasks, R.string.task_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                            dbHelper.insertTask(deleted);
                            ReminderScheduler.scheduleReminder(appCtx, deleted);
                            AppExecutors.getInstance().mainThread().execute(() -> {
                                if (isAdded()) loadData();
                            });
                        })).show();
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                    float dX, float dY, int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX < 0) {
                    View item = vh.itemView;
                    paint.setColor(ContextCompat.getColor(requireContext(), R.color.delete_red));
                    c.drawRect(new RectF(item.getRight() + dX, item.getTop(), item.getRight(), item.getBottom()), paint);
                    if (Math.abs(dX) > UiUtils.dpToPx(requireContext(), 48)) {
                        paint.setColor(Color.WHITE);
                        paint.setTextSize(UiUtils.spToPx(requireContext(), 15));
                        paint.setAntiAlias(true);
                        paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                        paint.setTextAlign(Paint.Align.CENTER);
                        float textX = item.getRight() - Math.abs(dX) / 2f;
                        float textY = item.getTop() + (item.getBottom() - item.getTop()) / 2f + paint.getTextSize() / 3f;
                        c.drawText(getString(R.string.delete), textX, textY, paint);
                    }
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        }).attachToRecyclerView(rvTasks);
    }

    @Override
    public void onTaskClick(Task task) {
        startActivity(new Intent(requireContext(), TaskDetailActivity.class)
                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId()));
    }

    @Override
    public void onTaskStatusChanged(Task task, boolean isCompleted) {
        Context appCtx = requireContext().getApplicationContext();
        if (isCompleted) ReminderScheduler.cancelReminder(appCtx, task.getId());
        else ReminderScheduler.scheduleReminder(appCtx, task);

        AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.updateTaskCompleted(task.getId(), isCompleted);
            Task next = isCompleted ? dbHelper.createNextOccurrenceIfRecurring(task) : null;
            if (next != null) ReminderScheduler.scheduleReminder(appCtx, next);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                if (next != null) {
                    Date parsed = DateUtils.parseDbDate(next.getDate());
                    String label = parsed != null ? DateUtils.formatHeaderDate(parsed) : next.getDate();
                    UiUtils.makeSnackbar(rvTasks, getString(R.string.recurring_next_scheduled_format, label), Snackbar.LENGTH_SHORT).show();
                }
                loadData();
            });
        });
    }

    @Override
    public void onSubtaskStatusChanged(Subtask subtask, boolean isCompleted) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.updateSubtaskCompleted(subtask.getId(), isCompleted);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded()) loadData();
            });
        });
    }

    @Override
    public void onRescheduleTaskClick(Task task) {
        String[] opts = {getString(R.string.move_to_today), getString(R.string.pick_date)};
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.reschedule_task_title)
                .setItems(opts, (d, which) -> {
                    if (which == 0) rescheduleSingleTask(task, todayDate, true);
                    else showRescheduleDatePicker(task);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showRescheduleDatePicker(Task task) {
        Calendar cal = Calendar.getInstance();
        Date existing = DateUtils.parseDbDate(task.getDate());
        if (existing != null) cal.setTime(existing);
        new DatePickerDialog(requireContext(), (view, y, m, d) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, d, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            String target = DateUtils.formatDbDate(picked.getTime());
            rescheduleSingleTask(task, target, target.equals(todayDate));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void rescheduleSingleTask(Task task, String targetDate, boolean movedToToday) {
        String originalDate = task.getDate();
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            Task updated = dbHelper.rescheduleTaskToDate(task.getId(), targetDate);
            if (updated != null) ReminderScheduler.scheduleReminder(appCtx, updated);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                loadData();
                Date parsed = DateUtils.parseDbDate(targetDate);
                String msg = movedToToday ? getString(R.string.task_rescheduled_today)
                        : getString(R.string.task_rescheduled_format, parsed != null ? DateUtils.formatHeaderDate(parsed) : targetDate);
                UiUtils.makeSnackbar(rvTasks, msg, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                            Task reverted = dbHelper.rescheduleTaskToDate(task.getId(), originalDate);
                            if (reverted != null) ReminderScheduler.scheduleReminder(appCtx, reverted);
                            AppExecutors.getInstance().mainThread().execute(() -> {
                                if (isAdded()) loadData();
                            });
                        })).show();
            });
        });
    }

    @Override
    public void onRescheduleAllOverdueClick() {
        // Not applicable in UpcomingFragment (no overdue section)
    }
}
