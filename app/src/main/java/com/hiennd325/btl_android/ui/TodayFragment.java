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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TaskAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TodayFragment extends Fragment implements TaskAdapter.OnTaskClickListener {

    private static final String KEY_CATEGORY_FILTER = "KEY_CATEGORY_FILTER";
    private static final String KEY_PRIORITY_FILTER = "KEY_PRIORITY_FILTER";
    private static final String KEY_HIDE_COMPLETED = "KEY_HIDE_COMPLETED";
    private static final String KEY_SORT_ORDER = "KEY_SORT_ORDER";
    private static final String KEY_SEARCH_QUERY = "KEY_SEARCH_QUERY";

    private TextView tvHeaderDate, tvDailyProgress, tvFilterStatus, tvEmptyTasks;
    private TextView tvCatHealthCount, tvCatWorkCount, tvCatMentalCount, tvCatOthersCount;
    private ProgressBar pbDailyProgress, progressLoading;
    private CardView cardHealth, cardWork, cardMental, cardOthers;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private Chip chipSort, chipPriorityFilter, chipHideCompleted, chipArchived;
    private RecyclerView rvTasks;

    private TaskAdapter taskAdapter;
    private DatabaseHelper dbHelper;

    private String currentDate;
    private Category selectedCategoryFilter;
    private Priority selectedPriorityFilter;
    private boolean hideCompleted;
    private boolean showingArchived;
    private DatabaseHelper.SortOrder currentSortOrder = DatabaseHelper.SortOrder.PRIORITY;
    private String currentSearchQuery = "";
    private final List<Task> currentOverdueTasks = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_today, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());
        restoreState(savedInstanceState);

        tvHeaderDate = view.findViewById(R.id.tv_header_date);
        pbDailyProgress = view.findViewById(R.id.pb_daily_progress);
        progressLoading = view.findViewById(R.id.progress_loading);
        tvDailyProgress = view.findViewById(R.id.tv_daily_progress);
        tvCatHealthCount = view.findViewById(R.id.tv_cat_health_count);
        tvCatWorkCount = view.findViewById(R.id.tv_cat_work_count);
        tvCatMentalCount = view.findViewById(R.id.tv_cat_mental_count);
        tvCatOthersCount = view.findViewById(R.id.tv_cat_others_count);
        tvFilterStatus = view.findViewById(R.id.tv_filter_status);
        tvEmptyTasks = view.findViewById(R.id.tv_empty_tasks);
        cardHealth = view.findViewById(R.id.card_health);
        cardWork = view.findViewById(R.id.card_work);
        cardMental = view.findViewById(R.id.card_mental);
        cardOthers = view.findViewById(R.id.card_others);
        etSearch = view.findViewById(R.id.et_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_search);
        chipSort = view.findViewById(R.id.chip_sort);
        chipPriorityFilter = view.findViewById(R.id.chip_priority_filter);
        chipHideCompleted = view.findViewById(R.id.chip_hide_completed);
        chipArchived = view.findViewById(R.id.chip_archived);
        rvTasks = view.findViewById(R.id.rv_tasks);

        refreshTodayDate();
        final String seedDate = currentDate;
        final Context appContext = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (!AppPreferences.hasInitialSeedCompleted(appContext)) {
                dbHelper.seedSampleDataIfEmpty(seedDate);
                AppPreferences.markInitialSeedCompleted(appContext);
            }
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded() && !isHidden()) {
                    loadData();
                }
            });
        });

        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(requireContext(), this);
        rvTasks.setAdapter(taskAdapter);

        view.findViewById(R.id.btn_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        cardHealth.setOnClickListener(v -> toggleCategoryFilter(Category.HEALTH));
        cardWork.setOnClickListener(v -> toggleCategoryFilter(Category.WORK));
        cardMental.setOnClickListener(v -> toggleCategoryFilter(Category.MENTAL_HEALTH));
        cardOthers.setOnClickListener(v -> toggleCategoryFilter(Category.OTHERS));

        setupSearch();
        setupFilterSortControls();
        setupSwipeToDelete();
    }

    private void restoreState(@Nullable Bundle state) {
        if (state == null) return;
        String cat = state.getString(KEY_CATEGORY_FILTER);
        if (cat != null) selectedCategoryFilter = Category.fromString(cat);
        int pri = state.getInt(KEY_PRIORITY_FILTER, -1);
        if (pri >= 0) selectedPriorityFilter = Priority.fromLevel(pri);
        hideCompleted = state.getBoolean(KEY_HIDE_COMPLETED, false);
        String sort = state.getString(KEY_SORT_ORDER);
        if (sort != null) {
            try {
                currentSortOrder = DatabaseHelper.SortOrder.valueOf(sort);
            } catch (IllegalArgumentException ignored) {
                currentSortOrder = DatabaseHelper.SortOrder.PRIORITY;
            }
        }
        currentSearchQuery = state.getString(KEY_SEARCH_QUERY, "");
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedCategoryFilter != null) outState.putString(KEY_CATEGORY_FILTER, selectedCategoryFilter.name());
        outState.putInt(KEY_PRIORITY_FILTER, selectedPriorityFilter != null ? selectedPriorityFilter.getLevel() : -1);
        outState.putBoolean(KEY_HIDE_COMPLETED, hideCompleted);
        outState.putString(KEY_SORT_ORDER, currentSortOrder.name());
        outState.putString(KEY_SEARCH_QUERY, currentSearchQuery);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            refreshTodayDate();
            loadData();
        }
    }

    private void refreshTodayDate() {
        Date now = new Date();
        currentDate = DateUtils.formatDbDate(now);
        if (tvHeaderDate != null) tvHeaderDate.setText(DateUtils.formatHeaderDate(now));
    }

    private void setupSearch() {
        btnClearSearch.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                currentSearchQuery = s != null ? s.toString().trim() : "";
                btnClearSearch.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                loadData();
            }
        });
        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
    }

    private void setupFilterSortControls() {
        updateSortAndFilterLabels();

        DatabaseHelper.SortOrder[] sortOrders = {
                DatabaseHelper.SortOrder.PRIORITY, DatabaseHelper.SortOrder.TIME, DatabaseHelper.SortOrder.TITLE
        };
        chipSort.setOnClickListener(v -> {
            String[] opts = {getString(R.string.sort_option_priority), getString(R.string.sort_option_time), getString(R.string.sort_option_title)};
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.sort_dialog_title)
                    .setSingleChoiceItems(opts, currentSortOrder.ordinal(), (d, which) -> {
                        currentSortOrder = sortOrders[which];
                        updateSortAndFilterLabels();
                        loadData();
                        d.dismiss();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        Priority[] priOptions = {null, Priority.HIGH, Priority.MEDIUM, Priority.LOW, Priority.NONE};
        chipPriorityFilter.setOnClickListener(v -> {
            String[] opts = {getString(R.string.filter_all), getString(R.string.priority_high),
                    getString(R.string.priority_medium), getString(R.string.priority_low), getString(R.string.priority_none)};
            int checked = 0;
            for (int i = 1; i < priOptions.length; i++) if (priOptions[i] == selectedPriorityFilter) checked = i;
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.filter_priority_dialog_title)
                    .setSingleChoiceItems(opts, checked, (d, which) -> {
                        selectedPriorityFilter = priOptions[which];
                        updateSortAndFilterLabels();
                        loadData();
                        d.dismiss();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        chipHideCompleted.setChecked(hideCompleted);
        chipHideCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
            hideCompleted = isChecked;
            loadData();
        });

        if (chipArchived != null) {
            chipArchived.setOnClickListener(v -> showArchivedTasksDialog());
        }
    }

    private void updateSortAndFilterLabels() {
        chipSort.setText(currentSortOrder == DatabaseHelper.SortOrder.TIME ? R.string.sort_time
                : currentSortOrder == DatabaseHelper.SortOrder.TITLE ? R.string.sort_title : R.string.sort_priority);

        if (selectedPriorityFilter == null) {
            chipPriorityFilter.setText(R.string.filter_priority_all);
            chipPriorityFilter.setChipStrokeColorResource(R.color.input_border);
            chipPriorityFilter.setChipBackgroundColorResource(R.color.background_light);
        } else {
            chipPriorityFilter.setText(getString(R.string.filter_priority_format,
                    UiUtils.getPriorityLabel(requireContext(), selectedPriorityFilter)));
            chipPriorityFilter.setChipStrokeColorResource(R.color.primary_dark);
            chipPriorityFilter.setChipBackgroundColorResource(R.color.chip_neutral_checked_bg);
        }
    }

    public void loadData() {
        if (dbHelper == null || !isAdded()) return;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            refreshTodayDate();
            if (progressLoading != null && (taskAdapter == null || taskAdapter.getItemCount() == 0)) {
                progressLoading.setVisibility(View.VISIBLE);
            }
        }
        final String date = currentDate;
        final Category catFilter = selectedCategoryFilter;
        final Priority priFilter = selectedPriorityFilter;
        final boolean hideDone = hideCompleted;
        final DatabaseHelper.SortOrder sortOrder = currentSortOrder;
        final String query = currentSearchQuery;

        AppExecutors.getInstance().diskIO().execute(() -> {
            Map<Category, Integer> counts = dbHelper.getCategoryCounts(date);
            int[] progress = dbHelper.getDailyProgress(date);
            List<Task> overdueTasks = dbHelper.getOverdueTasks(date, catFilter, query, priFilter);
            List<Task> todayTasks = dbHelper.getTasks(date, catFilter, query, priFilter, hideDone, sortOrder);

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                tvCatHealthCount.setText(getString(R.string.category_count_format, counts.get(Category.HEALTH), getString(R.string.cat_health)));
                tvCatWorkCount.setText(getString(R.string.category_count_format, counts.get(Category.WORK), getString(R.string.cat_work)));
                tvCatMentalCount.setText(getString(R.string.category_count_format, counts.get(Category.MENTAL_HEALTH), getString(R.string.cat_mental)));
                tvCatOthersCount.setText(getString(R.string.category_count_format, counts.get(Category.OTHERS), getString(R.string.cat_others)));

                pbDailyProgress.setMax(Math.max(progress[1], 1));
                pbDailyProgress.setProgress(progress[0]);
                tvDailyProgress.setText(getString(R.string.daily_progress_format, progress[0], progress[1]));

                currentOverdueTasks.clear();
                currentOverdueTasks.addAll(overdueTasks);
                taskAdapter.setSections(overdueTasks, todayTasks);
                tvEmptyTasks.setVisibility(overdueTasks.isEmpty() && todayTasks.isEmpty() ? View.VISIBLE : View.GONE);

                highlightCard(cardHealth, selectedCategoryFilter == Category.HEALTH);
                highlightCard(cardWork, selectedCategoryFilter == Category.WORK);
                highlightCard(cardMental, selectedCategoryFilter == Category.MENTAL_HEALTH);
                highlightCard(cardOthers, selectedCategoryFilter == Category.OTHERS);

                tvFilterStatus.setVisibility(selectedCategoryFilter != null ? View.VISIBLE : View.GONE);
                if (selectedCategoryFilter != null) {
                    tvFilterStatus.setText(getString(R.string.filter_status_format,
                            UiUtils.getCategoryDisplayName(requireContext(), selectedCategoryFilter)));
                }
                tvFilterStatus.setOnClickListener(v -> {
                    if (selectedCategoryFilter != null) {
                        selectedCategoryFilter = null;
                        loadData();
                    }
                });
            });
        });
    }

    private void highlightCard(CardView card, boolean isSelected) {
        card.setCardElevation(isSelected ? UiUtils.dpToPx(requireContext(), 6) : 0f);
        card.setAlpha(isSelected || selectedCategoryFilter == null ? 1.0f : 0.5f);
    }

    private void showArchivedTasksDialog() {
        if (showingArchived) return;
        showingArchived = true;
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> archived = dbHelper.getArchivedTasks();
            AppExecutors.getInstance().mainThread().execute(() -> {
                showingArchived = false;
                if (!isAdded()) return;
                if (archived.isEmpty()) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle(R.string.archived_tasks_title)
                            .setMessage(R.string.no_archived_tasks)
                            .setPositiveButton(R.string.cancel, null)
                            .show();
                    return;
                }
                String[] labels = new String[archived.size()];
                for (int i = 0; i < archived.size(); i++) {
                    Task t = archived.get(i);
                    labels[i] = t.getDate() != null && !t.getDate().isEmpty()
                            ? t.getTitle() + " (" + t.getDate() + ")"
                            : t.getTitle();
                }
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.archived_tasks_title)
                        .setItems(labels, (d, which) -> {
                            Task selected = archived.get(which);
                            AppExecutors.getInstance().diskIO().execute(() -> {
                                selected.setArchived(false);
                                dbHelper.setTaskArchived(selected.getId(), false);
                                ReminderScheduler.scheduleReminder(appCtx, selected);
                                AppExecutors.getInstance().mainThread().execute(() -> {
                                    if (!isAdded()) return;
                                    Toast.makeText(requireContext(), R.string.task_restored, Toast.LENGTH_SHORT).show();
                                    loadData();
                                });
                            });
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        });
    }

    private void toggleCategoryFilter(Category category) {
        selectedCategoryFilter = (selectedCategoryFilter == category) ? null : category;
        loadData();
    }

    private void setupSwipeToDelete() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            private final Paint paint = new Paint();

            @Override
            public int getSwipeDirs(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                return vh instanceof TaskAdapter.TaskViewHolder ? super.getSwipeDirs(rv, vh) : 0;
            }

            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) {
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
                    if (which == 0) rescheduleSingleTask(task, currentDate, true);
                    else showRescheduleDatePicker(task);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showRescheduleDatePicker(Task task) {
        Calendar cal = Calendar.getInstance();
        Date existing = DateUtils.parseDbDate(currentDate);
        if (existing != null) cal.setTime(existing);
        new DatePickerDialog(requireContext(), (view, y, m, d) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, d, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            String target = DateUtils.formatDbDate(picked.getTime());
            rescheduleSingleTask(task, target, target.equals(currentDate));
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
        if (currentOverdueTasks.isEmpty()) return;
        List<Long> taskIds = new ArrayList<>();
        Map<Long, String> originalDates = new HashMap<>();
        for (Task t : currentOverdueTasks) {
            taskIds.add(t.getId());
            originalDates.put(t.getId(), t.getDate());
        }
        String targetDate = currentDate;
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> updated = dbHelper.rescheduleTasksToDate(taskIds, targetDate);
            for (Task t : updated) ReminderScheduler.scheduleReminder(appCtx, t);
            int count = updated.size();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                loadData();
                if (count > 0) {
                    String msg = getResources().getQuantityString(R.plurals.overdue_all_rescheduled, count, count);
                    UiUtils.makeSnackbar(rvTasks, msg, Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                                for (Task t : dbHelper.rescheduleTasksToDates(originalDates)) {
                                    ReminderScheduler.scheduleReminder(appCtx, t);
                                }
                                AppExecutors.getInstance().mainThread().execute(() -> {
                                    if (isAdded()) loadData();
                                });
                            })).show();
                }
            });
        });
    }
}
