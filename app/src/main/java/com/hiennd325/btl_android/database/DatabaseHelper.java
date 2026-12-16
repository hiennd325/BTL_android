package com.hiennd325.btl_android.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.DateUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    public enum SortOrder { PRIORITY, TIME, TITLE }

    private static final String DATABASE_NAME = "todo_app.db";
    private static final int DATABASE_VERSION = 3;

    public static final String TABLE_TASKS = "tasks";
    public static final String TABLE_SUBTASKS = "subtasks";

    public static final String COL_TASK_ID = "id";
    public static final String COL_TASK_TITLE = "title";
    public static final String COL_TASK_CATEGORY = "category";
    public static final String COL_TASK_DATE = "date";
    public static final String COL_TASK_START_HOUR = "start_hour";
    public static final String COL_TASK_DURATION = "duration_hours";
    public static final String COL_TASK_COMPLETED = "is_completed";
    public static final String COL_TASK_PRIORITY = "priority";
    public static final String COL_TASK_NOTES = "notes";
    public static final String COL_TASK_REPEAT_RULE = "repeat_rule";
    public static final String COL_TASK_NEXT_OCCURRENCE_ID = "next_occurrence_id";
    public static final String COL_TASK_TAGS = "tags";
    public static final String COL_TASK_ARCHIVED = "is_archived";

    public static final String COL_SUBTASK_ID = "id";
    public static final String COL_SUBTASK_TASK_ID = "task_id";
    public static final String COL_SUBTASK_TITLE = "title";
    public static final String COL_SUBTASK_COMPLETED = "is_completed";

    private static final String[][] MIGRATION_COLS = {
            {COL_TASK_PRIORITY, "INTEGER DEFAULT 0"},
            {COL_TASK_NOTES, "TEXT DEFAULT ''"},
            {COL_TASK_REPEAT_RULE, "TEXT DEFAULT 'NONE'"},
            {COL_TASK_NEXT_OCCURRENCE_ID, "INTEGER DEFAULT 0"},
            {COL_TASK_TAGS, "TEXT DEFAULT ''"},
            {COL_TASK_ARCHIVED, "INTEGER DEFAULT 0"}
    };

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new DatabaseHelper(context.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_TASKS + " ("
                + COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TASK_TITLE + " TEXT NOT NULL, "
                + COL_TASK_CATEGORY + " TEXT, "
                + COL_TASK_DATE + " TEXT, "
                + COL_TASK_START_HOUR + " INTEGER DEFAULT -1, "
                + COL_TASK_DURATION + " INTEGER DEFAULT 1, "
                + COL_TASK_COMPLETED + " INTEGER DEFAULT 0, "
                + COL_TASK_PRIORITY + " INTEGER DEFAULT 0, "
                + COL_TASK_NOTES + " TEXT DEFAULT '', "
                + COL_TASK_REPEAT_RULE + " TEXT DEFAULT 'NONE', "
                + COL_TASK_NEXT_OCCURRENCE_ID + " INTEGER DEFAULT 0, "
                + COL_TASK_TAGS + " TEXT DEFAULT '', "
                + COL_TASK_ARCHIVED + " INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE " + TABLE_SUBTASKS + " ("
                + COL_SUBTASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_SUBTASK_TASK_ID + " INTEGER, "
                + COL_SUBTASK_TITLE + " TEXT NOT NULL, "
                + COL_SUBTASK_COMPLETED + " INTEGER DEFAULT 0, "
                + "FOREIGN KEY(" + COL_SUBTASK_TASK_ID + ") REFERENCES "
                + TABLE_TASKS + "(" + COL_TASK_ID + ") ON DELETE CASCADE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        ensureTaskColumns(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) ensureTaskColumns(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    private void ensureTaskColumns(SQLiteDatabase db) {
        Set<String> existing = new HashSet<>();
        try (Cursor c = db.rawQuery("PRAGMA table_info(" + TABLE_TASKS + ")", null)) {
            int idx = c.getColumnIndex("name");
            while (c.moveToNext()) if (idx != -1) existing.add(c.getString(idx));
        }
        if (existing.isEmpty()) return;
        for (String[] col : MIGRATION_COLS) {
            if (!existing.contains(col[0])) {
                db.execSQL("ALTER TABLE " + TABLE_TASKS + " ADD COLUMN " + col[0] + " " + col[1]);
            }
        }
    }

    private interface TxWork<T> { T run(SQLiteDatabase db); }

    private <T> T inTx(TxWork<T> work) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            T result = work.run(db);
            db.setTransactionSuccessful();
            return result;
        } finally {
            db.endTransaction();
        }
    }

    private static ContentValues taskCv(Task t) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_TITLE, t.getTitle());
        cv.put(COL_TASK_CATEGORY, t.getCategory().name());
        cv.put(COL_TASK_DATE, t.getDate());
        cv.put(COL_TASK_START_HOUR, t.getStartHour());
        cv.put(COL_TASK_DURATION, t.getDurationHours());
        cv.put(COL_TASK_COMPLETED, t.isCompleted() ? 1 : 0);
        cv.put(COL_TASK_PRIORITY, t.getPriority().getLevel());
        cv.put(COL_TASK_NOTES, t.getNotes());
        cv.put(COL_TASK_REPEAT_RULE, t.getRepeatRule().name());
        cv.put(COL_TASK_TAGS, serializeTags(t.getTags()));
        cv.put(COL_TASK_ARCHIVED, t.isArchived() ? 1 : 0);
        return cv;
    }

    private static String normalizeTag(String raw) {
        if (raw == null) return "";
        String norm = raw.trim();
        while (norm.startsWith("#")) norm = norm.substring(1).trim();
        return norm;
    }

    public static String serializeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return "";
        List<String> cleaned = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String tag : tags) {
            String norm = normalizeTag(tag);
            if (norm.isEmpty()) continue;
            String key = norm.toLowerCase(Locale.ROOT);
            if (seen.add(key)) cleaned.add(norm);
        }
        if (cleaned.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cleaned.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(cleaned.get(i));
        }
        return sb.toString();
    }

    public static List<String> parseTags(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return out;
        Set<String> seen = new HashSet<>();
        for (String part : raw.split(",")) {
            String norm = normalizeTag(part);
            if (norm.isEmpty()) continue;
            String key = norm.toLowerCase(Locale.ROOT);
            if (seen.add(key)) out.add(norm);
        }
        return out;
    }

    private static ContentValues subtaskCv(Subtask s) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SUBTASK_TASK_ID, s.getTaskId());
        cv.put(COL_SUBTASK_TITLE, s.getTitle());
        cv.put(COL_SUBTASK_COMPLETED, s.isCompleted() ? 1 : 0);
        return cv;
    }

    private void insertSubtasksForTask(SQLiteDatabase db, long taskId, List<Subtask> subtasks) {
        if (subtasks == null) return;
        for (Subtask s : subtasks) {
            s.setTaskId(taskId);
            s.setId(db.insert(TABLE_SUBTASKS, null, subtaskCv(s)));
        }
    }

    private long insertTaskInternal(SQLiteDatabase db, Task task) {
        long id = db.insert(TABLE_TASKS, null, taskCv(task));
        task.setId(id);
        insertSubtasksForTask(db, id, task.getSubtasks());
        return id;
    }

    public long insertTask(Task task) {
        return inTx(db -> insertTaskInternal(db, task));
    }

    public int updateTask(Task task) {
        return inTx(db -> {
            String[] idArg = {String.valueOf(task.getId())};
            boolean scheduleChanged = false;
            try (Cursor c = db.query(TABLE_TASKS, new String[]{COL_TASK_DATE, COL_TASK_REPEAT_RULE},
                    COL_TASK_ID + " = ?", idArg, null, null, null)) {
                if (c.moveToFirst()) {
                    scheduleChanged = !Objects.equals(c.getString(0), task.getDate())
                            || !Objects.equals(c.getString(1), task.getRepeatRule().name());
                }
            }
            ContentValues cv = taskCv(task);
            if (scheduleChanged) cv.put(COL_TASK_NEXT_OCCURRENCE_ID, 0);
            int rows = db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", idArg);
            if (rows > 0) {
                db.delete(TABLE_SUBTASKS, COL_SUBTASK_TASK_ID + " = ?", idArg);
                insertSubtasksForTask(db, task.getId(), task.getSubtasks());
            }
            return rows;
        });
    }

    public void updateTaskCompleted(long taskId, boolean isCompleted) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_COMPLETED, isCompleted ? 1 : 0);
        getWritableDatabase().update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
    }

    public Task rescheduleTaskToDate(long taskId, String newDate) {
        if (taskId <= 0 || newDate == null || newDate.trim().isEmpty()) return null;
        List<Task> res = rescheduleTasksToDates(Collections.singletonMap(taskId, newDate));
        return res.isEmpty() ? null : res.get(0);
    }

    public List<Task> rescheduleTasksToDate(List<Long> taskIds, String newDate) {
        if (taskIds == null || taskIds.isEmpty() || newDate == null || newDate.trim().isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, String> map = new HashMap<>();
        for (Long id : taskIds) if (id != null && id > 0) map.put(id, newDate);
        return rescheduleTasksToDates(map);
    }

    public List<Task> rescheduleTasksToDates(Map<Long, String> taskDates) {
        if (taskDates == null || taskDates.isEmpty()) return new ArrayList<>();
        return inTx(db -> {
            List<Task> updated = new ArrayList<>();
            for (Map.Entry<Long, String> e : taskDates.entrySet()) {
                Long id = e.getKey();
                String date = e.getValue();
                if (id == null || id <= 0 || date == null || date.trim().isEmpty()) continue;
                ContentValues cv = new ContentValues();
                cv.put(COL_TASK_DATE, date.trim());
                cv.put(COL_TASK_NEXT_OCCURRENCE_ID, 0);
                if (db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(id)}) > 0) {
                    Task t = getTaskByIdInternal(db, id);
                    if (t != null) updated.add(t);
                }
            }
            return updated;
        });
    }

    public void setTaskArchived(long taskId, boolean archived) {
        if (taskId <= 0) return;
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_ARCHIVED, archived ? 1 : 0);
        getWritableDatabase().update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
    }

    public List<Task> getArchivedTasks() {
        return queryTasks("SELECT * FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 1 ORDER BY " + COL_TASK_DATE + " DESC, " + COL_TASK_ID + " DESC",
                null, null, true);
    }

    public int deleteTask(long taskId) {
        return inTx(db -> {
            ContentValues clearNext = new ContentValues();
            clearNext.put(COL_TASK_NEXT_OCCURRENCE_ID, 0);
            db.update(TABLE_TASKS, clearNext, COL_TASK_NEXT_OCCURRENCE_ID + " = ?",
                    new String[]{String.valueOf(taskId)});
            return db.delete(TABLE_TASKS, COL_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
        });
    }

    public Task getTaskById(long id) {
        return getTaskByIdInternal(getReadableDatabase(), id);
    }

    private Task getTaskByIdInternal(SQLiteDatabase db, long id) {
        try (Cursor c = db.query(TABLE_TASKS, null, COL_TASK_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                Task t = parseTask(c);
                t.setSubtasks(getSubtasksForTaskInternal(db, t.getId()));
                return t;
            }
        }
        return null;
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter) {
        return getTasks(dateFilter, categoryFilter, null, null, false, SortOrder.PRIORITY);
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery) {
        return getTasks(dateFilter, categoryFilter, searchQuery, null, false, SortOrder.PRIORITY);
    }

    private static String normalizeSearch(String q) {
        if (q == null) return null;
        String t = q.trim();
        return t.isEmpty() ? null : t.toLowerCase(Locale.ROOT);
    }

    private static boolean matchesSearch(Task t, String q) {
        if (q == null) return true;
        if (t.getTitle() != null && t.getTitle().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (t.getNotes() != null && t.getNotes().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (t.getTags() != null) {
            for (String tag : t.getTags()) {
                if (tag != null && tag.toLowerCase(Locale.ROOT).contains(q)) return true;
            }
        }
        return false;
    }

    private List<Task> queryTasks(String sql, String[] args, String normalizedSearch, boolean withSubtasks) {
        List<Task> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                Task t = parseTask(c);
                if (!matchesSearch(t, normalizedSearch)) continue;
                if (withSubtasks) t.setSubtasks(getSubtasksForTaskInternal(db, t.getId()));
                list.add(t);
            }
        }
        return list;
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery,
                               Priority priorityFilter, boolean hideCompleted, SortOrder sortOrder) {
        StringBuilder sql = new StringBuilder("SELECT * FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0");
        List<String> args = new ArrayList<>();
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            sql.append(" AND " + COL_TASK_DATE + " = ?");
            args.add(dateFilter.trim());
        }
        if (categoryFilter != null) {
            sql.append(" AND " + COL_TASK_CATEGORY + " = ?");
            args.add(categoryFilter.name());
        }
        if (priorityFilter != null) {
            sql.append(" AND " + COL_TASK_PRIORITY + " = ?");
            args.add(String.valueOf(priorityFilter.getLevel()));
        }
        if (hideCompleted) sql.append(" AND " + COL_TASK_COMPLETED + " = 0");

        SortOrder sort = sortOrder != null ? sortOrder : SortOrder.PRIORITY;
        if (sort == SortOrder.TIME) {
            sql.append(" ORDER BY " + COL_TASK_COMPLETED + " ASC, CASE WHEN " + COL_TASK_START_HOUR
                    + " >= 0 THEN 0 ELSE 1 END ASC, " + COL_TASK_START_HOUR + " ASC, "
                    + COL_TASK_PRIORITY + " DESC, " + COL_TASK_ID + " ASC");
        } else if (sort == SortOrder.TITLE) {
            sql.append(" ORDER BY " + COL_TASK_COMPLETED + " ASC, LOWER(" + COL_TASK_TITLE + ") ASC, " + COL_TASK_ID + " ASC");
        } else {
            sql.append(" ORDER BY " + COL_TASK_COMPLETED + " ASC, " + COL_TASK_PRIORITY + " DESC, " + COL_TASK_ID + " ASC");
        }
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizeSearch(searchQuery), true);
    }

    public List<Task> getOverdueTasks(String todayDate, Category categoryFilter,
                                      String searchQuery, Priority priorityFilter) {
        if (todayDate == null || todayDate.trim().isEmpty()) return new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_COMPLETED + " = 0 AND " + COL_TASK_DATE
                + " IS NOT NULL AND " + COL_TASK_DATE + " != '' AND " + COL_TASK_DATE + " < ?");
        List<String> args = new ArrayList<>();
        args.add(todayDate.trim());
        if (categoryFilter != null) {
            sql.append(" AND " + COL_TASK_CATEGORY + " = ?");
            args.add(categoryFilter.name());
        }
        if (priorityFilter != null) {
            sql.append(" AND " + COL_TASK_PRIORITY + " = ?");
            args.add(String.valueOf(priorityFilter.getLevel()));
        }
        sql.append(" ORDER BY " + COL_TASK_DATE + " ASC, " + COL_TASK_PRIORITY + " DESC, " + COL_TASK_ID + " ASC");
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizeSearch(searchQuery), true);
    }

    public int[] getDailyProgress(String date) {
        if (date == null || date.trim().isEmpty()) return new int[]{0, 0};
        String sql = "SELECT COUNT(*), COALESCE(SUM(CASE WHEN " + COL_TASK_COMPLETED + " = 1 THEN 1 ELSE 0 END), 0)"
                + " FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE + " = ?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{date.trim()})) {
            if (c.moveToFirst()) return new int[]{c.getInt(1), c.getInt(0)};
        }
        return new int[]{0, 0};
    }

    public List<Task> getScheduledTasksForDate(String date) {
        if (date == null || date.trim().isEmpty()) return new ArrayList<>();
        return queryTasks("SELECT * FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE
                + " = ? AND " + COL_TASK_START_HOUR + " >= 0 ORDER BY " + COL_TASK_START_HOUR + " ASC",
                new String[]{date.trim()}, null, false);
    }

    public List<Task> getUnfinishedScheduledTasks(String fromDate) {
        StringBuilder sql = new StringBuilder("SELECT * FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_COMPLETED
                + " = 0 AND " + COL_TASK_START_HOUR + " >= 0 AND " + COL_TASK_DATE + " IS NOT NULL");
        List<String> args = new ArrayList<>();
        if (fromDate != null && !fromDate.trim().isEmpty()) {
            sql.append(" AND " + COL_TASK_DATE + " >= ?");
            args.add(fromDate.trim());
        }
        sql.append(" ORDER BY " + COL_TASK_DATE + " ASC, " + COL_TASK_START_HOUR + " ASC");
        return queryTasks(sql.toString(), args.toArray(new String[0]), null, false);
    }

    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               boolean unscheduledOnly, String searchQuery) {
        String normalizedSearch = normalizeSearch(searchQuery);
        StringBuilder sql = new StringBuilder("SELECT * FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0");
        List<String> args = new ArrayList<>();

        if (normalizedSearch == null) {
            boolean hasMin = todayDate != null && !todayDate.trim().isEmpty();
            boolean hasMax = maxDateOrNull != null && !maxDateOrNull.trim().isEmpty();
            if (hasMin || hasMax) {
                sql.append(" AND " + COL_TASK_DATE + " IS NOT NULL AND " + COL_TASK_DATE + " != ''");
            }
            if (hasMin) {
                sql.append(" AND " + COL_TASK_DATE + " >= ?");
                args.add(todayDate.trim());
            }
            if (hasMax) {
                sql.append(" AND " + COL_TASK_DATE + " <= ?");
                args.add(maxDateOrNull.trim());
            }
        }
        if (unscheduledOnly) {
            sql.append(" AND " + COL_TASK_START_HOUR + " < 0");
        }
        sql.append(" ORDER BY " + COL_TASK_COMPLETED + " ASC, " + COL_TASK_DATE + " ASC, CASE WHEN "
                + COL_TASK_START_HOUR + " >= 0 THEN 0 ELSE 1 END ASC, " + COL_TASK_START_HOUR + " ASC, "
                + COL_TASK_PRIORITY + " DESC, " + COL_TASK_ID + " DESC");
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizedSearch, true);
    }

    public static class StatsSummary {
        public final int total;
        public final int completed;
        public final int pending;
        public final int overdue;
        public final int[] categoryTotal;
        public final int[] categoryDone;
        public final String[] dayLabels;
        public final int[] dayTotal;
        public final int[] dayDone;

        public StatsSummary(int total, int completed, int pending, int overdue,
                            int[] categoryTotal, int[] categoryDone,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
            this.total = total;
            this.completed = completed;
            this.pending = pending;
            this.overdue = overdue;
            this.categoryTotal = categoryTotal;
            this.categoryDone = categoryDone;
            this.dayLabels = dayLabels;
            this.dayTotal = dayTotal;
            this.dayDone = dayDone;
        }
    }

    public StatsSummary getStatsSummary(String todayDate) {
        int catCount = Category.values().length;
        int[] categoryTotal = new int[catCount];
        int[] categoryDone = new int[catCount];
        String[] dayLabels = new String[7];
        int[] dayTotal = new int[7];
        int[] dayDone = new int[7];

        Date anchor = DateUtils.parseDbDate(todayDate);
        if (anchor == null) anchor = new Date();
        String normalizedToday = DateUtils.formatDbDate(anchor);

        Calendar cal = Calendar.getInstance();
        cal.setTime(anchor);
        cal.add(Calendar.DAY_OF_MONTH, -6);
        Map<String, Integer> dayIndexMap = new HashMap<>();
        for (int i = 0; i < 7; i++) {
            Date d = cal.getTime();
            dayIndexMap.put(DateUtils.formatDbDate(d), i);
            dayLabels[i] = DateUtils.formatDayName(d);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }

        int total = 0;
        int completed = 0;
        int overdue = 0;

        String sql = "SELECT " + COL_TASK_CATEGORY + ", " + COL_TASK_DATE + ", " + COL_TASK_COMPLETED
                + " FROM " + TABLE_TASKS + " WHERE " + COL_TASK_ARCHIVED + " = 0";
        try (Cursor c = getReadableDatabase().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String catStr = c.getString(0);
                String dateStr = c.getString(1);
                boolean isDone = c.getInt(2) == 1;

                total++;
                if (isDone) {
                    completed++;
                } else if (dateStr != null && !dateStr.isEmpty() && dateStr.compareTo(normalizedToday) < 0) {
                    overdue++;
                }

                Category cat = Category.fromString(catStr);
                int idx = cat.ordinal();
                categoryTotal[idx]++;
                if (isDone) categoryDone[idx]++;

                if (dateStr != null) {
                    Integer dayIdx = dayIndexMap.get(dateStr);
                    if (dayIdx != null) {
                        dayTotal[dayIdx]++;
                        if (isDone) dayDone[dayIdx]++;
                    }
                }
            }
        }
        int pending = total - completed;
        return new StatsSummary(total, completed, pending, overdue,
                categoryTotal, categoryDone, dayLabels, dayTotal, dayDone);
    }

    public List<Task> getAllTasks() {
        return queryTasks("SELECT * FROM " + TABLE_TASKS + " ORDER BY " + COL_TASK_DATE + " ASC, " + COL_TASK_ID + " ASC",
                null, null, true);
    }

    public int importTasks(List<Task> tasks, boolean replaceExisting) {
        if (tasks == null) return 0;
        return inTx(db -> {
            if (replaceExisting) {
                db.delete(TABLE_SUBTASKS, null, null);
                db.delete(TABLE_TASKS, null, null);
            }
            int imported = 0;
            for (Task t : tasks) {
                if (t == null || t.getTitle() == null || t.getTitle().trim().isEmpty()) continue;
                Task copy = new Task(-1, t.getTitle().trim(), t.getCategory(), t.getDate(),
                        t.getStartHour(), t.getDurationHours(), t.isCompleted());
                copy.setPriority(t.getPriority());
                copy.setNotes(t.getNotes());
                copy.setRepeatRule(t.getRepeatRule());
                copy.setTags(t.getTags());
                copy.setArchived(t.isArchived());
                List<Subtask> subs = new ArrayList<>();
                if (t.getSubtasks() != null) {
                    for (Subtask s : t.getSubtasks()) {
                        if (s != null && s.getTitle() != null && !s.getTitle().trim().isEmpty()) {
                            subs.add(new Subtask(-1, -1, s.getTitle().trim(), s.isCompleted()));
                        }
                    }
                }
                copy.setSubtasks(subs);
                if (!replaceExisting && taskExists(db, copy)) continue;
                if (insertTaskInternal(db, copy) > 0) imported++;
            }
            return imported;
        });
    }

    private static boolean taskExists(SQLiteDatabase db, Task t) {
        String date = t.getDate();
        String sql = "SELECT 1 FROM " + TABLE_TASKS + " WHERE " + COL_TASK_TITLE + " = ? AND "
                + (date == null ? COL_TASK_DATE + " IS NULL" : COL_TASK_DATE + " = ?")
                + " AND " + COL_TASK_START_HOUR + " = ? AND " + COL_TASK_CATEGORY + " = ? LIMIT 1";
        List<String> args = new ArrayList<>();
        args.add(t.getTitle());
        if (date != null) args.add(date);
        args.add(String.valueOf(t.getStartHour()));
        args.add(t.getCategory().name());
        try (Cursor c = db.rawQuery(sql, args.toArray(new String[0]))) {
            return c.moveToFirst();
        }
    }

    public Map<Category, Integer> getCategoryCounts(String date) {
        Map<Category, Integer> counts = new HashMap<>();
        for (Category c : Category.values()) counts.put(c, 0);
        if (date == null || date.trim().isEmpty()) return counts;
        String sql = "SELECT " + COL_TASK_CATEGORY + ", COUNT(*) FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE + " = ? GROUP BY " + COL_TASK_CATEGORY;
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{date.trim()})) {
            while (c.moveToNext()) counts.put(Category.fromString(c.getString(0)), c.getInt(1));
        }
        return counts;
    }

    private Task parseTask(Cursor c) {
        Task task = new Task(
                c.getLong(c.getColumnIndexOrThrow(COL_TASK_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_TASK_TITLE)),
                Category.fromString(c.getString(c.getColumnIndexOrThrow(COL_TASK_CATEGORY))),
                c.getString(c.getColumnIndexOrThrow(COL_TASK_DATE)),
                c.getInt(c.getColumnIndexOrThrow(COL_TASK_START_HOUR)),
                c.getInt(c.getColumnIndexOrThrow(COL_TASK_DURATION)),
                c.getInt(c.getColumnIndexOrThrow(COL_TASK_COMPLETED)) == 1
        );
        int priIdx = c.getColumnIndex(COL_TASK_PRIORITY);
        if (priIdx != -1) task.setPriority(Priority.fromLevel(c.getInt(priIdx)));
        int notesIdx = c.getColumnIndex(COL_TASK_NOTES);
        if (notesIdx != -1) task.setNotes(c.getString(notesIdx));
        int repIdx = c.getColumnIndex(COL_TASK_REPEAT_RULE);
        if (repIdx != -1) task.setRepeatRule(RepeatRule.fromString(c.getString(repIdx)));
        int tagsIdx = c.getColumnIndex(COL_TASK_TAGS);
        if (tagsIdx != -1) task.setTags(parseTags(c.getString(tagsIdx)));
        int archIdx = c.getColumnIndex(COL_TASK_ARCHIVED);
        if (archIdx != -1) task.setArchived(c.getInt(archIdx) == 1);
        return task;
    }

    public Task createNextOccurrenceIfRecurring(Task completedTask) {
        if (completedTask == null || completedTask.getRepeatRule() == RepeatRule.NONE) return null;
        String nextDate = DateUtils.getNextRepeatDate(completedTask.getDate(), completedTask.getRepeatRule());
        return inTx(db -> {
            long srcId = completedTask.getId();
            if (srcId > 0) {
                try (Cursor c = db.query(TABLE_TASKS, new String[]{COL_TASK_NEXT_OCCURRENCE_ID},
                        COL_TASK_ID + " = ?", new String[]{String.valueOf(srcId)}, null, null, null)) {
                    if (c.moveToFirst() && c.getLong(0) > 0) return null;
                }
            }
            try (Cursor c = db.query(TABLE_TASKS, new String[]{COL_TASK_ID},
                    COL_TASK_DATE + " = ? AND " + COL_TASK_TITLE + " = ? AND "
                            + COL_TASK_CATEGORY + " = ? AND " + COL_TASK_START_HOUR + " = ? AND "
                            + COL_TASK_REPEAT_RULE + " = ?",
                    new String[]{nextDate, completedTask.getTitle(), completedTask.getCategory().name(),
                            String.valueOf(completedTask.getStartHour()), completedTask.getRepeatRule().name()},
                    null, null, null, "1")) {
                if (c.moveToFirst()) {
                    linkNextOccurrence(db, srcId, c.getLong(0));
                    return null;
                }
            }
            Task next = new Task(-1, completedTask.getTitle(), completedTask.getCategory(), nextDate,
                    completedTask.getStartHour(), completedTask.getDurationHours(), false);
            next.setPriority(completedTask.getPriority());
            next.setNotes(completedTask.getNotes());
            next.setRepeatRule(completedTask.getRepeatRule());
            next.setTags(completedTask.getTags());

            List<Subtask> srcSubs = completedTask.getSubtasks();
            if ((srcSubs == null || srcSubs.isEmpty()) && srcId > 0) {
                srcSubs = getSubtasksForTaskInternal(db, srcId);
            }
            List<Subtask> copiedSubs = new ArrayList<>();
            if (srcSubs != null) {
                for (Subtask s : srcSubs) copiedSubs.add(new Subtask(-1, -1, s.getTitle(), false));
            }
            next.setSubtasks(copiedSubs);
            long newId = insertTaskInternal(db, next);
            if (newId > 0) linkNextOccurrence(db, srcId, newId);
            return next;
        });
    }

    private void linkNextOccurrence(SQLiteDatabase db, long srcId, long nextId) {
        if (srcId <= 0) return;
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_NEXT_OCCURRENCE_ID, nextId);
        db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(srcId)});
    }

    public long insertSubtask(Subtask subtask) {
        long id = getWritableDatabase().insert(TABLE_SUBTASKS, null, subtaskCv(subtask));
        subtask.setId(id);
        return id;
    }

    public void updateSubtaskCompleted(long subtaskId, boolean isCompleted) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SUBTASK_COMPLETED, isCompleted ? 1 : 0);
        getWritableDatabase().update(TABLE_SUBTASKS, cv, COL_SUBTASK_ID + " = ?", new String[]{String.valueOf(subtaskId)});
    }

    public List<Subtask> getSubtasksForTask(long taskId) {
        return getSubtasksForTaskInternal(getReadableDatabase(), taskId);
    }

    private List<Subtask> getSubtasksForTaskInternal(SQLiteDatabase db, long taskId) {
        List<Subtask> list = new ArrayList<>();
        try (Cursor c = db.query(TABLE_SUBTASKS, null, COL_SUBTASK_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)}, null, null, COL_SUBTASK_ID + " ASC")) {
            while (c.moveToNext()) {
                list.add(new Subtask(
                        c.getLong(c.getColumnIndexOrThrow(COL_SUBTASK_ID)),
                        taskId,
                        c.getString(c.getColumnIndexOrThrow(COL_SUBTASK_TITLE)),
                        c.getInt(c.getColumnIndexOrThrow(COL_SUBTASK_COMPLETED)) == 1
                ));
            }
        }
        return list;
    }

    private static Task makeSeed(String title, Category category, String date, int startHour, int duration,
                                 boolean completed, Priority priority, RepeatRule repeat, String notes,
                                 List<String> tags, List<Subtask> subtasks) {
        Task t = new Task(-1, title, category, date, startHour, duration, completed);
        t.setPriority(priority);
        t.setRepeatRule(repeat);
        if (notes != null) t.setNotes(notes);
        if (tags != null) t.setTags(tags);
        if (subtasks != null) t.setSubtasks(subtasks);
        return t;
    }

    private static String offsetDbDate(String baseDate, int days) {
        Date parsed = DateUtils.parseDbDate(baseDate);
        Calendar cal = Calendar.getInstance();
        if (parsed != null) cal.setTime(parsed);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return DateUtils.formatDbDate(cal.getTime());
    }

    public void seedSampleDataIfEmpty(String currentDate) {
        if (currentDate == null || currentDate.trim().isEmpty()) return;
        inTx(db -> {
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_TASKS, null)) {
                if (c.moveToFirst() && c.getInt(0) > 0) return null;
            }
            String yesterday = offsetDbDate(currentDate, -1);
            String tomorrow = offsetDbDate(currentDate, 1);
            String plus2 = offsetDbDate(currentDate, 2);
            String plus4 = offsetDbDate(currentDate, 4);

            Task[] seeds = {
                    makeSeed("Chạy bộ buổi sáng 3km", Category.HEALTH, yesterday, 6, 1, true,
                            Priority.LOW, RepeatRule.DAILY, null, Arrays.asList("chạy-bộ", "sức-khỏe"), null),
                    makeSeed("Đọc 20 trang sách", Category.MENTAL_HEALTH, yesterday, 21, 1, true,
                            Priority.NONE, RepeatRule.DAILY, null, Collections.singletonList("đọc-sách"), null),
                    makeSeed("Nộp báo cáo tiến độ tuần", Category.WORK, yesterday, -1, 1, false,
                            Priority.HIGH, RepeatRule.NONE, "Gửi bản PDF qua email trước 17:00",
                            Arrays.asList("báo-cáo", "gấp"), null),

                    makeSeed("Uống đủ 2 lít nước", Category.HEALTH, currentDate, 7, 1, true,
                            Priority.LOW, RepeatRule.DAILY, null, Collections.singletonList("sức-khỏe"), null),
                    makeSeed("Họp nhóm đồ án Android", Category.WORK, currentDate, 9, 2, false,
                            Priority.HIGH, RepeatRule.WEEKLY, "Thống nhất giao diện và kiểm thử",
                            Arrays.asList("đồ-án", "nhóm"),
                            Arrays.asList(new Subtask(-1, -1, "Chuẩn bị slide demo", true),
                                    new Subtask(-1, -1, "Kiểm tra lại chức năng nhắc nhở", false))),
                    makeSeed("Hoàn thiện tính năng Tìm kiếm", Category.WORK, currentDate, 14, 2, false,
                            Priority.MEDIUM, RepeatRule.NONE, null, Arrays.asList("code", "android"), null),
                    makeSeed("Thiền thư giãn 15 phút", Category.MENTAL_HEALTH, currentDate, 19, 1, false,
                            Priority.NONE, RepeatRule.DAILY, null, Collections.singletonList("thư-giãn"), null),
                    makeSeed("Tập giãn cơ cổ vai gáy", Category.HEALTH, currentDate, -1, 1, false,
                            Priority.MEDIUM, RepeatRule.DAILY, null, Collections.singletonList("sức-khỏe"), null),
                    makeSeed("Viết nhật ký cuối ngày", Category.MENTAL_HEALTH, currentDate, -1, 1, false,
                            Priority.NONE, RepeatRule.NONE, null, null,
                            Arrays.asList(new Subtask("Ghi 3 điều tích cực"), new Subtask("Lên kế hoạch ngày mai"))),
                    makeSeed("Dọn dẹp góc học tập", Category.OTHERS, currentDate, -1, 1, true,
                            Priority.LOW, RepeatRule.NONE, null, null, null),
                    makeSeed("Mua đồ dùng cá nhân", Category.OTHERS, currentDate, -1, 1, false,
                            Priority.NONE, RepeatRule.NONE, "Kem đánh răng, sổ tay, bút bi", null, null),
                    makeSeed("Ôn tập kiến thức SQLite", Category.WORK, currentDate, -1, 1, false,
                            Priority.HIGH, RepeatRule.NONE, null, Collections.singletonList("ôn-thi"), null),

                    makeSeed("Khám sức khỏe định kỳ", Category.HEALTH, tomorrow, 8, 2, false,
                            Priority.HIGH, RepeatRule.NONE, "Mang theo thẻ BHYT", Collections.singletonList("sức-khỏe"), null),
                    makeSeed("Thuyết trình bài tập lớn", Category.WORK, plus2, 10, 2, false,
                            Priority.HIGH, RepeatRule.NONE, "Kiểm tra máy chiếu và APK cài sẵn",
                            Arrays.asList("bảo-vệ", "đồ-án"), null),
                    makeSeed("Gặp gỡ bạn bè cuối tuần", Category.MENTAL_HEALTH, plus4, 18, 2, false,
                            Priority.LOW, RepeatRule.NONE, null, Collections.singletonList("cuối-tuần"), null),
                    makeSeed("Thanh toán hóa đơn điện nước", Category.OTHERS, plus4, -1, 1, false,
                            Priority.MEDIUM, RepeatRule.MONTHLY, null, Collections.singletonList("sinh-hoạt"), null)
            };
            for (Task t : seeds) insertTaskInternal(db, t);
            return null;
        });
    }
}
