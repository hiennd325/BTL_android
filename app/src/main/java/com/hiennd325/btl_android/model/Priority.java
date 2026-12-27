package com.hiennd325.btl_android.model;

import java.util.Locale;

public enum Priority {
    NONE(0, "None"),
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High");

    private final int level;
    private final String label;

    // Khởi tạo mức ưu tiên với cấp độ và nhãn
    Priority(int level, String label) {
        this.level = level;
        this.label = label;
    }

    // Lấy cấp độ ưu tiên
    public int getLevel() {
        return level;
    }

    // Lấy nhãn hiển thị mức ưu tiên
    public String getLabel() {
        return label;
    }

    // Chuyển cấp độ số thành Priority tương ứng
    public static Priority fromLevel(int level) {
        for (Priority p : values()) {
            if (p.level == level) {
                return p;
            }
        }
        return NONE;
    }

    // Chuyển chuỗi thành Priority tương ứng
    public static Priority fromString(String value) {
        if (value == null) {
            return NONE;
        }
        try {
            return Priority.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}
