package com.hiennd325.btl_android.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;

public final class UiUtils {

    private static final int[][] CHECKED_STATES = new int[][]{
            new int[]{android.R.attr.state_checked},
            new int[]{}
    };

    private UiUtils() {
    }

    public static float dpToPx(Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }

    public static float spToPx(Context context, float sp) {
        return sp * context.getResources().getDisplayMetrics().scaledDensity;
    }

    public static String formatDurationHours(Context context, int durationHours) {
        int hours = Math.max(durationHours, 1);
        return context.getString(R.string.duration_hours_format, hours);
    }

    public static String formatTaskTimeBadge(Context context, int startHour, int durationHours) {
        int hours = Math.max(durationHours, 1);
        return context.getString(R.string.task_time_badge_format, startHour, hours);
    }

    public static String getCategoryDisplayName(Context context, Category category) {
        if (category == null) category = Category.OTHERS;
        switch (category) {
            case HEALTH:
                return context.getString(R.string.cat_health);
            case WORK:
                return context.getString(R.string.cat_work);
            case MENTAL_HEALTH:
                return context.getString(R.string.cat_mental);
            default:
                return context.getString(R.string.cat_others);
        }
    }

    public static String getCategoryBadgeText(Context context, Category category) {
        if (category == null) category = Category.OTHERS;
        switch (category) {
            case HEALTH:
                return context.getString(R.string.cat_health_badge);
            case WORK:
                return context.getString(R.string.cat_work_badge);
            case MENTAL_HEALTH:
                return context.getString(R.string.cat_mental_badge);
            default:
                return context.getString(R.string.cat_others_badge);
        }
    }

    public static String getPriorityLabel(Context context, Priority priority) {
        if (priority == null) priority = Priority.NONE;
        switch (priority) {
            case HIGH:
                return context.getString(R.string.priority_high);
            case MEDIUM:
                return context.getString(R.string.priority_medium);
            case LOW:
                return context.getString(R.string.priority_low);
            default:
                return context.getString(R.string.priority_none);
        }
    }

    public static String getRepeatLabel(Context context, RepeatRule repeatRule) {
        if (repeatRule == null) repeatRule = RepeatRule.NONE;
        switch (repeatRule) {
            case DAILY:
                return context.getString(R.string.repeat_daily);
            case WEEKLY:
                return context.getString(R.string.repeat_weekly);
            case MONTHLY:
                return context.getString(R.string.repeat_monthly);
            default:
                return context.getString(R.string.repeat_none);
        }
    }

    public static void applyBadgePillBackground(View view, int bgColor) {
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.RECTANGLE);
        badgeBg.setCornerRadius(dpToPx(view.getContext(), 4));
        badgeBg.setColor(bgColor);
        view.setBackground(badgeBg);
    }

    public static void applyChoiceChipColors(
            Chip chip,
            @ColorRes int checkedBgRes,
            @ColorRes int checkedStrokeRes,
            @ColorRes int checkedTextRes
    ) {
        Context context = chip.getContext();
        int checkedBg = ContextCompat.getColor(context, checkedBgRes);
        int uncheckedBg = ContextCompat.getColor(context, R.color.background_light);
        int checkedStroke = ContextCompat.getColor(context, checkedStrokeRes);
        int uncheckedStroke = ContextCompat.getColor(context, R.color.input_border);
        int checkedText = ContextCompat.getColor(context, checkedTextRes);
        int uncheckedText = ContextCompat.getColor(context, R.color.text_gray);

        chip.setChipBackgroundColor(new ColorStateList(CHECKED_STATES, new int[]{checkedBg, uncheckedBg}));
        chip.setChipStrokeColor(new ColorStateList(CHECKED_STATES, new int[]{checkedStroke, uncheckedStroke}));
        chip.setTextColor(new ColorStateList(CHECKED_STATES, new int[]{checkedText, uncheckedText}));
        chip.setCheckedIconTint(ColorStateList.valueOf(checkedText));
    }

    public static Snackbar makeSnackbar(View view, @StringRes int resId, int duration) {
        return makeSnackbar(view, view.getContext().getString(resId), duration);
    }

    public static Snackbar makeSnackbar(View view, CharSequence text, int duration) {
        Snackbar snackbar = Snackbar.make(view, text, duration);
        snackbar.setActionTextColor(ContextCompat.getColor(view.getContext(), R.color.snackbar_action_text));
        View root = view.getRootView();
        if (root != null) {
            View bottomNav = root.findViewById(R.id.bottom_navigation);
            if (bottomNav != null && bottomNav.getVisibility() == View.VISIBLE) {
                snackbar.setAnchorView(bottomNav);
            }
        }
        return snackbar;
    }
}
