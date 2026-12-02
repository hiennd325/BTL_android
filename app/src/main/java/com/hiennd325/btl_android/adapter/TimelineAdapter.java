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
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TimelineAdapter extends RecyclerView.Adapter<TimelineAdapter.TimelineViewHolder> {

    public interface OnTimelineTaskClickListener {
        void onTimelineTaskClick(Task task);
        void onTimelineTaskStatusChanged(Task task, boolean isCompleted);
    }

    private final Context context;
    private final List<Integer> hours = new ArrayList<>();
    private final Map<Integer, List<Task>> scheduledTasks = new HashMap<>();
    private final OnTimelineTaskClickListener listener;

    public TimelineAdapter(Context context, OnTimelineTaskClickListener listener) {
        this.context = context;
        this.listener = listener;

        // Generate full 24-hour timeline (0:00 to 23:00)
        for (int h = 0; h <= 23; h++) {
            hours.add(h);
        }
    }

    public void setScheduledTasks(List<Task> tasks) {
        scheduledTasks.clear();
        if (tasks != null) {
            for (Task t : tasks) {
                if (t.getStartHour() >= 0 && t.getStartHour() <= 23) {
                    List<Task> list = scheduledTasks.get(t.getStartHour());
                    if (list == null) {
                        list = new ArrayList<>();
                        scheduledTasks.put(t.getStartHour(), list);
                    }
                    list.add(t);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TimelineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_timeline_hour, parent, false);
        return new TimelineViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimelineViewHolder holder, int position) {
        int hour = hours.get(position);
        holder.tvHourLabel.setText(context.getString(R.string.timeline_hour_format, hour));
        holder.layoutEventsContainer.removeAllViews();

        List<Task> tasksAtHour = scheduledTasks.get(hour);
        if (tasksAtHour != null && !tasksAtHour.isEmpty()) {
            LayoutInflater inflater = LayoutInflater.from(context);
            for (Task task : tasksAtHour) {
                View eventView = inflater.inflate(R.layout.item_timeline_event, holder.layoutEventsContainer, false);
                CardView cardEvent = eventView.findViewById(R.id.card_timeline_event);
                View layoutEventContent = eventView.findViewById(R.id.layout_event_content);
                CheckBox cbEvent = eventView.findViewById(R.id.cb_timeline_event);
                View viewEventDot = eventView.findViewById(R.id.view_event_dot);
                TextView tvEventTitle = eventView.findViewById(R.id.tv_event_title);
                TextView tvEventDuration = eventView.findViewById(R.id.tv_event_duration);

                tvEventTitle.setText(task.getTitle());
                int duration = Math.max(task.getDurationHours(), 1);
                tvEventDuration.setText(context.getString(R.string.duration_hours_format, duration));

                int minHeightPx = (int) UiUtils.dpToPx(context, 44 * Math.min(duration, 4));
                layoutEventContent.setMinimumHeight(minHeightPx);

                Category cat = task.getCategory();
                cardEvent.setCardBackgroundColor(ContextCompat.getColor(context, cat.getCardBgColorRes()));

                GradientDrawable dotDrawable = new GradientDrawable();
                dotDrawable.setShape(GradientDrawable.OVAL);
                dotDrawable.setColor(ContextCompat.getColor(context, cat.getAccentColorRes()));
                viewEventDot.setBackground(dotDrawable);

                cbEvent.setOnCheckedChangeListener(null);
                cbEvent.setChecked(task.isCompleted());
                applyCompletionStyle(cardEvent, tvEventTitle, task.isCompleted());

                cbEvent.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    task.setCompleted(isChecked);
                    applyCompletionStyle(cardEvent, tvEventTitle, isChecked);
                    if (listener != null) {
                        listener.onTimelineTaskStatusChanged(task, isChecked);
                    }
                });

                cardEvent.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onTimelineTaskClick(task);
                    }
                });

                holder.layoutEventsContainer.addView(eventView);
            }
        }
    }

    private void applyCompletionStyle(CardView cardEvent, TextView tvTitle, boolean completed) {
        if (completed) {
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tvTitle.setTextColor(ContextCompat.getColor(context, R.color.text_gray));
            cardEvent.setAlpha(0.65f);
        } else {
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            tvTitle.setTextColor(ContextCompat.getColor(context, R.color.text_black));
            cardEvent.setAlpha(1.0f);
        }
    }

    @Override
    public int getItemCount() {
        return hours.size();
    }

    static class TimelineViewHolder extends RecyclerView.ViewHolder {
        TextView tvHourLabel;
        ViewGroup layoutEventsContainer;

        public TimelineViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHourLabel = itemView.findViewById(R.id.tv_hour_label);
            layoutEventsContainer = itemView.findViewById(R.id.layout_events_container);
        }
    }
}
