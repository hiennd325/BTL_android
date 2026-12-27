package com.hiennd325.btl_android.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class AppPreferences {

    private static final String PREFS_NAME = "btl_todo_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_REMINDER_LEAD_MINUTES = "reminder_lead_minutes";
    private static final String KEY_INITIAL_SEED_COMPLETED = "initial_seed_completed";
    private static final String KEY_QUIET_HOURS_ENABLED = "quiet_hours_enabled";
    private static final String KEY_QUIET_START_MINUTES = "quiet_start_minutes";
    private static final String KEY_QUIET_END_MINUTES = "quiet_end_minutes";

    public static final int DEFAULT_REMINDER_LEAD_MINUTES = 15;
    public static final int[] ALLOWED_LEAD_MINUTES = {0, 5, 15, 30};
    public static final boolean DEFAULT_QUIET_HOURS_ENABLED = false;
    public static final int DEFAULT_QUIET_START_MINUTES = 22 * 60;
    public static final int DEFAULT_QUIET_END_MINUTES = 7 * 60;
    public static final int MIN_QUIET_MINUTES = 0;
    public static final int MAX_QUIET_MINUTES = 1439;

    // Ngăn khởi tạo trực tiếp lớp tiện ích
    private AppPreferences() {
    }

    // Lấy đối tượng SharedPreferences của ứng dụng
    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // Lấy chế độ giao diện sáng/tối đã lưu
    public static int getThemeMode(Context context) {
        if (context == null) {
            return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        int saved = getPrefs(context).getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        if (saved == AppCompatDelegate.MODE_NIGHT_NO
                || saved == AppCompatDelegate.MODE_NIGHT_YES
                || saved == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) {
            return saved;
        }
        return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    }

    // Lưu và áp dụng chế độ giao diện sáng/tối
    public static void setThemeMode(Context context, int mode) {
        if (context == null) {
            return;
        }
        int safeMode = (mode == AppCompatDelegate.MODE_NIGHT_NO
                || mode == AppCompatDelegate.MODE_NIGHT_YES)
                ? mode
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        getPrefs(context).edit().putInt(KEY_THEME_MODE, safeMode).apply();
        AppCompatDelegate.setDefaultNightMode(safeMode);
    }

    // Áp dụng chế độ giao diện đã lưu khi mở app
    public static void applySavedTheme(Context context) {
        AppCompatDelegate.setDefaultNightMode(getThemeMode(context));
    }

    // Lấy số phút nhắc trước mặc định
    public static int getReminderLeadMinutes(Context context) {
        if (context == null) {
            return DEFAULT_REMINDER_LEAD_MINUTES;
        }
        int saved = getPrefs(context).getInt(KEY_REMINDER_LEAD_MINUTES, DEFAULT_REMINDER_LEAD_MINUTES);
        return normalizeLeadMinutes(saved);
    }

    // Lưu số phút nhắc trước mặc định
    public static void setReminderLeadMinutes(Context context, int minutes) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putInt(KEY_REMINDER_LEAD_MINUTES, normalizeLeadMinutes(minutes)).apply();
    }

    // Chuẩn hóa số phút nhắc trước về giá trị hợp lệ
    public static int normalizeLeadMinutes(int minutes) {
        for (int allowed : ALLOWED_LEAD_MINUTES) {
            if (allowed == minutes) {
                return minutes;
            }
        }
        return DEFAULT_REMINDER_LEAD_MINUTES;
    }

    // Kiểm tra đã tạo dữ liệu mẫu lần đầu chưa
    public static boolean hasInitialSeedCompleted(Context context) {
        if (context == null) {
            return false;
        }
        return getPrefs(context).getBoolean(KEY_INITIAL_SEED_COMPLETED, false);
    }

    // Đánh dấu đã hoàn tất tạo dữ liệu mẫu
    public static void markInitialSeedCompleted(Context context) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putBoolean(KEY_INITIAL_SEED_COMPLETED, true).apply();
    }

    // Giới hạn số phút giờ yên lặng từ 0 đến 1439
    public static int normalizeQuietMinutes(int minutes) {
        if (minutes < MIN_QUIET_MINUTES) {
            return MIN_QUIET_MINUTES;
        }
        if (minutes > MAX_QUIET_MINUTES) {
            return MAX_QUIET_MINUTES;
        }
        return minutes;
    }

    // Kiểm tra tính năng giờ yên lặng có bật không
    public static boolean isQuietHoursEnabled(Context context) {
        if (context == null) {
            return DEFAULT_QUIET_HOURS_ENABLED;
        }
        return getPrefs(context).getBoolean(KEY_QUIET_HOURS_ENABLED, DEFAULT_QUIET_HOURS_ENABLED);
    }

    // Bật hoặc tắt chế độ giờ yên lặng
    public static void setQuietHoursEnabled(Context context, boolean enabled) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putBoolean(KEY_QUIET_HOURS_ENABLED, enabled).apply();
    }

    // Lấy phút bắt đầu giờ yên lặng
    public static int getQuietStartMinutes(Context context) {
        if (context == null) {
            return DEFAULT_QUIET_START_MINUTES;
        }
        return normalizeQuietMinutes(getPrefs(context).getInt(KEY_QUIET_START_MINUTES, DEFAULT_QUIET_START_MINUTES));
    }

    // Lưu phút bắt đầu giờ yên lặng
    public static void setQuietStartMinutes(Context context, int minutes) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putInt(KEY_QUIET_START_MINUTES, normalizeQuietMinutes(minutes)).apply();
    }

    // Lấy phút kết thúc giờ yên lặng
    public static int getQuietEndMinutes(Context context) {
        if (context == null) {
            return DEFAULT_QUIET_END_MINUTES;
        }
        return normalizeQuietMinutes(getPrefs(context).getInt(KEY_QUIET_END_MINUTES, DEFAULT_QUIET_END_MINUTES));
    }

    // Lưu phút kết thúc giờ yên lặng
    public static void setQuietEndMinutes(Context context, int minutes) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putInt(KEY_QUIET_END_MINUTES, normalizeQuietMinutes(minutes)).apply();
    }
}
