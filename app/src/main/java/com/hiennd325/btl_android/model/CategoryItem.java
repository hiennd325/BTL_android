package com.hiennd325.btl_android.model;

import android.graphics.Color;

import com.hiennd325.btl_android.R;

import java.io.Serializable;
import java.util.Locale;

public class CategoryItem implements Serializable {

    public static final String ICON_HEART = "heart";
    public static final String ICON_WORK = "work";
    public static final String ICON_MENTAL = "mental";
    public static final String ICON_FOLDER = "folder";

    public static final String DEFAULT_COLOR_HEALTH = "#5686F5";
    public static final String DEFAULT_COLOR_WORK = "#5DB075";
    public static final String DEFAULT_COLOR_MENTAL = "#9B51E0";
    public static final String DEFAULT_COLOR_OTHERS = "#8C8C8C";

    private long id;
    private String code;
    private String name;
    private String colorHex;
    private String iconKey;
    private boolean isDefault;
    private int sortOrder;

    public CategoryItem() {
        this.code = Category.OTHERS.name();
        this.name = Category.OTHERS.getDisplayName();
        this.colorHex = DEFAULT_COLOR_OTHERS;
        this.iconKey = ICON_FOLDER;
        this.isDefault = false;
        this.sortOrder = 0;
    }

    public CategoryItem(long id, String code, String name, String colorHex, String iconKey,
                        boolean isDefault, int sortOrder) {
        this.id = id;
        this.code = normalizeCode(code);
        this.name = name != null ? name.trim() : "";
        this.colorHex = normalizeColorHex(colorHex);
        this.iconKey = normalizeIconKey(iconKey);
        this.isDefault = isDefault;
        this.sortOrder = sortOrder;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCode() { return code != null ? code : Category.OTHERS.name(); }
    public void setCode(String code) { this.code = normalizeCode(code); }

    public String getName() { return name != null ? name : ""; }
    public void setName(String name) { this.name = name != null ? name.trim() : ""; }

    public String getColorHex() { return normalizeColorHex(colorHex); }
    public void setColorHex(String colorHex) { this.colorHex = normalizeColorHex(colorHex); }

    public String getIconKey() { return normalizeIconKey(iconKey); }
    public void setIconKey(String iconKey) { this.iconKey = normalizeIconKey(iconKey); }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public Category toBuiltInCategoryOrNull() {
        if (code == null) return null;
        for (Category c : Category.values()) {
            if (c.name().equalsIgnoreCase(code.trim())) return c;
        }
        return null;
    }

    public int getIconRes() {
        switch (getIconKey()) {
            case ICON_HEART: return R.drawable.ic_heart;
            case ICON_WORK: return R.drawable.ic_work;
            case ICON_MENTAL: return R.drawable.ic_mental_health;
            default: return R.drawable.ic_folder;
        }
    }

    public int parseAccentColor(int fallback) {
        try {
            return Color.parseColor(getColorHex());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public int parseSoftBgColor(int fallback, int alpha) {
        int accent = parseAccentColor(fallback);
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    public static String normalizeCode(String raw) {
        if (raw == null || raw.trim().isEmpty()) return Category.OTHERS.name();
        return raw.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_]", "_");
    }

    public static String normalizeColorHex(String hex) {
        if (hex == null) return DEFAULT_COLOR_OTHERS;
        String trimmed = hex.trim();
        if (trimmed.matches("^#[0-9a-fA-F]{6}$") || trimmed.matches("^#[0-9a-fA-F]{8}$")) {
            return trimmed.toUpperCase(Locale.ROOT);
        }
        return DEFAULT_COLOR_OTHERS;
    }

    public static String normalizeIconKey(String key) {
        if (key == null) return ICON_FOLDER;
        switch (key.trim().toLowerCase(Locale.ROOT)) {
            case ICON_HEART: return ICON_HEART;
            case ICON_WORK: return ICON_WORK;
            case ICON_MENTAL: return ICON_MENTAL;
            default: return ICON_FOLDER;
        }
    }

    public static String defaultColorFor(Category category) {
        if (category == null) return DEFAULT_COLOR_OTHERS;
        switch (category) {
            case HEALTH: return DEFAULT_COLOR_HEALTH;
            case WORK: return DEFAULT_COLOR_WORK;
            case MENTAL_HEALTH: return DEFAULT_COLOR_MENTAL;
            default: return DEFAULT_COLOR_OTHERS;
        }
    }

    public static String defaultIconFor(Category category) {
        if (category == null) return ICON_FOLDER;
        switch (category) {
            case HEALTH: return ICON_HEART;
            case WORK: return ICON_WORK;
            case MENTAL_HEALTH: return ICON_MENTAL;
            default: return ICON_FOLDER;
        }
    }
}
