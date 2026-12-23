package com.hiennd325.btl_android.model;

import java.io.Serializable;

public class TagItem implements Serializable {

    public static final String DEFAULT_COLOR_HEX = "#607D8B";

    private long id;
    private String name;
    private String colorHex;
    private int taskCount;

    public TagItem() {
        this.name = "";
        this.colorHex = DEFAULT_COLOR_HEX;
    }

    public TagItem(long id, String name, String colorHex) {
        this(id, name, colorHex, 0);
    }

    public TagItem(long id, String name, String colorHex, int taskCount) {
        this.id = id;
        this.name = name != null ? name.trim() : "";
        this.colorHex = CategoryItem.normalizeColorHex(colorHex != null ? colorHex : DEFAULT_COLOR_HEX);
        this.taskCount = Math.max(0, taskCount);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name != null ? name : ""; }
    public void setName(String name) { this.name = name != null ? name.trim() : ""; }

    public String getColorHex() { return colorHex != null ? colorHex : DEFAULT_COLOR_HEX; }
    public void setColorHex(String colorHex) {
        this.colorHex = CategoryItem.normalizeColorHex(colorHex != null ? colorHex : DEFAULT_COLOR_HEX);
    }

    public int getTaskCount() { return taskCount; }
    public void setTaskCount(int taskCount) { this.taskCount = Math.max(0, taskCount); }
}
