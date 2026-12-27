package com.hiennd325.btl_android.database;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.DateUtils;

import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    public enum SortOrder { PRIORITY, TIME, TITLE }
    public enum UpcomingMode { ALL, NEXT_7_DAYS, NO_DATE, UNSCHEDULED }
    public enum StatsRange { ALL, WEEK, MONTH }

    private static final String DATABASE_NAME = "todo_app.db";
    private static final int DATABASE_VERSION = 5;

    public static final String TABLE_CATEGORIES = "categories";
    public static final String TABLE_TAGS = "tags";
    public static final String TABLE_TASK_TAGS = "task_tags";
    public static final String TABLE_TASKS = "tasks";
    public static final String TABLE_SUBTASKS = "subtasks";

    public static final String COL_CAT_ID = "id";
    public static final String COL_CAT_CODE = "code";
    public static final String COL_CAT_NAME = "name";
    public static final String COL_CAT_COLOR_HEX = "color_hex";
    public static final String COL_CAT_ICON_KEY = "icon_key";
    public static final String COL_CAT_IS_DEFAULT = "is_default";
    public static final String COL_CAT_SORT_ORDER = "sort_order";

    public static final String COL_TAG_ID = "id";
    public static final String COL_TAG_NAME = "name";
    public static final String COL_TAG_COLOR_HEX = "color_hex";

    public static final String COL_TT_TASK_ID = "task_id";
    public static final String COL_TT_TAG_ID = "tag_id";

    public static final String COL_TASK_ID = "id";
    public static final String COL_TASK_TITLE = "title";
    public static final String COL_TASK_CATEGORY = "category";
    public static final String COL_TASK_CATEGORY_ID = "category_id";
    public static final String COL_TASK_DATE = "date";
    public static final String COL_TASK_START_HOUR = "start_hour";
    public static final String COL_TASK_START_MINUTE = "start_minute";
    public static final String COL_TASK_DURATION = "duration_hours";
    public static final String COL_TASK_DURATION_MINUTES = "duration_minutes";
    public static final String COL_TASK_REMINDER_LEAD_MINUTES = "reminder_lead_minutes";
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
            {COL_TASK_ARCHIVED, "INTEGER DEFAULT 0"},
            {COL_TASK_CATEGORY_ID, "INTEGER DEFAULT NULL REFERENCES " + TABLE_CATEGORIES + "(" + COL_CAT_ID + ") ON DELETE SET NULL"},
            {COL_TASK_START_MINUTE, "INTEGER DEFAULT 0"},
            {COL_TASK_DURATION_MINUTES, "INTEGER DEFAULT 60"},
            {COL_TASK_REMINDER_LEAD_MINUTES, "INTEGER DEFAULT -1"}
    };

    private static DatabaseHelper instance;

    private final CategoryDao categoryDao;
    private final TagDao tagDao;
    private final SubtaskDao subtaskDao;
    private final TaskDao taskDao;
    private final StatsDao statsDao;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new DatabaseHelper(context.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.categoryDao = new CategoryDao(this);
        this.tagDao = new TagDao(this);
        this.subtaskDao = new SubtaskDao(this);
        this.taskDao = new TaskDao(this, categoryDao, tagDao, subtaskDao);
        this.statsDao = new StatsDao(this, categoryDao);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createRelationalTables(db);
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TASKS + " ("
                + COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TASK_TITLE + " TEXT NOT NULL, "
                + COL_TASK_CATEGORY + " TEXT, "
                + COL_TASK_CATEGORY_ID + " INTEGER DEFAULT NULL, "
                + COL_TASK_DATE + " TEXT, "
                + COL_TASK_START_HOUR + " INTEGER DEFAULT -1, "
                + COL_TASK_START_MINUTE + " INTEGER DEFAULT 0, "
                + COL_TASK_DURATION + " INTEGER DEFAULT 1, "
                + COL_TASK_DURATION_MINUTES + " INTEGER DEFAULT 60, "
                + COL_TASK_REMINDER_LEAD_MINUTES + " INTEGER DEFAULT -1, "
                + COL_TASK_COMPLETED + " INTEGER DEFAULT 0, "
                + COL_TASK_PRIORITY + " INTEGER DEFAULT 0, "
                + COL_TASK_NOTES + " TEXT DEFAULT '', "
                + COL_TASK_REPEAT_RULE + " TEXT DEFAULT 'NONE', "
                + COL_TASK_NEXT_OCCURRENCE_ID + " INTEGER DEFAULT 0, "
                + COL_TASK_TAGS + " TEXT DEFAULT '', "
                + COL_TASK_ARCHIVED + " INTEGER DEFAULT 0, "
                + "FOREIGN KEY(" + COL_TASK_CATEGORY_ID + ") REFERENCES "
                + TABLE_CATEGORIES + "(" + COL_CAT_ID + ") ON DELETE SET NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_SUBTASKS + " ("
                + COL_SUBTASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_SUBTASK_TASK_ID + " INTEGER, "
                + COL_SUBTASK_TITLE + " TEXT NOT NULL, "
                + COL_SUBTASK_COMPLETED + " INTEGER DEFAULT 0, "
                + "FOREIGN KEY(" + COL_SUBTASK_TASK_ID + ") REFERENCES "
                + TABLE_TASKS + "(" + COL_TASK_ID + ") ON DELETE CASCADE)");
        createTaskTagsTable(db);
        categoryDao.seedDefaultCategories(db);
    }

    private void createRelationalTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CATEGORIES + " ("
                + COL_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CAT_CODE + " TEXT UNIQUE NOT NULL, "
                + COL_CAT_NAME + " TEXT NOT NULL, "
                + COL_CAT_COLOR_HEX + " TEXT NOT NULL, "
                + COL_CAT_ICON_KEY + " TEXT NOT NULL DEFAULT 'folder', "
                + COL_CAT_IS_DEFAULT + " INTEGER DEFAULT 0, "
                + COL_CAT_SORT_ORDER + " INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TAGS + " ("
                + COL_TAG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TAG_NAME + " TEXT UNIQUE NOT NULL COLLATE NOCASE, "
                + COL_TAG_COLOR_HEX + " TEXT NOT NULL DEFAULT '" + TagItem.DEFAULT_COLOR_HEX + "')");
    }

    private void createTaskTagsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TASK_TAGS + " ("
                + COL_TT_TASK_ID + " INTEGER NOT NULL, "
                + COL_TT_TAG_ID + " INTEGER NOT NULL, "
                + "PRIMARY KEY(" + COL_TT_TASK_ID + ", " + COL_TT_TAG_ID + "), "
                + "FOREIGN KEY(" + COL_TT_TASK_ID + ") REFERENCES "
                + TABLE_TASKS + "(" + COL_TASK_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY(" + COL_TT_TAG_ID + ") REFERENCES "
                + TABLE_TAGS + "(" + COL_TAG_ID + ") ON DELETE CASCADE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        ensureSchema(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) ensureSchema(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    private void ensureSchema(SQLiteDatabase db) {
        createRelationalTables(db);
        ensureTaskColumns(db);
        createTaskTagsTable(db);
        categoryDao.seedDefaultCategories(db);
        categoryDao.backfillTaskCategories(db);
        tagDao.backfillTaskTags(db);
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
                if (COL_TASK_DURATION_MINUTES.equals(col[0])) {
                    db.execSQL("UPDATE " + TABLE_TASKS + " SET " + COL_TASK_DURATION_MINUTES
                            + " = CASE WHEN " + COL_TASK_DURATION + " > 0 THEN " + COL_TASK_DURATION + " * 60 ELSE 60 END");
                }
            }
        }
    }

    interface TxWork<T> { T run(SQLiteDatabase db); }

    <T> T inTx(TxWork<T> work) {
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

    // ==================== CATEGORY DELEGATES ====================

    public List<CategoryItem> getAllCategories() { return categoryDao.getAllCategories(); }
    public CategoryItem getCategoryByCode(String code) { return categoryDao.getCategoryByCode(code); }
    public CategoryItem getCategoryById(long id) { return categoryDao.getCategoryById(id); }
    public long insertCategory(CategoryItem item) { return categoryDao.insertCategory(item); }
    public int updateCategory(CategoryItem item) { return categoryDao.updateCategory(item); }
    public boolean deleteCategory(long categoryId) { return categoryDao.deleteCategory(categoryId, -1L); }
    public boolean deleteCategory(long categoryId, long targetCategoryId) { return categoryDao.deleteCategory(categoryId, targetCategoryId); }
    public int getTaskCountForCategory(long categoryId) { return categoryDao.getTaskCountForCategory(categoryId); }
    public Map<String, Integer> getCategoryTotalTaskCounts() { return categoryDao.getCategoryTotalTaskCounts(); }

    // ==================== TAG DELEGATES ====================

    public List<TagItem> getAllTags() { return tagDao.getAllTags(); }
    public long insertOrGetTag(String rawName, String colorHex) { return tagDao.insertOrGetTag(rawName, colorHex); }
    public boolean renameTag(long tagId, String newRawName) { return tagDao.renameTag(tagId, newRawName); }
    public boolean deleteTag(long tagId) { return tagDao.deleteTag(tagId); }
    public static String serializeTags(List<String> tags) { return TagDao.serializeTags(tags); }
    public static List<String> parseTags(String raw) { return TagDao.parseTags(raw); }

    // ==================== TASK DELEGATES ====================

    public long insertTask(Task task) { return taskDao.insertTask(task); }
    public int updateTask(Task task) { return taskDao.updateTask(task); }
    public void updateTaskCompleted(long taskId, boolean isCompleted) { taskDao.updateTaskCompleted(taskId, isCompleted); }
    public Task rescheduleTaskToDate(long taskId, String newDate) { return taskDao.rescheduleTaskToDate(taskId, newDate); }
    public List<Task> rescheduleTasksToDate(List<Long> taskIds, String newDate) { return taskDao.rescheduleTasksToDate(taskIds, newDate); }
    public List<Task> rescheduleTasksToDates(Map<Long, String> taskDates) { return taskDao.rescheduleTasksToDates(taskDates); }
    public void setTaskArchived(long taskId, boolean archived) { taskDao.setTaskArchived(taskId, archived); }
    public List<Task> getArchivedTasks() { return taskDao.getArchivedTasks(null); }
    public List<Task> getArchivedTasks(String searchQuery) { return taskDao.getArchivedTasks(searchQuery); }
    public int deleteTask(long taskId) { return taskDao.deleteTask(taskId); }
    public Task getTaskById(long id) { return taskDao.getTaskById(id); }

    public List<Task> getTasks(String dateFilter, Category categoryFilter) {
        return taskDao.getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                null, null, null, false, SortOrder.PRIORITY);
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery) {
        return taskDao.getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, null, null, false, SortOrder.PRIORITY);
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery,
                               Priority priorityFilter, boolean hideCompleted, SortOrder sortOrder) {
        return taskDao.getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, priorityFilter, null, hideCompleted, sortOrder);
    }

    public List<Task> getTasks(String dateFilter, String categoryCodeFilter, String searchQuery,
                               Priority priorityFilter, String tagFilter,
                               boolean hideCompleted, SortOrder sortOrder) {
        return taskDao.getTasks(dateFilter, categoryCodeFilter, searchQuery, priorityFilter, tagFilter, hideCompleted, sortOrder);
    }

    public List<Task> getOverdueTasks(String todayDate, Category categoryFilter,
                                      String searchQuery, Priority priorityFilter) {
        return taskDao.getOverdueTasks(todayDate, null, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, priorityFilter, null);
    }

    public List<Task> getOverdueTasks(String todayDate, String categoryCodeFilter,
                                      String searchQuery, Priority priorityFilter, String tagFilter) {
        return taskDao.getOverdueTasks(todayDate, null, categoryCodeFilter, searchQuery, priorityFilter, tagFilter);
    }

    public List<Task> getOverdueTasks(String todayDate, String minDateOrNull, String categoryCodeFilter,
                                      String searchQuery, Priority priorityFilter, String tagFilter) {
        return taskDao.getOverdueTasks(todayDate, minDateOrNull, categoryCodeFilter, searchQuery, priorityFilter, tagFilter);
    }

    public List<Task> getScheduledTasksForDate(String date) { return taskDao.getScheduledTasksForDate(date); }
    public List<Task> getUnfinishedScheduledTasks(String fromDate) { return taskDao.getUnfinishedScheduledTasks(fromDate); }

    public List<Task> findConflictingTasks(String date, int startHour, int startMinute,
                                           int durationMinutes, long excludeTaskId) {
        return taskDao.findConflictingTasks(date, startHour, startMinute, durationMinutes, excludeTaskId);
    }

    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               boolean unscheduledOnly, String searchQuery) {
        UpcomingMode mode = unscheduledOnly ? UpcomingMode.UNSCHEDULED
                : (maxDateOrNull != null && !maxDateOrNull.trim().isEmpty()) ? UpcomingMode.NEXT_7_DAYS
                : UpcomingMode.ALL;
        return taskDao.getUpcomingOrSearchTasks(todayDate, maxDateOrNull, mode, searchQuery,
                null, null, null, false, false, false, null, SortOrder.TIME);
    }

    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               UpcomingMode mode, String searchQuery,
                                               String categoryCodeFilter, Priority priorityFilter,
                                               String tagFilter, boolean hideCompleted, SortOrder sortOrder) {
        return taskDao.getUpcomingOrSearchTasks(todayDate, maxDateOrNull, mode, searchQuery,
                categoryCodeFilter, priorityFilter, tagFilter, hideCompleted, false, false, null, sortOrder);
    }

    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               UpcomingMode mode, String searchQuery,
                                               String categoryCodeFilter, Priority priorityFilter,
                                               String tagFilter, boolean hideCompleted,
                                               boolean completedOnly, boolean includePast,
                                               String minDateOrNull, SortOrder sortOrder) {
        return taskDao.getUpcomingOrSearchTasks(todayDate, maxDateOrNull, mode, searchQuery,
                categoryCodeFilter, priorityFilter, tagFilter, hideCompleted,
                completedOnly, includePast, minDateOrNull, sortOrder);
    }

    public List<Task> getAllTasks() { return taskDao.getAllTasks(); }
    public int importTasks(List<Task> tasks, boolean replaceExisting) { return taskDao.importBackupData(null, null, tasks, replaceExisting); }

    public int importBackupData(List<CategoryItem> categories, List<TagItem> tags,
                                List<Task> tasks, boolean replaceExisting) {
        return taskDao.importBackupData(categories, tags, tasks, replaceExisting);
    }

    public Task createNextOccurrenceIfRecurring(Task completedTask) {
        return taskDao.createNextOccurrenceIfRecurring(completedTask, DateUtils.formatDbDate(new Date()));
    }

    public Task createNextOccurrenceIfRecurring(Task completedTask, String todayDate) {
        return taskDao.createNextOccurrenceIfRecurring(completedTask, todayDate);
    }

    public long revertNextOccurrenceIfUncompleted(long srcTaskId) { return taskDao.revertNextOccurrenceIfUncompleted(srcTaskId); }
    public void seedSampleDataIfEmpty(String currentDate) { taskDao.seedSampleDataIfEmpty(currentDate); }

    // ==================== SUBTASK DELEGATES ====================

    public boolean areAllSubtasksCompleted(long taskId) { return subtaskDao.areAllSubtasksCompleted(taskId); }
    public long insertSubtask(Subtask subtask) { return subtaskDao.insertSubtask(subtask); }
    public void updateSubtaskCompleted(long subtaskId, boolean isCompleted) { subtaskDao.updateSubtaskCompleted(subtaskId, isCompleted); }
    public List<Subtask> getSubtasksForTask(long taskId) { return subtaskDao.getSubtasksForTask(taskId); }

    // ==================== STATS DELEGATES ====================

    public int[] getDailyProgress(String date) { return statsDao.getDailyProgress(date); }
    public StatsSummary getStatsSummary(String todayDate) { return statsDao.getStatsSummary(todayDate, StatsRange.ALL); }
    public StatsSummary getStatsSummary(String todayDate, StatsRange range) { return statsDao.getStatsSummary(todayDate, range); }
    public Map<Category, Integer> getCategoryCounts(String date) { return statsDao.getCategoryCounts(date); }
    public Map<String, Integer> getCategoryCountsByCode(String date) { return statsDao.getCategoryCountsByCode(date); }

    public static class CategoryStat {
        public final String code;
        public final String name;
        public final String colorHex;
        public final int done;
        public final int total;

        public CategoryStat(String code, String name, String colorHex, int done, int total) {
            this.code = code;
            this.name = name;
            this.colorHex = colorHex;
            this.done = done;
            this.total = total;
        }
    }

    public static class StatsSummary {
        public final int total;
        public final int completed;
        public final int pending;
        public final int overdue;
        public final int currentStreak;
        public final int scheduledMinutes;
        public final int[] categoryTotal;
        public final int[] categoryDone;
        public final List<CategoryStat> categoryStats;
        public final String[] dayLabels;
        public final String[] dayDates;
        public final int[] dayTotal;
        public final int[] dayDone;

        public StatsSummary(int total, int completed, int pending, int overdue,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
            this(total, completed, pending, overdue, 0, 0,
                    categoryTotal, categoryDone, categoryStats, dayLabels, null, dayTotal, dayDone);
        }

        public StatsSummary(int total, int completed, int pending, int overdue,
                            int currentStreak, int scheduledMinutes,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
            this(total, completed, pending, overdue, currentStreak, scheduledMinutes,
                    categoryTotal, categoryDone, categoryStats, dayLabels, null, dayTotal, dayDone);
        }

        public StatsSummary(int total, int completed, int pending, int overdue,
                            int currentStreak, int scheduledMinutes,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, String[] dayDates, int[] dayTotal, int[] dayDone) {
            this.total = total;
            this.completed = completed;
            this.pending = pending;
            this.overdue = overdue;
            this.currentStreak = currentStreak;
            this.scheduledMinutes = scheduledMinutes;
            this.categoryTotal = categoryTotal;
            this.categoryDone = categoryDone;
            this.categoryStats = categoryStats != null ? categoryStats : Collections.emptyList();
            this.dayLabels = dayLabels;
            this.dayDates = dayDates != null ? dayDates : new String[0];
            this.dayTotal = dayTotal;
            this.dayDone = dayDone;
        }
    }
}
