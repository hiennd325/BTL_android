package com.hiennd325.btl_android.ui;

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

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TimelineAdapter;
import com.hiennd325.btl_android.adapter.WeekDayAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class CalendarFragment extends Fragment implements WeekDayAdapter.OnDaySelectedListener, TimelineAdapter.OnTimelineTaskClickListener, MainActivity.ScrollableTab {

    private static final String KEY_SELECTED_DATE = "SELECTED_DATE";
    private static final int DEFAULT_SCROLL_HOUR = 6;

    private TextView tvCalendarHeaderDate, tvUnscheduledSummary, tvEmptyTimeline;
    private View btnJumpToday;
    private ProgressBar progressLoading;
    private RecyclerView rvWeekDays, rvTimeline;
    private LinearLayoutManager timelineLayoutManager;
    private WeekDayAdapter weekDayAdapter;
    private TimelineAdapter timelineAdapter;
    private DatabaseHelper dbHelper;

    private String selectedDate;
    private boolean shouldAutoScroll = true;
    private boolean hasLoadedOnce;
    private final List<Task> unscheduledTasks = new ArrayList<>();

    // Khởi tạo giao diện fragment lịch
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    // Thiết lập view, adapter và các sự kiện ban đầu
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());

        tvCalendarHeaderDate = view.findViewById(R.id.tv_calendar_header_date);
        tvUnscheduledSummary = view.findViewById(R.id.tv_unscheduled_summary);
        tvEmptyTimeline = view.findViewById(R.id.tv_empty_timeline);
        btnJumpToday = view.findViewById(R.id.btn_jump_today);
        progressLoading = view.findViewById(R.id.progress_loading);
        rvWeekDays = view.findViewById(R.id.rv_week_days);
        rvTimeline = view.findViewById(R.id.rv_timeline);

        rvWeekDays.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvWeekDays.setHasFixedSize(true);
        rvWeekDays.setItemAnimator(null);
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
        if (btnJumpToday != null) {
            btnJumpToday.setOnClickListener(v -> {
                Date today = new Date();
                int visiblePos = weekDayAdapter.selectDateIfVisible(today);
                if (visiblePos >= 0) {
                    rvWeekDays.smoothScrollToPosition(visiblePos);
                } else {
                    weekDayAdapter.setAnchorDate(today);
                    rvWeekDays.scrollToPosition(0);
                }
                applySelectedDate(today);
            });
        }

        Date initial = savedInstanceState != null ? DateUtils.parseDbDate(savedInstanceState.getString(KEY_SELECTED_DATE)) : null;
        if (initial != null) {
            weekDayAdapter.setAnchorDate(initial);
        } else {
            WeekDayAdapter.DayItem cur = weekDayAdapter.getSelectedDay();
            initial = cur != null ? cur.date : new Date();
        }
        selectedDate = DateUtils.formatDbDate(initial);
        tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(initial));
        updateJumpTodayVisibility();
    }

    // Cuộn danh sách dòng thời gian lên đầu trang
    @Override
    public void scrollToTop() {
        if (rvTimeline != null) rvTimeline.smoothScrollToPosition(0);
    }

    // Ẩn hoặc hiện nút quay về hôm nay
    private void updateJumpTodayVisibility() {
        if (btnJumpToday == null || selectedDate == null) return;
        String today = DateUtils.formatDbDate(new Date());
        btnJumpToday.setVisibility(selectedDate.equals(today) ? View.GONE : View.VISIBLE);
    }

    // Lưu lại ngày đang chọn khi xoay màn hình
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SELECTED_DATE, selectedDate);
    }

    // Tải lại dòng thời gian khi fragment hiển thị lại
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) loadTimeline();
    }

    // Trả về chuỗi ngày đang được chọn
    public String getSelectedDate() {
        return selectedDate;
    }

    // Chuyển lịch sang ngày chỉ định
    public void selectDate(@Nullable String dbDate) {
        Date date = DateUtils.parseDbDate(dbDate);
        if (date == null) return;
        if (weekDayAdapter != null && rvWeekDays != null) {
            int visiblePos = weekDayAdapter.selectDateIfVisible(date);
            if (visiblePos >= 0) {
                rvWeekDays.smoothScrollToPosition(visiblePos);
            } else {
                weekDayAdapter.setAnchorDate(date);
                rvWeekDays.scrollToPosition(0);
            }
        }
        applySelectedDate(date);
    }

    // Mở hộp thoại chọn ngày trên lịch
    private void showDatePicker() {
        UiUtils.pickDate(requireContext(), selectedDate, (date, dbDate) -> {
            int visiblePos = weekDayAdapter.selectDateIfVisible(date);
            if (visiblePos >= 0) {
                rvWeekDays.smoothScrollToPosition(visiblePos);
            } else {
                weekDayAdapter.setAnchorDate(date);
                rvWeekDays.scrollToPosition(0);
            }
            applySelectedDate(date);
        });
    }

    // Cập nhật ngày đã chọn và tải lại dữ liệu
    private void applySelectedDate(Date date) {
        selectedDate = DateUtils.formatDbDate(date);
        tvCalendarHeaderDate.setText(DateUtils.formatHeaderDate(date));
        updateJumpTodayVisibility();
        shouldAutoScroll = true;
        loadTimeline();
    }

    // Tải danh sách công việc theo giờ và chưa lên lịch
    public void loadTimeline() {
        if (selectedDate == null) return;
        if (progressLoading != null && !hasLoadedOnce) {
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
                hasLoadedOnce = true;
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

    // Hiển thị hộp thoại các công việc chưa có giờ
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

    // Xử lý khi người dùng chọn một ngày trong tuần
    @Override
    public void onDaySelected(WeekDayAdapter.DayItem day) {
        applySelectedDate(day.date);
    }

    // Mở màn hình chi tiết khi nhấn vào công việc
    @Override
    public void onTimelineTaskClick(Task task) {
        startActivity(new Intent(requireContext(), TaskDetailActivity.class)
                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId()));
    }

    // Cập nhật trạng thái hoàn thành công việc trên timeline
    @Override
    public void onTimelineTaskStatusChanged(Task task, boolean isCompleted) {
        UiUtils.toggleTaskCompletion(requireContext(), dbHelper, task, isCompleted, getView(), () -> {
            if (isAdded()) loadTimeline();
        });
    }
}
