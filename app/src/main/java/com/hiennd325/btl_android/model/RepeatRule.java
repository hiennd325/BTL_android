package com.hiennd325.btl_android.model;

import java.util.Locale;

public enum RepeatRule {
    NONE("None"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    private final String label;

    // Khởi tạo quy tắc lặp với nhãn hiển thị
    RepeatRule(String label) {
        this.label = label;
    }

    // Lấy nhãn quy tắc lặp
    public String getLabel() {
        return label;
    }

    // Chuyển chuỗi thành RepeatRule tương ứng
    public static RepeatRule fromString(String value) {
        if (value == null) {
            return NONE;
        }
        try {
            return RepeatRule.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}
