package com.hiennd325.btl_android.database;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.hiennd325.btl_android.database.DatabaseHelper.*;

class StatsDao {

    private final DatabaseHelper helper;
    private final CategoryDao categoryDao;

    // Khởi tạo StatsDao với DatabaseHelper và CategoryDao
    StatsDao(DatabaseHelper helper, CategoryDao categoryDao) {
        this.helper = helper;
        this.categoryDao = categoryDao;
    }

    // Lấy số công việc hoàn thành và tổng số trong ngày
    int[] getDailyProgress(String date) {
        if (date == null || date.trim().isEmpty()) return new int[]{0, 0};
        String sql = "SELECT COUNT(*), COALESCE(SUM(CASE WHEN " + COL_TASK_COMPLETED + " = 1 THEN 1 ELSE 0 END), 0)"
                + " FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE + " = ?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{date.trim()})) {
            if (c.moveToFirst()) return new int[]{c.getInt(1), c.getInt(0)};
        }
        return new int[]{0, 0};
    }

    // Đếm số công việc theo từng danh mục tích hợp trong ngày
    Map<Category, Integer> getCategoryCounts(String date) {
        Map<Category, Integer> counts = new HashMap<>();
        for (Category c : Category.values()) counts.put(c, 0);
        if (date == null || date.trim().isEmpty()) return counts;
        String sql = "SELECT " + COL_TASK_CATEGORY + ", COUNT(*) FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE + " = ? GROUP BY " + COL_TASK_CATEGORY;
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{date.trim()})) {
            while (c.moveToNext()) counts.put(Category.fromString(c.getString(0)), c.getInt(1));
        }
        return counts;
    }

    // Đếm số công việc theo mã danh mục trong ngày
    Map<String, Integer> getCategoryCountsByCode(String date) {
        Map<String, Integer> counts = new HashMap<>();
        if (date == null || date.trim().isEmpty()) return counts;
        String sql = "SELECT " + COL_TASK_CATEGORY + ", COUNT(*) FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE + " = ? GROUP BY " + COL_TASK_CATEGORY;
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{date.trim()})) {
            while (c.moveToNext()) {
                String code = c.getString(0);
                if (code != null) counts.put(CategoryItem.normalizeCode(code), c.getInt(1));
            }
        }
        return counts;
    }

    // Tổng hợp dữ liệu thống kê theo khoảng thời gian
    StatsSummary getStatsSummary(String todayDate, StatsRange range) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<CategoryItem> allCategories = categoryDao.getAllCategoriesInternal(db);
        StatsRange safeRange = range != null ? range : StatsRange.ALL;

        int catCount = Category.values().length;
        int[] categoryTotal = new int[catCount];
        int[] categoryDone = new int[catCount];
        Map<String, int[]> dynamicCatCounts = new LinkedHashMap<>();
        for (CategoryItem ci : allCategories) {
            dynamicCatCounts.put(ci.getCode(), new int[]{0, 0}); // [done, total]
        }

        String[] dayLabels = new String[7];
        String[] dayDates = new String[7];
        int[] dayTotal = new int[7];
        int[] dayDone = new int[7];

        Date anchor = DateUtils.parseDbDate(todayDate);
        if (anchor == null) anchor = new Date();
        String normalizedToday = DateUtils.formatDbDate(anchor);

        String minRangeDate = null;
        if (safeRange == StatsRange.WEEK) {
            minRangeDate = offsetDbDate(normalizedToday, -6);
        } else if (safeRange == StatsRange.MONTH) {
            minRangeDate = offsetDbDate(normalizedToday, -29);
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(anchor);
        cal.add(Calendar.DAY_OF_MONTH, -6);
        Map<String, Integer> dayIndexMap = new HashMap<>();
        for (int i = 0; i < 7; i++) {
            Date d = cal.getTime();
            String dbDate = DateUtils.formatDbDate(d);
            dayIndexMap.put(dbDate, i);
            dayDates[i] = dbDate;
            dayLabels[i] = DateUtils.formatDayName(d);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }

        int total = 0;
        int completed = 0;
        int overdue = 0;
        int scheduledMinutes = 0;
        Set<String> completedDates = new HashSet<>();

        String sql = "SELECT " + COL_TASK_CATEGORY + ", " + COL_TASK_DATE + ", " + COL_TASK_COMPLETED
                + ", " + COL_TASK_START_HOUR + ", " + COL_TASK_DURATION + ", " + COL_TASK_DURATION_MINUTES
                + " FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String catStr = c.getString(0);
                String dateStr = c.getString(1);
                boolean isDone = c.getInt(2) == 1;
                int startHour = c.getInt(3);
                int durHours = c.getInt(4);
                int durMins = c.isNull(5) ? Math.max(1, durHours) * 60 : Math.max(Task.MIN_DURATION_MINUTES, c.getInt(5));

                if (isDone && dateStr != null && !dateStr.isEmpty()) {
                    completedDates.add(dateStr);
                }

                if (dateStr != null) {
                    Integer dayIdx = dayIndexMap.get(dateStr);
                    if (dayIdx != null) {
                        dayTotal[dayIdx]++;
                        if (isDone) dayDone[dayIdx]++;
                    }
                }

                if (minRangeDate != null) {
                    if (dateStr == null || dateStr.isEmpty() || dateStr.compareTo(minRangeDate) < 0
                            || dateStr.compareTo(normalizedToday) > 0) {
                        continue;
                    }
                }

                total++;
                if (startHour >= 0) {
                    scheduledMinutes += durMins;
                }
                if (isDone) {
                    completed++;
                } else if (dateStr != null && !dateStr.isEmpty() && dateStr.compareTo(normalizedToday) < 0) {
                    overdue++;
                }

                Category cat = Category.fromString(catStr);
                int idx = cat.ordinal();
                categoryTotal[idx]++;
                if (isDone) categoryDone[idx]++;

                String normCode = CategoryItem.normalizeCode(catStr);
                int[] pair = dynamicCatCounts.get(normCode);
                if (pair == null) pair = dynamicCatCounts.get(Category.OTHERS.name());
                if (pair != null) {
                    pair[1]++;
                    if (isDone) pair[0]++;
                }
            }
        }

        // Compute current completion streak (consecutive days ending today, or yesterday if today has none yet)
        int streak = 0;
        String checkDate = normalizedToday;
        if (!completedDates.contains(checkDate)) {
            checkDate = offsetDbDate(normalizedToday, -1);
        }
        while (completedDates.contains(checkDate)) {
            streak++;
            checkDate = offsetDbDate(checkDate, -1);
        }

        List<CategoryStat> categoryStats = new ArrayList<>();
        for (CategoryItem ci : allCategories) {
            int[] pair = dynamicCatCounts.get(ci.getCode());
            int d = pair != null ? pair[0] : 0;
            int tot = pair != null ? pair[1] : 0;
            categoryStats.add(new CategoryStat(ci.getCode(), ci.getName(), ci.getColorHex(), d, tot));
        }
        int pending = total - completed;
        return new StatsSummary(total, completed, pending, overdue, streak, scheduledMinutes,
                categoryTotal, categoryDone, categoryStats, dayLabels, dayDates, dayTotal, dayDone);
    }

    // Cộng hoặc trừ số ngày từ chuỗi ngày cơ sở
    static String offsetDbDate(String baseDate, int days) {
        Date parsed = DateUtils.parseDbDate(baseDate);
        Calendar cal = Calendar.getInstance();
        if (parsed != null) cal.setTime(parsed);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return DateUtils.formatDbDate(cal.getTime());
    }
}
