package com.hiennd325.btl_android.util;

import android.util.Log;

import com.hiennd325.btl_android.model.RepeatRule;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

public final class DateUtils {

    private static final String TAG = "DateUtils";
    private static final Pattern STRICT_DB_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    private static final ThreadLocal<SimpleDateFormat> DB_DATE_FORMAT =
            ThreadLocal.withInitial(() -> {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                sdf.setLenient(false);
                return sdf;
            });

    private static final ThreadLocal<SimpleDateFormat> HEADER_DATE_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("d MMM", Locale.getDefault()));

    private static final ThreadLocal<SimpleDateFormat> DISPLAY_DATE_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()));

    private static final ThreadLocal<SimpleDateFormat> DAY_NAME_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("EEE", Locale.getDefault()));

    private static final ThreadLocal<SimpleDateFormat> DAY_NUMBER_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("d", Locale.getDefault()));

    private DateUtils() {
    }

    public static String formatDbDate(Date date) {
        return DB_DATE_FORMAT.get().format(date);
    }

    public static Date parseDbDate(String dateString) {
        if (dateString == null || !STRICT_DB_DATE_PATTERN.matcher(dateString).matches()) {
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

    public static String getNextRepeatDate(String dateString, RepeatRule rule) {
        if (rule == null || rule == RepeatRule.NONE) {
            return dateString;
        }
        Date date = parseDbDate(dateString);
        if (date == null) {
            date = new Date();
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        switch (rule) {
            case DAILY:
                cal.add(Calendar.DAY_OF_MONTH, 1);
                break;
            case WEEKLY:
                cal.add(Calendar.WEEK_OF_YEAR, 1);
                break;
            case MONTHLY:
                cal.add(Calendar.MONTH, 1);
                break;
            default:
                break;
        }
        return formatDbDate(cal.getTime());
    }
}
