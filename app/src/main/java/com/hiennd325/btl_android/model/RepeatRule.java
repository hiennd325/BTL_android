package com.hiennd325.btl_android.model;

import java.util.Locale;

public enum RepeatRule {
    NONE("None"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    private final String label;

    RepeatRule(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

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
