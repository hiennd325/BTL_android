package com.hiennd325.btl_android.model;

import java.io.Serializable;

public class TagItem implements Serializable {

    public static final String DEFAULT_COLOR_HEX = "#607D8B";

    private long id;
    private String name;
    private String colorHex;
    private int taskCount;

    // Khởi tạo thẻ mặc định
    public TagItem() {
        this.name = "";
        this.colorHex = DEFAULT_COLOR_HEX;
    }

    // Khởi tạo thẻ với số công việc bằng 0
    public TagItem(long id, String name, String colorHex) {
        this(id, name, colorHex, 0);
    }

    // Khởi tạo thẻ đầy đủ thông tin
    public TagItem(long id, String name, String colorHex, int taskCount) {
        this.id = id;
        this.name = name != null ? name.trim() : "";
        this.colorHex = CategoryItem.normalizeColorHex(colorHex != null ? colorHex : DEFAULT_COLOR_HEX);
        this.taskCount = Math.max(0, taskCount);
    }

    // Lấy id thẻ
    public long getId() { return id; }
    // Gán id thẻ
    public void setId(long id) { this.id = id; }

    // Lấy tên thẻ
    public String getName() { return name != null ? name : ""; }
    // Gán tên thẻ
    public void setName(String name) { this.name = name != null ? name.trim() : ""; }

    // Lấy mã màu hex của thẻ
    public String getColorHex() { return colorHex != null ? colorHex : DEFAULT_COLOR_HEX; }
    // Gán mã màu hex đã chuẩn hóa cho thẻ
    public void setColorHex(String colorHex) {
        this.colorHex = CategoryItem.normalizeColorHex(colorHex != null ? colorHex : DEFAULT_COLOR_HEX);
    }

    // Lấy số lượng công việc gắn thẻ
    public int getTaskCount() { return taskCount; }
    // Gán số lượng công việc gắn thẻ
    public void setTaskCount(int taskCount) { this.taskCount = Math.max(0, taskCount); }
}
