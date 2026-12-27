package com.hiennd325.btl_android.util;

import android.util.Log;

import com.hiennd325.btl_android.model.RepeatRule;

import java.text.Normalizer;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

public final class DateUtils {

    private static final String TAG = "DateUtils";
    private static final Pattern STRICT_DB_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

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

    // Ngăn khởi tạo trực tiếp lớp tiện ích ngày tháng
    private DateUtils() {
    }

    // Định dạng Date thành chuỗi yyyy-MM-dd để lưu db
    public static String formatDbDate(Date date) {
        return DB_DATE_FORMAT.get().format(date);
    }

    // Chuyển chuỗi yyyy-MM-dd thành đối tượng Date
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

    // Định dạng ngày ngắn gọn hiển thị ở tiêu đề
    public static String formatHeaderDate(Date date) {
        return HEADER_DATE_FORMAT.get().format(date);
    }

    // Định dạng ngày đầy đủ có thứ, ngày, tháng, năm
    public static String formatDisplayDate(Date date) {
        return DISPLAY_DATE_FORMAT.get().format(date);
    }

    // Lấy tên viết tắt của thứ trong tuần
    public static String formatDayName(Date date) {
        return DAY_NAME_FORMAT.get().format(date);
    }

    // Lấy số ngày trong tháng
    public static String formatDayNumber(Date date) {
        return DAY_NUMBER_FORMAT.get().format(date);
    }

    // Tính ngày lặp tiếp theo dựa trên quy tắc lặp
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
            case WEEKDAYS:
                do {
                    cal.add(Calendar.DAY_OF_MONTH, 1);
                } while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY
                        || cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY);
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

    // Tính ngày lặp tiếp theo tránh rơi về quá khứ
    /**
     * Computes the next occurrence date ensuring that completing an overdue recurring task
     * schedules the next occurrence in the future (anchored from todayDate) rather than in the past.
     */
    public static String getNextRepeatDateFromToday(String taskDateString, RepeatRule rule, String todayDateString) {
        if (rule == null || rule == RepeatRule.NONE) {
            return taskDateString;
        }
        String baseDate = taskDateString;
        if (todayDateString != null && parseDbDate(todayDateString) != null) {
            if (baseDate == null || parseDbDate(baseDate) == null || baseDate.compareTo(todayDateString) < 0) {
                baseDate = todayDateString;
            }
        }
        return getNextRepeatDate(baseDate, rule);
    }

    // Chuẩn hóa chuỗi bỏ dấu tiếng Việt để tìm kiếm
    /**
     * Normalizes text for diacritic-insensitive Vietnamese & Latin search (e.g. "Họp nhóm đồ án" -> "hop nhom do an").
     */
    public static String normalizeForSearch(String input) {
        if (input == null) return "";
        String trimmed = input.trim();
        if (trimmed.isEmpty()) return "";
        String decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD);
        String stripped = DIACRITICS_PATTERN.matcher(decomposed).replaceAll("");
        return stripped.replace('đ', 'd').replace('Đ', 'd').toLowerCase(Locale.ROOT);
    }
}
