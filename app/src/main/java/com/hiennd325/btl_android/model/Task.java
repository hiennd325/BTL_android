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

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Category getCategory() { return category != null ? category : Category.OTHERS; }
    public void setCategory(Category category) {
        this.category = category != null ? category : Category.OTHERS;
        this.categoryCode = this.category.name();
        this.categoryId = 0;
        this.categoryName = null;
        this.categoryColorHex = null;
    }

    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }

    public String getCategoryCode() {
        if (categoryCode != null && !categoryCode.trim().isEmpty()) return categoryCode;
        return getCategory().name();
    }

    public void setCategoryCode(String categoryCode) {
        if (categoryCode == null || categoryCode.trim().isEmpty()) {
            this.categoryCode = Category.OTHERS.name();
            this.category = Category.OTHERS;
        } else {
            this.categoryCode = CategoryItem.normalizeCode(categoryCode);
            this.category = Category.fromString(this.categoryCode);
        }
    }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getCategoryColorHex() { return categoryColorHex; }
    public void setCategoryColorHex(String categoryColorHex) { this.categoryColorHex = categoryColorHex; }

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

    public String getDate() { return date; }
    public void setDate(String date) {
        this.date = (date != null && !date.trim().isEmpty()) ? date.trim() : null;
    }
    public boolean hasDate() { return date != null && !date.trim().isEmpty(); }

    public int getStartHour() { return startHour; }
    public void setStartHour(int startHour) {
        this.startHour = (startHour >= 0 && startHour <= 23) ? startHour : -1;
        if (this.startHour < 0) this.startMinute = 0;
    }

    public int getStartMinute() { return startMinute; }
    public void setStartMinute(int startMinute) {
        this.startMinute = Math.max(0, Math.min(59, startMinute));
    }

    public boolean hasSchedule() { return startHour >= 0 && startHour <= 23; }

    public int getStartTotalMinutes() {
        return hasSchedule() ? (startHour * 60 + startMinute) : -1;
    }

    public int getEndTotalMinutes() {
        return hasSchedule() ? (startHour * 60 + startMinute + getDurationMinutes()) : -1;
    }

    public int getDurationHours() { return durationHours; }
    public void setDurationHours(int durationHours) {
        this.durationHours = Math.max(1, durationHours);
        this.durationMinutes = Math.max(MIN_DURATION_MINUTES, Math.min(MAX_DURATION_MINUTES, this.durationHours * 60));
    }

    public int getDurationMinutes() {
        return durationMinutes > 0 ? durationMinutes : Math.max(1, durationHours) * 60;
    }

    public void setDurationMinutes(int durationMinutes) {
        int clamped = Math.max(MIN_DURATION_MINUTES, Math.min(MAX_DURATION_MINUTES, durationMinutes));
        this.durationMinutes = clamped;
        this.durationHours = Math.max(1, (clamped + 59) / 60);
    }

    public int getReminderLeadMinutes() { return reminderLeadMinutes; }
    public void setReminderLeadMinutes(int reminderLeadMinutes) {
        if (reminderLeadMinutes == REMINDER_USE_DEFAULT || reminderLeadMinutes == REMINDER_DISABLED) {
            this.reminderLeadMinutes = reminderLeadMinutes;
        } else if (reminderLeadMinutes >= 0 && reminderLeadMinutes <= 1440) {
            this.reminderLeadMinutes = reminderLeadMinutes;
        } else {
            this.reminderLeadMinutes = REMINDER_USE_DEFAULT;
        }
    }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public Priority getPriority() { return priority != null ? priority : Priority.NONE; }
    public void setPriority(Priority priority) { this.priority = priority != null ? priority : Priority.NONE; }

    public String getNotes() { return notes != null ? notes : ""; }
    public void setNotes(String notes) { this.notes = notes != null ? notes : ""; }

    public RepeatRule getRepeatRule() { return repeatRule != null ? repeatRule : RepeatRule.NONE; }
    public void setRepeatRule(RepeatRule repeatRule) { this.repeatRule = repeatRule != null ? repeatRule : RepeatRule.NONE; }

    public List<Subtask> getSubtasks() {
        if (subtasks == null) subtasks = new ArrayList<>();
        return subtasks;
    }
    public void setSubtasks(List<Subtask> subtasks) { this.subtasks = subtasks; }

    public boolean hasSubtasks() {
        return subtasks != null && !subtasks.isEmpty();
    }

    public List<String> getTags() {
        if (tags == null) tags = new ArrayList<>();
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    public boolean isArchived() { return isArchived; }
    public void setArchived(boolean archived) { this.isArchived = archived; }
}
