package com.hiennd325.btl_android.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Task implements Serializable {
    public static final int REMINDER_USE_DEFAULT = -1;
    public static final int REMINDER_DISABLED = -2;
    public static final int MIN_DURATION_MINUTES = 15;
    public static final int MAX_DURATION_MINUTES = 720;

    private long id;
    private String title;
    private Category category;
    private long categoryId;
    private String categoryCode;
    private String categoryName;
    private String categoryColorHex;
    private String date; // Format: "yyyy-MM-dd", or null/empty for Inbox (no date)
    private int startHour; // -1 if not scheduled, or 0 to 23
    private int startMinute; // 0 to 59
    private int durationHours; // legacy synced field (>= 1)
    private int durationMinutes; // 15 to 720 (default 60)
    private int reminderLeadMinutes; // -1 = global default, -2 = disabled, >=0 = custom minutes
    private boolean isCompleted;
    private Priority priority;
    private String notes;
    private RepeatRule repeatRule;
    private List<Subtask> subtasks;
    private List<String> tags;
    private boolean isArchived;

    // Khởi tạo công việc mặc định
    public Task() {
        this.category = Category.OTHERS;
        this.categoryId = 0;
        this.categoryCode = Category.OTHERS.name();
        this.categoryName = null;
        this.categoryColorHex = null;
        this.startHour = -1;
        this.startMinute = 0;
        this.durationHours = 1;
        this.durationMinutes = 60;
        this.reminderLeadMinutes = REMINDER_USE_DEFAULT;
        this.isCompleted = false;
        this.priority = Priority.NONE;
        this.notes = "";
        this.repeatRule = RepeatRule.NONE;
        this.subtasks = new ArrayList<>();
        this.tags = new ArrayList<>();
        this.isArchived = false;
    }

    // Khởi tạo công việc với các thông tin cơ bản
    public Task(long id, String title, Category category, String date, int startHour, int durationHours, boolean isCompleted) {
        this.id = id;
        this.title = title;
        this.category = category != null ? category : Category.OTHERS;
        this.categoryId = 0;
        this.categoryCode = this.category.name();
        this.categoryName = null;
        this.categoryColorHex = null;
        this.date = date;
        this.startHour = startHour;
        this.startMinute = 0;
        this.durationHours = durationHours > 0 ? durationHours : 1;
        this.durationMinutes = this.durationHours * 60;
        this.reminderLeadMinutes = REMINDER_USE_DEFAULT;
        this.isCompleted = isCompleted;
        this.priority = Priority.NONE;
        this.notes = "";
        this.repeatRule = RepeatRule.NONE;
        this.subtasks = new ArrayList<>();
        this.tags = new ArrayList<>();
        this.isArchived = false;
    }

    // Lấy id công việc
    public long getId() { return id; }
    // Gán id công việc
    public void setId(long id) { this.id = id; }

    // Lấy tiêu đề công việc
    public String getTitle() { return title; }
    // Gán tiêu đề công việc
    public void setTitle(String title) { this.title = title; }

    // Lấy danh mục tích hợp
    public Category getCategory() { return category != null ? category : Category.OTHERS; }
    // Gán danh mục tích hợp và đặt lại metadata
    public void setCategory(Category category) {
        this.category = category != null ? category : Category.OTHERS;
        this.categoryCode = this.category.name();
        this.categoryId = 0;
        this.categoryName = null;
        this.categoryColorHex = null;
    }

    // Lấy id danh mục tùy chỉnh
    public long getCategoryId() { return categoryId; }
    // Gán id danh mục tùy chỉnh
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }

    // Lấy mã danh mục
    public String getCategoryCode() {
        if (categoryCode != null && !categoryCode.trim().isEmpty()) return categoryCode;
        return getCategory().name();
    }

    // Gán mã danh mục và đồng bộ enum Category
    public void setCategoryCode(String categoryCode) {
        if (categoryCode == null || categoryCode.trim().isEmpty()) {
            this.categoryCode = Category.OTHERS.name();
            this.category = Category.OTHERS;
        } else {
            this.categoryCode = CategoryItem.normalizeCode(categoryCode);
            this.category = Category.fromString(this.categoryCode);
        }
    }

    // Lấy tên danh mục
    public String getCategoryName() { return categoryName; }
    // Gán tên danh mục
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    // Lấy mã màu hex của danh mục
    public String getCategoryColorHex() { return categoryColorHex; }
    // Gán mã màu hex của danh mục
    public void setCategoryColorHex(String categoryColorHex) { this.categoryColorHex = categoryColorHex; }

    // Áp dụng thông tin từ CategoryItem vào công việc
    public void applyCategoryItem(CategoryItem item) {
        if (item == null) {
            setCategory(Category.OTHERS);
            return;
        }
        this.categoryId = item.getId();
        this.categoryCode = item.getCode();
        this.categoryName = item.getName();
        this.categoryColorHex = item.getColorHex();
        this.category = Category.fromString(item.getCode());
    }

    // Lấy ngày thực hiện
    public String getDate() { return date; }
    // Gán ngày thực hiện (null nếu rỗng)
    public void setDate(String date) {
        this.date = (date != null && !date.trim().isEmpty()) ? date.trim() : null;
    }
    // Kiểm tra công việc có ngày thực hiện không
    public boolean hasDate() { return date != null && !date.trim().isEmpty(); }

    // Lấy giờ bắt đầu
    public int getStartHour() { return startHour; }
    // Gán giờ bắt đầu hợp lệ hoặc bỏ lịch
    public void setStartHour(int startHour) {
        this.startHour = (startHour >= 0 && startHour <= 23) ? startHour : -1;
        if (this.startHour < 0) this.startMinute = 0;
    }

    // Lấy phút bắt đầu
    public int getStartMinute() { return startMinute; }
    // Gán phút bắt đầu trong khoảng 0 đến 59
    public void setStartMinute(int startMinute) {
        this.startMinute = Math.max(0, Math.min(59, startMinute));
    }

    // Kiểm tra công việc đã đặt giờ chưa
    public boolean hasSchedule() { return startHour >= 0 && startHour <= 23; }

    // Tính tổng số phút từ đầu ngày đến lúc bắt đầu
    public int getStartTotalMinutes() {
        return hasSchedule() ? (startHour * 60 + startMinute) : -1;
    }

    // Tính tổng số phút từ đầu ngày đến lúc kết thúc
    public int getEndTotalMinutes() {
        return hasSchedule() ? (startHour * 60 + startMinute + getDurationMinutes()) : -1;
    }

    // Lấy thời lượng tính theo giờ
    public int getDurationHours() { return durationHours; }
    // Gán thời lượng theo giờ và đồng bộ số phút
    public void setDurationHours(int durationHours) {
        this.durationHours = Math.max(1, durationHours);
        this.durationMinutes = Math.max(MIN_DURATION_MINUTES, Math.min(MAX_DURATION_MINUTES, this.durationHours * 60));
    }

    // Lấy thời lượng tính theo phút
    public int getDurationMinutes() {
        return durationMinutes > 0 ? durationMinutes : Math.max(1, durationHours) * 60;
    }

    // Gán thời lượng theo phút và đồng bộ số giờ
    public void setDurationMinutes(int durationMinutes) {
        int clamped = Math.max(MIN_DURATION_MINUTES, Math.min(MAX_DURATION_MINUTES, durationMinutes));
        this.durationMinutes = clamped;
        this.durationHours = Math.max(1, (clamped + 59) / 60);
    }

    // Lấy số phút nhắc trước
    public int getReminderLeadMinutes() { return reminderLeadMinutes; }
    // Gán số phút nhắc trước trong giới hạn hợp lệ
    public void setReminderLeadMinutes(int reminderLeadMinutes) {
        if (reminderLeadMinutes == REMINDER_USE_DEFAULT || reminderLeadMinutes == REMINDER_DISABLED) {
            this.reminderLeadMinutes = reminderLeadMinutes;
        } else if (reminderLeadMinutes >= 0 && reminderLeadMinutes <= 1440) {
            this.reminderLeadMinutes = reminderLeadMinutes;
        } else {
            this.reminderLeadMinutes = REMINDER_USE_DEFAULT;
        }
    }

    // Kiểm tra trạng thái hoàn thành
    public boolean isCompleted() { return isCompleted; }
    // Cập nhật trạng thái hoàn thành
    public void setCompleted(boolean completed) { isCompleted = completed; }

    // Lấy mức ưu tiên
    public Priority getPriority() { return priority != null ? priority : Priority.NONE; }
    // Gán mức ưu tiên
    public void setPriority(Priority priority) { this.priority = priority != null ? priority : Priority.NONE; }

    // Lấy ghi chú
    public String getNotes() { return notes != null ? notes : ""; }
    // Gán ghi chú
    public void setNotes(String notes) { this.notes = notes != null ? notes : ""; }

    // Lấy quy tắc lặp lại
    public RepeatRule getRepeatRule() { return repeatRule != null ? repeatRule : RepeatRule.NONE; }
    // Gán quy tắc lặp lại
    public void setRepeatRule(RepeatRule repeatRule) { this.repeatRule = repeatRule != null ? repeatRule : RepeatRule.NONE; }

    // Lấy danh sách công việc con
    public List<Subtask> getSubtasks() {
        if (subtasks == null) subtasks = new ArrayList<>();
        return subtasks;
    }
    // Gán danh sách công việc con
    public void setSubtasks(List<Subtask> subtasks) { this.subtasks = subtasks; }

    // Kiểm tra công việc có công việc con không
    public boolean hasSubtasks() {
        return subtasks != null && !subtasks.isEmpty();
    }

    // Lấy danh sách thẻ
    public List<String> getTags() {
        if (tags == null) tags = new ArrayList<>();
        return tags;
    }

    // Gán danh sách thẻ
    public void setTags(List<String> tags) {
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    // Kiểm tra công việc đã lưu trữ chưa
    public boolean isArchived() { return isArchived; }
    // Đặt trạng thái lưu trữ
    public void setArchived(boolean archived) { this.isArchived = archived; }
}
