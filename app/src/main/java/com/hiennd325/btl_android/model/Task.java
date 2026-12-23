package com.hiennd325.btl_android.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Task implements Serializable {
    private long id;
    private String title;
    private Category category;
    private long categoryId;
    private String categoryCode;
    private String categoryName;
    private String categoryColorHex;
    private String date; // Format: "yyyy-MM-dd"
    private int startHour; // -1 if not scheduled, or 6 to 18
    private int durationHours; // e.g., 1, 2, 4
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
        this.durationHours = 1;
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
        this.durationHours = durationHours > 0 ? durationHours : 1;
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
    public void setDate(String date) { this.date = date; }

    public int getStartHour() { return startHour; }
    public void setStartHour(int startHour) { this.startHour = startHour; }

    public int getDurationHours() { return durationHours; }
    public void setDurationHours(int durationHours) { this.durationHours = Math.max(1, durationHours); }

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
