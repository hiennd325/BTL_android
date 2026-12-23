package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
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

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UpcomingFragment extends Fragment implements TaskAdapter.OnTaskClickListener, MainActivity.ScrollableTab {

    private static final String KEY_FILTER_MODE = "KEY_FILTER_MODE";
    private static final String KEY_SEARCH_QUERY = "KEY_SEARCH_QUERY";

    private static final int FILTER_ALL = 0;
    private static final int FILTER_7_DAYS = 1;
    private static final int FILTER_UNSCHEDULED = 2;

    private TextView tvUpcomingCount, tvEmptyUpcoming;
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
    private int loadGeneration = 0;
    private final List<Task> currentOverdueTasks = new ArrayList<>();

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
        taskAdapter.setShowDateBadge(true);
        rvTasks.setAdapter(taskAdapter);

        todayDate = DateUtils.formatDbDate(new Date());
        setupSearch();
        setupFilterChips();
        UiUtils.attachSwipeToDelete(rvTasks, taskAdapter, this::handleSwipeDelete);
    }

    @Override
    public void scrollToTop() {
        if (rvTasks != null) rvTasks.smoothScrollToPosition(0);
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
        UiUtils.setupSearchBar(etSearch, btnClearSearch, searchQuery, q -> {
            searchQuery = q;
            loadData();
        });
    }

    private void setupFilterChips() {
        cgFilter.check(filterMode == FILTER_7_DAYS ? R.id.chip_upcoming_7days
                : filterMode == FILTER_UNSCHEDULED ? R.id.chip_upcoming_unscheduled
                : R.id.chip_upcoming_all);

        cgFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            filterMode = id == R.id.chip_upcoming_7days ? FILTER_7_DAYS
                    : id == R.id.chip_upcoming_unscheduled ? FILTER_UNSCHEDULED
                    : FILTER_ALL;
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

        final int requestGen = ++loadGeneration;
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> tasks = dbHelper.getUpcomingOrSearchTasks(date, maxDate, unscheduledOnly, query);
            List<Task> overdue = new ArrayList<>();
            List<Task> upcoming = new ArrayList<>();
            for (Task t : tasks) {
                if (!t.isCompleted() && t.getDate() != null && t.getDate().compareTo(date) < 0) {
                    overdue.add(t);
                } else {
                    upcoming.add(t);
                }
            }
            boolean hasQuery = query != null && !query.trim().isEmpty();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded() || requestGen != loadGeneration) return;
                if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                currentOverdueTasks.clear();
                currentOverdueTasks.addAll(overdue);
                taskAdapter.setSections(
                        overdue,
                        upcoming,
                        hasQuery ? R.string.section_search_results_format : R.string.section_upcoming_format
                );
                tvUpcomingCount.setText(getString(
                        hasQuery ? R.string.search_results_count_format : R.string.upcoming_count_format,
                        tasks.size()));
                tvEmptyUpcoming.setText(hasQuery ? R.string.no_search_results
                        : (unscheduledOnly ? R.string.no_unscheduled_tasks : R.string.no_upcoming_tasks));
                tvEmptyUpcoming.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void handleSwipeDelete(int pos, Task deleted) {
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
                        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                    });
                })).show();
    }

    @Override
    public void onTaskClick(Task task) {
        startActivity(new Intent(requireContext(), TaskDetailActivity.class)
                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId()));
    }

    @Override
    public void onTaskStatusChanged(Task task, boolean isCompleted) {
        UiUtils.toggleTaskCompletion(requireContext(), dbHelper, task, isCompleted, rvTasks, () -> {
            if (isAdded()) loadData();
        });
    }

    @Override
    public void onSubtaskStatusChanged(Subtask subtask, boolean isCompleted) {
        UiUtils.toggleSubtaskCompletion(dbHelper, subtask.getId(), isCompleted, () -> {
            if (isAdded()) loadData();
        });
    }

    @Override
    public void onRescheduleTaskClick(Task task) {
        UiUtils.showRescheduleDialog(requireContext(), todayDate, task, targetDate ->
                UiUtils.rescheduleSingleTask(requireContext(), dbHelper, task, targetDate,
                        targetDate.equals(todayDate), rvTasks, () -> {
                            if (isAdded()) loadData();
                            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                        }));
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
        String targetDate = todayDate != null ? todayDate : DateUtils.formatDbDate(new Date());
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> updated = dbHelper.rescheduleTasksToDate(taskIds, targetDate);
            for (Task t : updated) ReminderScheduler.scheduleReminder(appCtx, t);
            int count = updated.size();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                loadData();
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                if (count > 0) {
                    String msg = getResources().getQuantityString(R.plurals.overdue_all_rescheduled, count, count);
                    UiUtils.makeSnackbar(rvTasks, msg, Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                                for (Task t : dbHelper.rescheduleTasksToDates(originalDates)) {
                                    ReminderScheduler.scheduleReminder(appCtx, t);
                                }
                                AppExecutors.getInstance().mainThread().execute(() -> {
                                    if (isAdded()) loadData();
                                    if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                                });
                            })).show();
                }
            });
        });
    }
}
