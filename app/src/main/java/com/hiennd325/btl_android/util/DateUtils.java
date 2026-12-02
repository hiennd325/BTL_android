package com.hiennd325.btl_android.util;

import android.util.Log;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private static final String TAG = "DateUtils";

    private static final ThreadLocal<SimpleDateFormat> DB_DATE_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd", Locale.US));

    private static final ThreadLocal<SimpleDateFormat> HEADER_DATE_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("d MMM", Locale.US));

    private static final ThreadLocal<SimpleDateFormat> DISPLAY_DATE_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("EEE, d MMM yyyy", Locale.US));

    private static final ThreadLocal<SimpleDateFormat> DAY_NAME_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("EEE", Locale.US));

    private static final ThreadLocal<SimpleDateFormat> DAY_NUMBER_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("d", Locale.US));

    private DateUtils() {
    }

    public static String formatDbDate(Date date) {
        return DB_DATE_FORMAT.get().format(date);
    }

    public static Date parseDbDate(String dateString) {
        if (dateString == null || dateString.isEmpty()) {
            return null;
        }
        try {
            return DB_DATE_FORMAT.get().parse(dateString);
        } catch (ParseException e) {
            Log.w(TAG, "Failed to parse date: " + dateString, e);
            return null;
        }
    }

    public static String formatHeaderDate(Date date) {
        return HEADER_DATE_FORMAT.get().format(date);
    }

    public static String formatDisplayDate(Date date) {
        return DISPLAY_DATE_FORMAT.get().format(date);
    }

    public static String formatDayName(Date date) {
        return DAY_NAME_FORMAT.get().format(date);
    }

    public static String formatDayNumber(Date date) {
        return DAY_NUMBER_FORMAT.get().format(date);
    }
}
