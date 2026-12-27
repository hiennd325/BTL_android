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

    // Khởi tạo CategoryItem mặc định
    public CategoryItem() {
        this.code = Category.OTHERS.name();
        this.name = Category.OTHERS.getDisplayName();
        this.colorHex = DEFAULT_COLOR_OTHERS;
        this.iconKey = ICON_FOLDER;
        this.isDefault = false;
        this.sortOrder = 0;
    }

    // Khởi tạo CategoryItem đầy đủ thuộc tính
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

    // Lấy id danh mục
    public long getId() { return id; }
    // Gán id danh mục
    public void setId(long id) { this.id = id; }

    // Lấy mã danh mục
    public String getCode() { return code != null ? code : Category.OTHERS.name(); }
    // Gán mã danh mục đã chuẩn hóa
    public void setCode(String code) { this.code = normalizeCode(code); }

    // Lấy tên danh mục
    public String getName() { return name != null ? name : ""; }
    // Gán tên danh mục
    public void setName(String name) { this.name = name != null ? name.trim() : ""; }

    // Lấy mã màu hex của danh mục
    public String getColorHex() { return normalizeColorHex(colorHex); }
    // Gán mã màu hex đã chuẩn hóa
    public void setColorHex(String colorHex) { this.colorHex = normalizeColorHex(colorHex); }

    // Lấy khóa icon của danh mục
    public String getIconKey() { return normalizeIconKey(iconKey); }
    // Gán khóa icon đã chuẩn hóa
    public void setIconKey(String iconKey) { this.iconKey = normalizeIconKey(iconKey); }

    // Kiểm tra có phải danh mục mặc định không
    public boolean isDefault() { return isDefault; }
    // Đặt trạng thái danh mục mặc định
    public void setDefault(boolean aDefault) { isDefault = aDefault; }

    // Lấy thứ tự sắp xếp
    public int getSortOrder() { return sortOrder; }
    // Gán thứ tự sắp xếp
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    // Chuyển sang Category tích hợp nếu khớp mã
    public Category toBuiltInCategoryOrNull() {
        if (code == null) return null;
        for (Category c : Category.values()) {
            if (c.name().equalsIgnoreCase(code.trim())) return c;
        }
        return null;
    }

    // Lấy resource id của icon danh mục
    public int getIconRes() {
        switch (getIconKey()) {
            case ICON_HEART: return R.drawable.ic_heart;
            case ICON_WORK: return R.drawable.ic_work;
            case ICON_MENTAL: return R.drawable.ic_mental_health;
            default: return R.drawable.ic_folder;
        }
    }

    // Chuyển mã màu hex thành giá trị màu int
    public int parseAccentColor(int fallback) {
        try {
            return Color.parseColor(getColorHex());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    // Tạo màu nền nhạt từ màu nhấn và độ mờ
    public int parseSoftBgColor(int fallback, int alpha) {
        int accent = parseAccentColor(fallback);
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    // Chuẩn hóa mã danh mục thành chữ in hoa
    public static String normalizeCode(String raw) {
        if (raw == null || raw.trim().isEmpty()) return Category.OTHERS.name();
        return raw.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_]", "_");
    }

    // Kiểm tra và chuẩn hóa chuỗi màu hex
    public static String normalizeColorHex(String hex) {
        if (hex == null) return DEFAULT_COLOR_OTHERS;
        String trimmed = hex.trim();
        if (trimmed.matches("^#[0-9a-fA-F]{6}$") || trimmed.matches("^#[0-9a-fA-F]{8}$")) {
            return trimmed.toUpperCase(Locale.ROOT);
        }
        return DEFAULT_COLOR_OTHERS;
    }

    // Chuẩn hóa khóa icon về giá trị hợp lệ
    public static String normalizeIconKey(String key) {
        if (key == null) return ICON_FOLDER;
        switch (key.trim().toLowerCase(Locale.ROOT)) {
            case ICON_HEART: return ICON_HEART;
            case ICON_WORK: return ICON_WORK;
            case ICON_MENTAL: return ICON_MENTAL;
            default: return ICON_FOLDER;
        }
    }

    // Lấy màu mặc định cho danh mục tích hợp
    public static String defaultColorFor(Category category) {
        if (category == null) return DEFAULT_COLOR_OTHERS;
        switch (category) {
            case HEALTH: return DEFAULT_COLOR_HEALTH;
            case WORK: return DEFAULT_COLOR_WORK;
            case MENTAL_HEALTH: return DEFAULT_COLOR_MENTAL;
            default: return DEFAULT_COLOR_OTHERS;
        }
    }

    // Lấy khóa icon mặc định cho danh mục tích hợp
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
