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
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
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
import java.util.Objects;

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

        // Khởi tạo item tiêu đề nhóm
        ListItem(String headerTitle, boolean isOverdue) {
            this.viewType = TYPE_HEADER;
            this.headerTitle = headerTitle;
            this.isOverdue = isOverdue;
            this.task = null;
        }

        // Khởi tạo item công việc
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
    private boolean showDateBadge;

    // Khởi tạo TaskAdapter với context và listener
    public TaskAdapter(Context context, OnTaskClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    // Bật hoặc tắt hiển thị badge ngày trên thẻ
    public void setShowDateBadge(boolean showDateBadge) {
        this.showDateBadge = showDateBadge;
    }

    // Cập nhật danh sách công việc không có mục quá hạn
    public void setTasks(List<Task> newTasks) {
        setSections(Collections.emptyList(), newTasks, R.string.section_today_format);
    }

    // Cập nhật nhóm quá hạn và nhóm công việc hôm nay
    public void setSections(List<Task> overdueTasks, List<Task> todayTasks) {
        setSections(overdueTasks, todayTasks, R.string.section_today_format);
    }

    // Cập nhật danh sách theo nhóm và tính diff hiển thị
    public void setSections(List<Task> overdueTasks, List<Task> mainTasks, @StringRes int mainSectionTitleRes) {
        List<ListItem> newItems = new ArrayList<>();
        boolean hasOverdue = overdueTasks != null && !overdueTasks.isEmpty();
        boolean hasMain = mainTasks != null && !mainTasks.isEmpty();
        if (hasOverdue) {
            newItems.add(new ListItem(context.getString(R.string.section_overdue_format, overdueTasks.size()), true));
            for (Task t : overdueTasks) newItems.add(new ListItem(t, true));
            if (hasMain) newItems.add(new ListItem(context.getString(mainSectionTitleRes, mainTasks.size()), false));
        }
        if (hasMain) {
            for (Task t : mainTasks) newItems.add(new ListItem(t, false));
        }

        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            // Trả về số phần tử của danh sách cũ
            @Override public int getOldListSize() { return items.size(); }
            // Trả về số phần tử của danh sách mới
            @Override public int getNewListSize() { return newItems.size(); }

            // Kiểm tra hai item có cùng đại diện một mục không
            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                ListItem o = items.get(oldPos);
                ListItem n = newItems.get(newPos);
                if (o.viewType != n.viewType) return false;
                if (o.viewType == TYPE_HEADER) return o.isOverdue == n.isOverdue;
                return o.task != null && n.task != null && o.task.getId() == n.task.getId();
            }

            // Kiểm tra nội dung hai item có giống hệt nhau không
            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                ListItem o = items.get(oldPos);
                ListItem n = newItems.get(newPos);
                if (o.viewType == TYPE_HEADER) {
                    return Objects.equals(o.headerTitle, n.headerTitle) && o.isOverdue == n.isOverdue;
                }
                if (o.task == null || n.task == null) return false;
                Task a = o.task, b = n.task;
                return o.isOverdue == n.isOverdue
                        && a.isCompleted() == b.isCompleted()
                        && a.getStartHour() == b.getStartHour()
                        && a.getStartMinute() == b.getStartMinute()
                        && a.getDurationHours() == b.getDurationHours()
                        && a.getDurationMinutes() == b.getDurationMinutes()
                        && a.getReminderLeadMinutes() == b.getReminderLeadMinutes()
                        && a.getCategory() == b.getCategory()
                        && Objects.equals(a.getCategoryCode(), b.getCategoryCode())
                        && Objects.equals(a.getCategoryName(), b.getCategoryName())
                        && Objects.equals(a.getCategoryColorHex(), b.getCategoryColorHex())
                        && a.getPriority() == b.getPriority()
                        && a.getRepeatRule() == b.getRepeatRule()
                        && Objects.equals(a.getTitle(), b.getTitle())
                        && Objects.equals(a.getDate(), b.getDate())
                        && Objects.equals(a.getNotes(), b.getNotes())
                        && Objects.equals(a.getTags(), b.getTags())
                        && subtasksEqual(a.getSubtasks(), b.getSubtasks());
            }

            // So sánh hai danh sách công việc con
            private boolean subtasksEqual(List<Subtask> a, List<Subtask> b) {
                int sa = a == null ? 0 : a.size();
                int sb = b == null ? 0 : b.size();
                if (sa != sb) return false;
                for (int i = 0; i < sa; i++) {
                    Subtask x = a.get(i), y = b.get(i);
                    if (x.getId() != y.getId() || x.isCompleted() != y.isCompleted()
                            || !Objects.equals(x.getTitle(), y.getTitle())) {
                        return false;
                    }
                }
                return true;
            }
        });

        items.clear();
        items.addAll(newItems);
        diff.dispatchUpdatesTo(this);
    }

    // Lấy công việc tại vị trí trong adapter
    public Task getTaskAt(int position) {
        return (position >= 0 && position < items.size()) ? items.get(position).task : null;
    }

    // Xóa tạm công việc tại vị trí và ẩn tiêu đề rỗng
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

    // Trả về loại view của item tại vị trí
    @Override
    public int getItemViewType(int position) {
        return items.get(position).viewType;
    }

    // Tạo ViewHolder cho tiêu đề hoặc công việc
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(context);
        return viewType == TYPE_HEADER
                ? new HeaderViewHolder(inf.inflate(R.layout.item_section_header, parent, false))
                : new TaskViewHolder(inf.inflate(R.layout.item_task, parent, false));
    }

    // Gắn dữ liệu vào ViewHolder tương ứng
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ListItem item = items.get(position);
        if (holder instanceof HeaderViewHolder) ((HeaderViewHolder) holder).bind(item);
        else if (holder instanceof TaskViewHolder && item.task != null) ((TaskViewHolder) holder).bind(item.task, item.isOverdue);
    }

    // Trả về tổng số item hiển thị
    @Override
    public int getItemCount() {
        return items.size();
    }

    public class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle, tvAction;

        // Ánh xạ view cho tiêu đề nhóm
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_section_title);
            tvAction = itemView.findViewById(R.id.tv_section_action);
        }

        // Gắn nội dung và hành động cho tiêu đề nhóm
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
        private final View layoutContent, viewTaskAccent, layoutSubtaskProgress, flTaskCheckbox;
        private final CheckBox cbTask;
        private final TextView tvTitle, tvCategoryBadge, tvDateBadge, tvTimeBadge, tvNotesPreview;
        private final TextView tvPriorityBadge, tvRepeatBadge, tvTagsBadge, tvOverdueBadge, tvReschedule, tvSubtaskProgress;
        private final ProgressBar pbSubtaskProgress;
        private final LinearLayout layoutSubtasksContainer;

        // Ánh xạ các view của thẻ công việc
        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutContent = itemView.findViewById(R.id.layout_task_content);
            viewTaskAccent = itemView.findViewById(R.id.view_task_accent);
            flTaskCheckbox = itemView.findViewById(R.id.fl_task_checkbox);
            cbTask = itemView.findViewById(R.id.cb_task);
            tvTitle = itemView.findViewById(R.id.tv_task_title);
            tvCategoryBadge = itemView.findViewById(R.id.tv_task_category_badge);
            tvDateBadge = itemView.findViewById(R.id.tv_task_date_badge);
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

        // Gắn đầy đủ dữ liệu và sự kiện cho thẻ công việc
        public void bind(Task task, boolean isOverdue) {
            tvTitle.setText(task.getTitle());
            cbTask.setOnCheckedChangeListener(null);
            cbTask.setChecked(task.isCompleted());
            cbTask.setContentDescription(context.getString(R.string.cd_task_checkbox, task.getTitle()));
            updateTextStyle(tvTitle, task.isCompleted());
            updateAccentColor(task, isOverdue);
            cbTask.setOnCheckedChangeListener((bv, checked) -> {
                task.setCompleted(checked);
                updateTextStyle(tvTitle, checked);
                updateAccentColor(task, isOverdue);
                if (listener != null) listener.onTaskStatusChanged(task, checked);
            });
            flTaskCheckbox.setOnClickListener(v -> cbTask.performClick());

            tvCategoryBadge.setText(UiUtils.resolveTaskCategoryBadgeText(context, task));
            tvCategoryBadge.setTextColor(UiUtils.resolveTaskCategoryBadgeTextColor(context, task));
            UiUtils.applyBadgePillBackground(tvCategoryBadge, UiUtils.resolveTaskCategoryBadgeBgColor(context, task));

            boolean shouldShowDate = showDateBadge && !isOverdue;
            if (shouldShowDate && task.hasDate()) {
                tvDateBadge.setVisibility(View.VISIBLE);
                Date parsedDate = DateUtils.parseDbDate(task.getDate());
                tvDateBadge.setText(parsedDate != null ? DateUtils.formatHeaderDate(parsedDate) : task.getDate());
                tvDateBadge.setTextColor(ContextCompat.getColor(context, R.color.text_black));
                UiUtils.applyBadgePillBackground(tvDateBadge, ContextCompat.getColor(context, R.color.divider_color));
            } else if (shouldShowDate) {
                tvDateBadge.setVisibility(View.VISIBLE);
                tvDateBadge.setText(R.string.no_date_badge);
                tvDateBadge.setTextColor(ContextCompat.getColor(context, R.color.text_gray));
                UiUtils.applyBadgePillBackground(tvDateBadge, ContextCompat.getColor(context, R.color.divider_color));
            } else {
                tvDateBadge.setVisibility(View.GONE);
            }

            boolean hasTime = task.hasSchedule();
            tvTimeBadge.setVisibility(hasTime ? View.VISIBLE : View.GONE);
            if (hasTime) {
                tvTimeBadge.setText(UiUtils.formatTaskTimeBadge(
                        context, task.getStartHour(), task.getStartMinute(), task.getDurationMinutes()));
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

        // Hiển thị danh sách công việc con và sự kiện tick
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
                View flSubCb = v.findViewById(R.id.fl_subtask_checkbox);
                CheckBox cb = v.findViewById(R.id.cb_subtask);
                TextView tv = v.findViewById(R.id.tv_subtask_title);
                tv.setText(sub.getTitle());
                cb.setChecked(sub.isCompleted());
                cb.setContentDescription(context.getString(R.string.cd_subtask_checkbox, sub.getTitle()));
                updateTextStyle(tv, sub.isCompleted());
                cb.setOnCheckedChangeListener((bv, checked) -> {
                    sub.setCompleted(checked);
                    updateTextStyle(tv, checked);
                    updateSubtaskProgress(task);
                    if (listener != null) listener.onSubtaskStatusChanged(sub, checked);
                });
                if (flSubCb != null) {
                    flSubCb.setOnClickListener(click -> cb.performClick());
                }
                layoutSubtasksContainer.addView(v);
            }
        }

        // Cập nhật thanh tiến độ công việc con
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

        // Đổi màu thanh nhấn bên trái thẻ công việc
        private void updateAccentColor(Task task, boolean isOverdue) {
            int color;
            if (!task.isCompleted() && (isOverdue || task.getPriority() == Priority.HIGH)) {
                color = ContextCompat.getColor(context, R.color.delete_red);
            } else if (task.isCompleted()) {
                color = ContextCompat.getColor(context, R.color.divider_color);
            } else {
                color = UiUtils.resolveTaskCategoryAccentColor(context, task);
            }
            viewTaskAccent.setBackgroundColor(color);
        }

        // Định dạng danh sách thẻ thành chuỗi hiển thị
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

        // Cập nhật gạch ngang và màu chữ theo trạng thái xong
        private void updateTextStyle(TextView tv, boolean completed) {
            tv.setPaintFlags(completed ? (tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG)
                    : (tv.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG));
            tv.setTextColor(ContextCompat.getColor(context, completed ? R.color.text_gray : R.color.text_black));
        }
    }
}
