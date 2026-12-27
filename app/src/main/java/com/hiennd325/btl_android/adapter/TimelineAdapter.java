package com.hiennd325.btl_android.adapter;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TimelineAdapter extends RecyclerView.Adapter<TimelineAdapter.TimelineViewHolder> {

    public interface OnTimelineTaskClickListener {
        void onTimelineTaskClick(Task task);
        void onTimelineTaskStatusChanged(Task task, boolean isCompleted);
    }

    private final Context context;
    private final Map<Integer, List<Task>> scheduledTasks = new HashMap<>();
    private final Set<Long> overlappingTaskIds = new HashSet<>();
    private final OnTimelineTaskClickListener listener;

    // Khởi tạo TimelineAdapter với context và listener
    public TimelineAdapter(Context context, OnTimelineTaskClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    // Phân nhóm công việc theo giờ và đánh dấu trùng lịch
    public void setScheduledTasks(List<Task> tasks) {
        scheduledTasks.clear();
        overlappingTaskIds.clear();
        List<Task> valid = new ArrayList<>();
        if (tasks != null) {
            for (Task t : tasks) {
                int h = t.getStartHour();
                if (h >= 0 && h <= 23) {
                    scheduledTasks.computeIfAbsent(h, k -> new ArrayList<>()).add(t);
                    valid.add(t);
                }
            }
            for (int i = 0; i < valid.size(); i++) {
                Task a = valid.get(i);
                if (a.isCompleted()) continue;
                int aStart = a.getStartTotalMinutes();
                int aEnd = a.getEndTotalMinutes();
                for (int j = i + 1; j < valid.size(); j++) {
                    Task b = valid.get(j);
                    if (b.isCompleted()) continue;
                    if (aStart < b.getEndTotalMinutes() && b.getStartTotalMinutes() < aEnd) {
                        overlappingTaskIds.add(a.getId());
                        overlappingTaskIds.add(b.getId());
                    }
                }
            }
        }
        notifyDataSetChanged();
    }

    // Tạo ViewHolder cho một hàng giờ trên timeline
    @NonNull
    @Override
    public TimelineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new TimelineViewHolder(LayoutInflater.from(context).inflate(R.layout.item_timeline_hour, parent, false));
    }

    // Gắn các thẻ công việc vào khung giờ tương ứng
    @Override
    public void onBindViewHolder(@NonNull TimelineViewHolder holder, int hour) {
        List<Task> tasksAtHour = scheduledTasks.get(hour);
        boolean hasTasks = tasksAtHour != null && !tasksAtHour.isEmpty();

        ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
        if (lp != null) {
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            holder.itemView.setLayoutParams(lp);
        }
        holder.itemView.setVisibility(View.VISIBLE);
        holder.layoutEventsContainer.removeAllViews();

        holder.tvHourLabel.setText(context.getString(R.string.timeline_hour_format, hour));
        if (!hasTasks) return;

        LayoutInflater inflater = LayoutInflater.from(context);
        for (Task task : tasksAtHour) {
            View ev = inflater.inflate(R.layout.item_timeline_event, holder.layoutEventsContainer, false);
            CardView card = ev.findViewById(R.id.card_timeline_event);
            CheckBox cb = ev.findViewById(R.id.cb_timeline_event);
            TextView tvTitle = ev.findViewById(R.id.tv_event_title);
            TextView tvDuration = ev.findViewById(R.id.tv_event_duration);
            TextView tvPri = ev.findViewById(R.id.tv_event_priority_badge);
            TextView tvRep = ev.findViewById(R.id.tv_event_repeat_badge);

            int durMins = task.getDurationMinutes();
            tvTitle.setText(task.getTitle());
            String startLabel = context.getString(R.string.quick_add_time_hhmm_format, task.getStartHour(), task.getStartMinute());
            String durLabel = UiUtils.formatDurationMinutes(context, durMins);
            tvDuration.setText(task.getStartMinute() > 0 ? (startLabel + " · " + durLabel) : durLabel);
            float heightScale = Math.max(1f, Math.min(durMins / 60f, 3.5f));
            ev.findViewById(R.id.layout_event_content).setMinimumHeight((int) UiUtils.dpToPx(context, 44f * heightScale));

            card.setCardBackgroundColor(UiUtils.resolveTaskCategorySoftBgColor(context, task));
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(UiUtils.resolveTaskCategoryAccentColor(context, task));
            ev.findViewById(R.id.view_event_dot).setBackground(dot);

            boolean isOverlapping = overlappingTaskIds.contains(task.getId());
            Priority pri = task.getPriority();
            boolean hasPri = pri != Priority.NONE;
            tvPri.setVisibility((hasPri || isOverlapping) ? View.VISIBLE : View.GONE);
            if (isOverlapping) {
                tvPri.setText(R.string.timeline_overlap_badge);
                tvPri.setTextColor(ContextCompat.getColor(context, R.color.priority_high_text));
                UiUtils.applyBadgePillBackground(tvPri, ContextCompat.getColor(context, R.color.priority_high_bg));
            } else if (hasPri) {
                tvPri.setText(UiUtils.getPriorityLabel(context, pri));
                int textRes = pri == Priority.HIGH ? R.color.priority_high_text : pri == Priority.MEDIUM ? R.color.priority_medium_text : R.color.priority_low_text;
                int bgRes = pri == Priority.HIGH ? R.color.priority_high_bg : pri == Priority.MEDIUM ? R.color.priority_medium_bg : R.color.priority_low_bg;
                tvPri.setTextColor(ContextCompat.getColor(context, textRes));
                UiUtils.applyBadgePillBackground(tvPri, ContextCompat.getColor(context, bgRes));
            }

            RepeatRule rep = task.getRepeatRule();
            boolean hasRep = rep != RepeatRule.NONE;
            tvRep.setVisibility(hasRep ? View.VISIBLE : View.GONE);
            if (hasRep) {
                tvRep.setText(UiUtils.getRepeatLabel(context, rep));
                tvRep.setTextColor(ContextCompat.getColor(context, R.color.text_gray));
                UiUtils.applyBadgePillBackground(tvRep, ContextCompat.getColor(context, R.color.divider_color));
            }
            ev.findViewById(R.id.layout_event_badges).setVisibility((hasPri || hasRep || isOverlapping) ? View.VISIBLE : View.GONE);

            View flCb = ev.findViewById(R.id.fl_timeline_checkbox);
            cb.setOnCheckedChangeListener(null);
            cb.setChecked(task.isCompleted());
            cb.setContentDescription(context.getString(R.string.cd_task_checkbox, task.getTitle()));
            applyCompletionStyle(card, tvTitle, task.isCompleted());
            cb.setOnCheckedChangeListener((bv, checked) -> {
                task.setCompleted(checked);
                applyCompletionStyle(card, tvTitle, checked);
                if (listener != null) listener.onTimelineTaskStatusChanged(task, checked);
            });
            if (flCb != null) {
                flCb.setOnClickListener(v -> cb.performClick());
            }
            card.setOnClickListener(v -> { if (listener != null) listener.onTimelineTaskClick(task); });
            holder.layoutEventsContainer.addView(ev);
        }
    }

    // Đổi kiểu chữ và độ mờ theo trạng thái hoàn thành
    private void applyCompletionStyle(CardView card, TextView tvTitle, boolean completed) {
        tvTitle.setPaintFlags(completed ? (tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG)
                : (tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG));
        tvTitle.setTextColor(ContextCompat.getColor(context, completed ? R.color.text_gray : R.color.text_black));
        card.setAlpha(completed ? 0.65f : 1.0f);
    }

    // Trả về đủ 24 khung giờ trong ngày
    @Override
    public int getItemCount() {
        return 24;
    }

    static class TimelineViewHolder extends RecyclerView.ViewHolder {
        final TextView tvHourLabel;
        final ViewGroup layoutEventsContainer;

        // Ánh xạ nhãn giờ và container sự kiện
        TimelineViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHourLabel = itemView.findViewById(R.id.tv_hour_label);
            layoutEventsContainer = itemView.findViewById(R.id.layout_events_container);
        }
    }
}
