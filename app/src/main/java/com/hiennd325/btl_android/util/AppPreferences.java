package com.hiennd325.btl_android.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class AppPreferences {

    private static final String PREFS_NAME = "btl_todo_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_REMINDER_LEAD_MINUTES = "reminder_lead_minutes";
    private static final String KEY_INITIAL_SEED_COMPLETED = "initial_seed_completed";

    public static final int DEFAULT_REMINDER_LEAD_MINUTES = 15;
    public static final int[] ALLOWED_LEAD_MINUTES = {0, 5, 15, 30};

    private AppPreferences() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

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

    public static void applySavedTheme(Context context) {
        AppCompatDelegate.setDefaultNightMode(getThemeMode(context));
    }

    public static int getReminderLeadMinutes(Context context) {
        if (context == null) {
            return DEFAULT_REMINDER_LEAD_MINUTES;
        }
        int saved = getPrefs(context).getInt(KEY_REMINDER_LEAD_MINUTES, DEFAULT_REMINDER_LEAD_MINUTES);
        return normalizeLeadMinutes(saved);
    }

    public static void setReminderLeadMinutes(Context context, int minutes) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putInt(KEY_REMINDER_LEAD_MINUTES, normalizeLeadMinutes(minutes)).apply();
    }

    public static int normalizeLeadMinutes(int minutes) {
        for (int allowed : ALLOWED_LEAD_MINUTES) {
            if (allowed == minutes) {
                return minutes;
            }
        }
        return DEFAULT_REMINDER_LEAD_MINUTES;
    }

    public static boolean hasInitialSeedCompleted(Context context) {
        if (context == null) {
            return false;
        }
        return getPrefs(context).getBoolean(KEY_INITIAL_SEED_COMPLETED, false);
    }

    public static void markInitialSeedCompleted(Context context) {
        if (context == null) {
            return;
        }
        getPrefs(context).edit().putBoolean(KEY_INITIAL_SEED_COMPLETED, true).apply();
    }
}
