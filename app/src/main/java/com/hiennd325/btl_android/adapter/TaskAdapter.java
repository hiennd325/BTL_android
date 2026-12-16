package com.hiennd325.btl_android.adapter;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TASK = 1;

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onTaskStatusChanged(Task task, boolean isCompleted);
        void onSubtaskStatusChanged(Subtask subtask, boolean isCompleted);
        void onRescheduleTaskClick(Task task);
        void onRescheduleAllOverdueClick();
    }

    private static class ListItem {
        final int viewType;
        final String headerTitle;
        final boolean isOverdue;
        final Task task;

        ListItem(String headerTitle, boolean isOverdue) {
            this.viewType = TYPE_HEADER;
            this.headerTitle = headerTitle;
            this.isOverdue = isOverdue;
            this.task = null;
        }

        ListItem(Task task, boolean isOverdue) {
            this.viewType = TYPE_TASK;
            this.headerTitle = null;
            this.isOverdue = isOverdue;
            this.task = task;
        }
    }

    private final Context context;
    private final List<ListItem> items = new ArrayList<>();
    private final OnTaskClickListener listener;

    public TaskAdapter(Context context, OnTaskClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setTasks(List<Task> newTasks) {
        setSections(Collections.emptyList(), newTasks);
    }

    public void setSections(List<Task> overdueTasks, List<Task> todayTasks) {
        items.clear();
        boolean hasOverdue = overdueTasks != null && !overdueTasks.isEmpty();
        boolean hasToday = todayTasks != null && !todayTasks.isEmpty();
        if (hasOverdue) {
            items.add(new ListItem(context.getString(R.string.section_overdue_format, overdueTasks.size()), true));
            for (Task t : overdueTasks) items.add(new ListItem(t, true));
            if (hasToday) items.add(new ListItem(context.getString(R.string.section_today_format, todayTasks.size()), false));
        }
        if (hasToday) {
            for (Task t : todayTasks) items.add(new ListItem(t, false));
        }
        notifyDataSetChanged();
    }

    public Task getTaskAt(int position) {
        return (position >= 0 && position < items.size()) ? items.get(position).task : null;
    }

    public void removeTaskAt(int position) {
        if (position >= 0 && position < items.size() && items.get(position).viewType == TYPE_TASK) {
            items.remove(position);
            notifyItemRemoved(position);
            if (position - 1 >= 0 && items.get(position - 1).viewType == TYPE_HEADER
                    && (position == items.size() || items.get(position).viewType == TYPE_HEADER)) {
                items.remove(position - 1);
                notifyItemRemoved(position - 1);
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).viewType;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(context);
        return viewType == TYPE_HEADER
                ? new HeaderViewHolder(inf.inflate(R.layout.item_section_header, parent, false))
                : new TaskViewHolder(inf.inflate(R.layout.item_task, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ListItem item = items.get(position);
        if (holder instanceof HeaderViewHolder) ((HeaderViewHolder) holder).bind(item);
        else if (holder instanceof TaskViewHolder && item.task != null) ((TaskViewHolder) holder).bind(item.task, item.isOverdue);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle, tvAction;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_section_title);
            tvAction = itemView.findViewById(R.id.tv_section_action);
        }

        public void bind(ListItem item) {
            tvTitle.setText(item.headerTitle);
            tvTitle.setTextColor(ContextCompat.getColor(context, item.isOverdue ? R.color.priority_high_text : R.color.text_gray));
            tvAction.setVisibility(item.isOverdue ? View.VISIBLE : View.GONE);
            if (item.isOverdue) {
                tvAction.setText(R.string.move_all_to_today);
                tvAction.setOnClickListener(v -> { if (listener != null) listener.onRescheduleAllOverdueClick(); });
            } else {
                tvAction.setOnClickListener(null);
            }
        }
    }

    public class TaskViewHolder extends RecyclerView.ViewHolder {
        private final View layoutContent, viewTaskAccent, layoutSubtaskProgress;
        private final CheckBox cbTask;
        private final TextView tvTitle, tvCategoryBadge, tvTimeBadge, tvNotesPreview;
        private final TextView tvPriorityBadge, tvRepeatBadge, tvTagsBadge, tvOverdueBadge, tvReschedule, tvSubtaskProgress;
        private final ProgressBar pbSubtaskProgress;
        private final LinearLayout layoutSubtasksContainer;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutContent = itemView.findViewById(R.id.layout_task_content);
            viewTaskAccent = itemView.findViewById(R.id.view_task_accent);
            cbTask = itemView.findViewById(R.id.cb_task);
            tvTitle = itemView.findViewById(R.id.tv_task_title);
            tvCategoryBadge = itemView.findViewById(R.id.tv_task_category_badge);
            tvTimeBadge = itemView.findViewById(R.id.tv_task_time_badge);
            tvNotesPreview = itemView.findViewById(R.id.tv_task_notes_preview);
            tvPriorityBadge = itemView.findViewById(R.id.tv_task_priority_badge);
            tvRepeatBadge = itemView.findViewById(R.id.tv_task_repeat_badge);
            tvTagsBadge = itemView.findViewById(R.id.tv_task_tags_badge);
            tvOverdueBadge = itemView.findViewById(R.id.tv_task_overdue_badge);
            tvReschedule = itemView.findViewById(R.id.tv_task_reschedule);
            layoutSubtaskProgress = itemView.findViewById(R.id.layout_subtask_progress);
            pbSubtaskProgress = itemView.findViewById(R.id.pb_subtask_progress);
            tvSubtaskProgress = itemView.findViewById(R.id.tv_subtask_progress);
            layoutSubtasksContainer = itemView.findViewById(R.id.layout_subtasks_container);
        }

        public void bind(Task task, boolean isOverdue) {
            tvTitle.setText(task.getTitle());
            cbTask.setOnCheckedChangeListener(null);
            cbTask.setChecked(task.isCompleted());
            updateTextStyle(tvTitle, task.isCompleted());
            updateAccentColor(task, isOverdue);
            cbTask.setOnCheckedChangeListener((bv, checked) -> {
                task.setCompleted(checked);
                updateTextStyle(tvTitle, checked);
                updateAccentColor(task, isOverdue);
                if (listener != null) listener.onTaskStatusChanged(task, checked);
            });

            Category cat = task.getCategory();
            tvCategoryBadge.setText(UiUtils.getCategoryBadgeText(context, cat));
            tvCategoryBadge.setTextColor(ContextCompat.getColor(context, cat.getBadgeTextColorRes()));
            UiUtils.applyBadgePillBackground(tvCategoryBadge, ContextCompat.getColor(context, cat.getBadgeBgRes()));

            boolean hasTime = task.getStartHour() >= 0 && task.getStartHour() <= 23;
            tvTimeBadge.setVisibility(hasTime ? View.VISIBLE : View.GONE);
            if (hasTime) {
                tvTimeBadge.setText(UiUtils.formatTaskTimeBadge(context, task.getStartHour(), task.getDurationHours()));
                tvTimeBadge.setTextColor(ContextCompat.getColor(context, R.color.text_black));
                UiUtils.applyBadgePillBackground(tvTimeBadge, ContextCompat.getColor(context, R.color.divider_color));
            }

            String notes = task.getNotes() != null ? task.getNotes().trim() : "";
            tvNotesPreview.setVisibility(notes.isEmpty() ? View.GONE : View.VISIBLE);
            if (!notes.isEmpty()) tvNotesPreview.setText(notes);

            Priority pri = task.getPriority();
            tvPriorityBadge.setVisibility(pri != Priority.NONE ? View.VISIBLE : View.GONE);
            if (pri != Priority.NONE) {
                tvPriorityBadge.setText(UiUtils.getPriorityLabel(context, pri));
                int textRes = pri == Priority.HIGH ? R.color.priority_high_text : pri == Priority.MEDIUM ? R.color.priority_medium_text : R.color.priority_low_text;
                int bgRes = pri == Priority.HIGH ? R.color.priority_high_bg : pri == Priority.MEDIUM ? R.color.priority_medium_bg : R.color.priority_low_bg;
                tvPriorityBadge.setTextColor(ContextCompat.getColor(context, textRes));
                UiUtils.applyBadgePillBackground(tvPriorityBadge, ContextCompat.getColor(context, bgRes));
            }

            RepeatRule rep = task.getRepeatRule();
            tvRepeatBadge.setVisibility(rep != RepeatRule.NONE ? View.VISIBLE : View.GONE);
            if (rep != RepeatRule.NONE) {
                tvRepeatBadge.setText(UiUtils.getRepeatLabel(context, rep));
                UiUtils.applyBadgePillBackground(tvRepeatBadge, ContextCompat.getColor(context, R.color.divider_color));
            }

            String formattedTags = formatTagsBadge(task.getTags());
            tvTagsBadge.setVisibility(formattedTags != null ? View.VISIBLE : View.GONE);
            if (formattedTags != null) {
                tvTagsBadge.setText(formattedTags);
                tvTagsBadge.setTextColor(ContextCompat.getColor(context, R.color.text_gray));
                UiUtils.applyBadgePillBackground(tvTagsBadge, ContextCompat.getColor(context, R.color.divider_color));
            }

            tvOverdueBadge.setVisibility(isOverdue ? View.VISIBLE : View.GONE);
            tvReschedule.setVisibility(isOverdue ? View.VISIBLE : View.GONE);
            if (isOverdue) {
                Date parsed = DateUtils.parseDbDate(task.getDate());
                tvOverdueBadge.setText(context.getString(R.string.overdue_date_format, parsed != null ? DateUtils.formatHeaderDate(parsed) : task.getDate()));
                UiUtils.applyBadgePillBackground(tvOverdueBadge, ContextCompat.getColor(context, R.color.priority_high_bg));
                tvReschedule.setOnClickListener(v -> { if (listener != null) listener.onRescheduleTaskClick(task); });
            } else {
                tvReschedule.setOnClickListener(null);
            }

            bindSubtasks(task);
            layoutContent.setOnClickListener(v -> { if (listener != null) listener.onTaskClick(task); });
        }

        private void bindSubtasks(Task task) {
            layoutSubtasksContainer.removeAllViews();
            updateSubtaskProgress(task);
            if (!task.hasSubtasks()) {
                layoutSubtasksContainer.setVisibility(View.GONE);
                return;
            }
            layoutSubtasksContainer.setVisibility(View.VISIBLE);
            LayoutInflater inf = LayoutInflater.from(context);
            for (Subtask sub : task.getSubtasks()) {
                View v = inf.inflate(R.layout.item_subtask_row, layoutSubtasksContainer, false);
                CheckBox cb = v.findViewById(R.id.cb_subtask);
                TextView tv = v.findViewById(R.id.tv_subtask_title);
                tv.setText(sub.getTitle());
                cb.setChecked(sub.isCompleted());
                updateTextStyle(tv, sub.isCompleted());
                cb.setOnCheckedChangeListener((bv, checked) -> {
                    sub.setCompleted(checked);
                    updateTextStyle(tv, checked);
                    updateSubtaskProgress(task);
                    if (listener != null) listener.onSubtaskStatusChanged(sub, checked);
                });
                layoutSubtasksContainer.addView(v);
            }
        }

        private void updateSubtaskProgress(Task task) {
            if (!task.hasSubtasks()) {
                layoutSubtaskProgress.setVisibility(View.GONE);
                return;
            }
            int total = task.getSubtasks().size(), done = 0;
            for (Subtask s : task.getSubtasks()) if (s.isCompleted()) done++;
            layoutSubtaskProgress.setVisibility(View.VISIBLE);
            pbSubtaskProgress.setMax(total);
            pbSubtaskProgress.setProgress(done);
            tvSubtaskProgress.setText(context.getString(R.string.subtask_progress_format, done, total));
        }

        private void updateAccentColor(Task task, boolean isOverdue) {
            int colorRes;
            if (!task.isCompleted() && (isOverdue || task.getPriority() == Priority.HIGH)) {
                colorRes = R.color.delete_red;
            } else if (task.isCompleted()) {
                colorRes = R.color.divider_color;
            } else {
                colorRes = task.getCategory().getAccentColorRes();
            }
            viewTaskAccent.setBackgroundColor(ContextCompat.getColor(context, colorRes));
        }

        private String formatTagsBadge(List<String> tags) {
            if (tags == null || tags.isEmpty()) return null;
            StringBuilder sb = new StringBuilder();
            for (String tag : tags) {
                if (tag == null) continue;
                String trimmed = tag.trim();
                if (trimmed.isEmpty()) continue;
                if (sb.length() > 0) sb.append(" · ");
                sb.append('#').append(trimmed);
            }
            return sb.length() > 0 ? sb.toString() : null;
        }

        private void updateTextStyle(TextView tv, boolean completed) {
            tv.setPaintFlags(completed ? (tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG)
                    : (tv.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG));
            tv.setTextColor(ContextCompat.getColor(context, completed ? R.color.text_gray : R.color.text_black));
        }
    }
}
