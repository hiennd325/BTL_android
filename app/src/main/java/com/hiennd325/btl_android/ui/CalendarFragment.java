package com.hiennd325.btl_android.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TimelineAdapter;
import com.hiennd325.btl_android.adapter.WeekDayAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class CalendarFragment extends Fragment implements WeekDayAdapter.OnDaySelectedListener, TimelineAdapter.OnTimelineTaskClickListener {

    private static final String KEY_SELECTED_DATE = "SELECTED_DATE";
    private static final int DEFAULT_SCROLL_HOUR = 6;

    private View layoutCalendarHeader;
    private TextView tvCalendarHeaderDate;
    private TextView tvUnscheduledSummary;
    private TextView tvEmptyTimeline;
    private RecyclerView rvWeekDays;
    private RecyclerView rvTimeline;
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

        layoutCalendarHeader = view.findViewById(R.id.layout_calendar_header);
        tvCalendarHeaderDate = view.findViewById(R.id.tv_calendar_header_date);
        tvUnscheduledSummary = view.findViewById(R.id.tv_unscheduled_summary);
        tvEmptyTimeline = view.findViewById(R.id.tv_empty_timeline);
        rvWeekDays = view.findViewById(R.id.rv_week_days);
        rvTimeline = view.findViewById(R.id.rv_timeline);

        // Week strip setup
        rvWeekDays.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        weekDayAdapter = new WeekDayAdapter(requireContext(), this);
        rvWeekDays.setAdapter(weekDayAdapter);

        // Timeline setup
        timelineLayoutManager = new LinearLayoutManager(requireContext());
        rvTimeline.setLayoutManager(timelineLayoutManager);
        timelineAdapter = new TimelineAdapter(requireContext(), this);
        rvTimeline.setAdapter(timelineAdapter);

        layoutCalendarHeader.setOnClickListener(v -> showDatePicker());
        tvUnscheduledSummary.setOnClickListener(v -> showUnscheduledTasksDialog());

        // Restore or set initial selection without triggering duplicate load (onResume loads timeline)
        Date initialDate = null;
        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(KEY_SELECTED_DATE);
            initialDate = DateUtils.parseDbDate(saved);
        }
        if (initialDate != null) {
            weekDayAdapter.setAnchorDate(initialDate);
            selectedDate = DateUtils.formatDbDate(initialDate);
            tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(initialDate));
        } else {
            WeekDayAdapter.DayItem currentDay = weekDayAdapter.getSelectedDay();
            if (currentDay != null) {
                selectedDate = currentDay.dateString;
                tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(currentDay.date));
            } else {
                Date now = new Date();
                selectedDate = DateUtils.formatDbDate(now);
                tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(now));
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SELECTED_DATE, selectedDate);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTimeline();
    }

    public String getSelectedDate() {
        return selectedDate;
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        Date current = DateUtils.parseDbDate(selectedDate);
        if (current != null) {
            cal.setTime(current);
        }
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth, 0, 0, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    Date pickedDate = picked.getTime();
                    weekDayAdapter.setAnchorDate(pickedDate);
                    rvWeekDays.scrollToPosition(0);
                    applySelectedDate(pickedDate);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void applySelectedDate(Date date) {
        selectedDate = DateUtils.formatDbDate(date);
        tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(date));
        shouldAutoScroll = true;
        loadTimeline();
    }

    public void loadTimeline() {
        if (selectedDate == null) return;
        final String dateToLoad = selectedDate;
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> allTasks = dbHelper.getTasks(dateToLoad, null);
            List<Task> scheduled = new ArrayList<>();
            List<Task> unscheduled = new ArrayList<>();
            int earliestHour = DEFAULT_SCROLL_HOUR;
            boolean foundFirstHour = false;

            for (Task t : allTasks) {
                int hour = t.getStartHour();
                if (hour >= 0 && hour <= 23) {
                    scheduled.add(t);
                    if (!foundFirstHour || hour < earliestHour) {
                        earliestHour = hour;
                        foundFirstHour = true;
                    }
                } else {
                    unscheduled.add(t);
                }
            }

            final int scrollHour = foundFirstHour ? earliestHour : DEFAULT_SCROLL_HOUR;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded() || !dateToLoad.equals(selectedDate)) {
                    return;
                }
                unscheduledTasks.clear();
                unscheduledTasks.addAll(unscheduled);
                if (unscheduledTasks.isEmpty()) {
                    tvUnscheduledSummary.setVisibility(View.GONE);
                } else {
                    tvUnscheduledSummary.setVisibility(View.VISIBLE);
                    tvUnscheduledSummary.setText(getString(R.string.unscheduled_tasks_summary_format, unscheduledTasks.size()));
                }

                timelineAdapter.setScheduledTasks(scheduled);
                if (scheduled.isEmpty()) {
                    rvTimeline.setVisibility(View.GONE);
                    tvEmptyTimeline.setVisibility(View.VISIBLE);
                } else {
                    tvEmptyTimeline.setVisibility(View.GONE);
                    rvTimeline.setVisibility(View.VISIBLE);
                    if (shouldAutoScroll) {
                        shouldAutoScroll = false;
                        rvTimeline.post(() -> {
                            if (isAdded() && timelineLayoutManager != null) {
                                timelineLayoutManager.scrollToPositionWithOffset(scrollHour, 0);
                            }
                        });
                    }
                }
            });
        });
    }

    private void showUnscheduledTasksDialog() {
        if (unscheduledTasks.isEmpty()) return;
        String[] items = new String[unscheduledTasks.size()];
        for (int i = 0; i < unscheduledTasks.size(); i++) {
            Task t = unscheduledTasks.get(i);
            items[i] = t.isCompleted()
                    ? getString(R.string.unscheduled_task_done_format, t.getTitle())
                    : t.getTitle();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.unscheduled_tasks_title)
                .setItems(items, (dialog, which) -> onTimelineTaskClick(unscheduledTasks.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onDaySelected(WeekDayAdapter.DayItem day) {
        applySelectedDate(day.date);
    }

    @Override
    public void onTimelineTaskClick(Task task) {
        Intent intent = new Intent(requireContext(), TaskDetailActivity.class);
        intent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId());
        startActivity(intent);
    }

    @Override
    public void onTimelineTaskStatusChanged(Task task, boolean isCompleted) {
        final Context appContext = requireContext().getApplicationContext();
        if (isCompleted) {
            ReminderScheduler.cancelReminder(appContext, task.getId());
        } else {
            ReminderScheduler.scheduleReminder(appContext, task);
        }
        AppExecutors.getInstance().diskIO().execute(() -> dbHelper.updateTaskCompleted(task.getId(), isCompleted));
    }
}
