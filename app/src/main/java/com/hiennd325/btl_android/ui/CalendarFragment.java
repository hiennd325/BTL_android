package com.hiennd325.btl_android.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TimelineAdapter;
import com.hiennd325.btl_android.adapter.WeekDayAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class CalendarFragment extends Fragment implements WeekDayAdapter.OnDaySelectedListener, TimelineAdapter.OnTimelineTaskClickListener {

    private static final String KEY_SELECTED_DATE = "SELECTED_DATE";
    private static final int DEFAULT_SCROLL_HOUR = 6;

    private TextView tvCalendarHeaderDate, tvUnscheduledSummary, tvEmptyTimeline;
    private ProgressBar progressLoading;
    private RecyclerView rvWeekDays, rvTimeline;
    private LinearLayoutManager timelineLayoutManager;
    private WeekDayAdapter weekDayAdapter;
    private TimelineAdapter timelineAdapter;
    private DatabaseHelper dbHelper;

    private String selectedDate;
    private boolean shouldAutoScroll = true;
    private final List<Task> unscheduledTasks = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());

        tvCalendarHeaderDate = view.findViewById(R.id.tv_calendar_header_date);
        tvUnscheduledSummary = view.findViewById(R.id.tv_unscheduled_summary);
        tvEmptyTimeline = view.findViewById(R.id.tv_empty_timeline);
        progressLoading = view.findViewById(R.id.progress_loading);
        rvWeekDays = view.findViewById(R.id.rv_week_days);
        rvTimeline = view.findViewById(R.id.rv_timeline);

        rvWeekDays.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        weekDayAdapter = new WeekDayAdapter(requireContext(), this);
        rvWeekDays.setAdapter(weekDayAdapter);

        timelineLayoutManager = new LinearLayoutManager(requireContext());
        rvTimeline.setLayoutManager(timelineLayoutManager);
        timelineAdapter = new TimelineAdapter(requireContext(), this);
        rvTimeline.setAdapter(timelineAdapter);

        view.findViewById(R.id.layout_calendar_header).setOnClickListener(v -> showDatePicker());
        view.findViewById(R.id.btn_calendar_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
        tvUnscheduledSummary.setOnClickListener(v -> showUnscheduledTasksDialog());

        Date initial = savedInstanceState != null ? DateUtils.parseDbDate(savedInstanceState.getString(KEY_SELECTED_DATE)) : null;
        if (initial != null) {
            weekDayAdapter.setAnchorDate(initial);
        } else {
            WeekDayAdapter.DayItem cur = weekDayAdapter.getSelectedDay();
            initial = cur != null ? cur.date : new Date();
        }
        selectedDate = DateUtils.formatDbDate(initial);
        tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(initial));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SELECTED_DATE, selectedDate);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            loadTimeline();
        }
    }

    public String getSelectedDate() {
        return selectedDate;
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        Date cur = DateUtils.parseDbDate(selectedDate);
        if (cur != null) cal.setTime(cur);
        new DatePickerDialog(requireContext(), (v, y, m, d) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, d, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            Date date = picked.getTime();
            weekDayAdapter.setAnchorDate(date);
            rvWeekDays.scrollToPosition(0);
            applySelectedDate(date);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void applySelectedDate(Date date) {
        selectedDate = DateUtils.formatDbDate(date);
        tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(date));
        shouldAutoScroll = true;
        loadTimeline();
    }

    public void loadTimeline() {
        if (selectedDate == null) return;
        if (progressLoading != null && (timelineAdapter == null || timelineAdapter.getItemCount() == 0)) {
            progressLoading.setVisibility(View.VISIBLE);
        }
        String dateToLoad = selectedDate;
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> scheduled = new ArrayList<>(), unscheduled = new ArrayList<>();
            int earliest = Integer.MAX_VALUE;
            for (Task t : dbHelper.getTasks(dateToLoad, null)) {
                if (t.getStartHour() >= 0 && t.getStartHour() <= 23) {
                    scheduled.add(t);
                    earliest = Math.min(earliest, t.getStartHour());
                } else {
                    unscheduled.add(t);
                }
            }
            int scrollHour = earliest == Integer.MAX_VALUE ? DEFAULT_SCROLL_HOUR : earliest;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded() || !dateToLoad.equals(selectedDate)) return;
                if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                unscheduledTasks.clear();
                unscheduledTasks.addAll(unscheduled);
                tvUnscheduledSummary.setVisibility(unscheduledTasks.isEmpty() ? View.GONE : View.VISIBLE);
                if (!unscheduledTasks.isEmpty()) {
                    tvUnscheduledSummary.setText(getString(R.string.unscheduled_tasks_summary_format, unscheduledTasks.size()));
                }
                timelineAdapter.setScheduledTasks(scheduled);
                boolean empty = scheduled.isEmpty();
                rvTimeline.setVisibility(empty ? View.GONE : View.VISIBLE);
                tvEmptyTimeline.setVisibility(empty ? View.VISIBLE : View.GONE);
                if (empty) {
                    tvEmptyTimeline.setText(unscheduledTasks.isEmpty()
                            ? R.string.no_scheduled_tasks
                            : R.string.calendar_empty_scheduled_only);
                }
                if (!empty && shouldAutoScroll) {
                    shouldAutoScroll = false;
                    rvTimeline.post(() -> {
                        if (isAdded() && timelineLayoutManager != null) timelineLayoutManager.scrollToPositionWithOffset(scrollHour, 0);
                    });
                }
            });
        });
    }

    private void showUnscheduledTasksDialog() {
        if (unscheduledTasks.isEmpty()) return;
        String[] items = new String[unscheduledTasks.size()];
        for (int i = 0; i < unscheduledTasks.size(); i++) {
            Task t = unscheduledTasks.get(i);
            items[i] = t.isCompleted() ? getString(R.string.unscheduled_task_done_format, t.getTitle()) : t.getTitle();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.unscheduled_tasks_title)
                .setItems(items, (d, which) -> onTimelineTaskClick(unscheduledTasks.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onDaySelected(WeekDayAdapter.DayItem day) {
        applySelectedDate(day.date);
    }

    @Override
    public void onTimelineTaskClick(Task task) {
        startActivity(new Intent(requireContext(), TaskDetailActivity.class)
                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId()));
    }

    @Override
    public void onTimelineTaskStatusChanged(Task task, boolean isCompleted) {
        Context appCtx = requireContext().getApplicationContext();
        if (isCompleted) ReminderScheduler.cancelReminder(appCtx, task.getId());
        else ReminderScheduler.scheduleReminder(appCtx, task);

        AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.updateTaskCompleted(task.getId(), isCompleted);
            Task next = isCompleted ? dbHelper.createNextOccurrenceIfRecurring(task) : null;
            if (next != null) ReminderScheduler.scheduleReminder(appCtx, next);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                if (next != null && getView() != null) {
                    Date parsed = DateUtils.parseDbDate(next.getDate());
                    String label = parsed != null ? DateUtils.formatHeaderDate(parsed) : next.getDate();
                    UiUtils.makeSnackbar(getView(), getString(R.string.recurring_next_scheduled_format, label), Snackbar.LENGTH_SHORT).show();
                }
                loadTimeline();
            });
        });
    }
}
