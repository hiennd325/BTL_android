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

    // Lấy instance singleton của DatabaseHelper
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new DatabaseHelper(context.getApplicationContext());
        return instance;
    }

    // Khởi tạo DatabaseHelper và các DAO
    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.categoryDao = new CategoryDao(this);
        this.tagDao = new TagDao(this);
        this.subtaskDao = new SubtaskDao(this);
        this.taskDao = new TaskDao(this, categoryDao, tagDao, subtaskDao);
        this.statsDao = new StatsDao(this, categoryDao);
    }

    // Tạo các bảng và dữ liệu danh mục mặc định lần đầu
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

    // Tạo bảng categories và tags nếu chưa tồn tại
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

    // Tạo bảng liên kết task_tags nếu chưa tồn tại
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

    // Nâng cấp schema cơ sở dữ liệu khi đổi phiên bản
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        ensureSchema(db);
    }

    // Đảm bảo schema đầy đủ mỗi khi mở kết nối ghi
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) ensureSchema(db);
    }

    // Bật ràng buộc khóa ngoại cho SQLite
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    // Kiểm tra và bổ sung các bảng, cột, dữ liệu mặc định
    private void ensureSchema(SQLiteDatabase db) {
        createRelationalTables(db);
        ensureTaskColumns(db);
        createTaskTagsTable(db);
        categoryDao.seedDefaultCategories(db);
        categoryDao.backfillTaskCategories(db);
        tagDao.backfillTaskTags(db);
    }

    // Thêm các cột còn thiếu vào bảng tasks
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

    // Thực thi tác vụ ghi bên trong một transaction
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

    // Lấy tất cả danh mục
    public List<CategoryItem> getAllCategories() { return categoryDao.getAllCategories(); }
    // Lấy danh mục theo mã code
    public CategoryItem getCategoryByCode(String code) { return categoryDao.getCategoryByCode(code); }
    // Lấy danh mục theo id
    public CategoryItem getCategoryById(long id) { return categoryDao.getCategoryById(id); }
    // Thêm danh mục mới
    public long insertCategory(CategoryItem item) { return categoryDao.insertCategory(item); }
    // Cập nhật danh mục
    public int updateCategory(CategoryItem item) { return categoryDao.updateCategory(item); }
    // Xóa danh mục và chuyển công việc sang danh mục Khác
    public boolean deleteCategory(long categoryId) { return categoryDao.deleteCategory(categoryId, -1L); }
    // Xóa danh mục và chuyển công việc sang danh mục chỉ định
    public boolean deleteCategory(long categoryId, long targetCategoryId) { return categoryDao.deleteCategory(categoryId, targetCategoryId); }
    // Đếm số công việc của danh mục
    public int getTaskCountForCategory(long categoryId) { return categoryDao.getTaskCountForCategory(categoryId); }
    // Đếm số công việc theo từng mã danh mục
    public Map<String, Integer> getCategoryTotalTaskCounts() { return categoryDao.getCategoryTotalTaskCounts(); }

    // ==================== TAG DELEGATES ====================

    // Lấy tất cả thẻ
    public List<TagItem> getAllTags() { return tagDao.getAllTags(); }
    // Thêm hoặc lấy thẻ đã tồn tại
    public long insertOrGetTag(String rawName, String colorHex) { return tagDao.insertOrGetTag(rawName, colorHex); }
    // Đổi tên thẻ
    public boolean renameTag(long tagId, String newRawName) { return tagDao.renameTag(tagId, newRawName); }
    // Xóa thẻ
    public boolean deleteTag(long tagId) { return tagDao.deleteTag(tagId); }
    // Chuyển danh sách thẻ thành chuỗi phân tách dấu phẩy
    public static String serializeTags(List<String> tags) { return TagDao.serializeTags(tags); }
    // Tách chuỗi thẻ thành danh sách
    public static List<String> parseTags(String raw) { return TagDao.parseTags(raw); }

    // ==================== TASK DELEGATES ====================

    // Thêm công việc mới
    public long insertTask(Task task) { return taskDao.insertTask(task); }
    // Cập nhật công việc
    public int updateTask(Task task) { return taskDao.updateTask(task); }
    // Cập nhật trạng thái hoàn thành công việc
    public void updateTaskCompleted(long taskId, boolean isCompleted) { taskDao.updateTaskCompleted(taskId, isCompleted); }
    // Dời một công việc sang ngày mới
    public Task rescheduleTaskToDate(long taskId, String newDate) { return taskDao.rescheduleTaskToDate(taskId, newDate); }
    // Dời nhiều công việc sang cùng một ngày mới
    public List<Task> rescheduleTasksToDate(List<Long> taskIds, String newDate) { return taskDao.rescheduleTasksToDate(taskIds, newDate); }
    // Dời nhiều công việc sang các ngày tương ứng
    public List<Task> rescheduleTasksToDates(Map<Long, String> taskDates) { return taskDao.rescheduleTasksToDates(taskDates); }
    // Đổi trạng thái lưu trữ của công việc
    public void setTaskArchived(long taskId, boolean archived) { taskDao.setTaskArchived(taskId, archived); }
    // Lấy tất cả công việc đã lưu trữ
    public List<Task> getArchivedTasks() { return taskDao.getArchivedTasks(null); }
    // Lấy công việc đã lưu trữ theo từ khóa tìm kiếm
    public List<Task> getArchivedTasks(String searchQuery) { return taskDao.getArchivedTasks(searchQuery); }
    // Xóa công việc theo id
    public int deleteTask(long taskId) { return taskDao.deleteTask(taskId); }
    // Lấy công việc theo id
    public Task getTaskById(long id) { return taskDao.getTaskById(id); }

    // Lấy danh sách công việc theo ngày và danh mục
    public List<Task> getTasks(String dateFilter, Category categoryFilter) {
        return taskDao.getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                null, null, null, false, SortOrder.PRIORITY);
    }

    // Lấy công việc theo ngày, danh mục và từ khóa
    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery) {
        return taskDao.getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, null, null, false, SortOrder.PRIORITY);
    }

    // Lấy công việc kèm lọc ưu tiên, ẩn hoàn thành và sắp xếp
    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery,
                               Priority priorityFilter, boolean hideCompleted, SortOrder sortOrder) {
        return taskDao.getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, priorityFilter, null, hideCompleted, sortOrder);
    }

    // Lấy công việc theo đầy đủ bộ lọc và mã danh mục
    public List<Task> getTasks(String dateFilter, String categoryCodeFilter, String searchQuery,
                               Priority priorityFilter, String tagFilter,
                               boolean hideCompleted, SortOrder sortOrder) {
        return taskDao.getTasks(dateFilter, categoryCodeFilter, searchQuery, priorityFilter, tagFilter, hideCompleted, sortOrder);
    }

    // Lấy công việc quá hạn theo danh mục tích hợp
    public List<Task> getOverdueTasks(String todayDate, Category categoryFilter,
                                      String searchQuery, Priority priorityFilter) {
        return taskDao.getOverdueTasks(todayDate, null, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, priorityFilter, null);
    }

    // Lấy công việc quá hạn theo mã danh mục và thẻ
    public List<Task> getOverdueTasks(String todayDate, String categoryCodeFilter,
                                      String searchQuery, Priority priorityFilter, String tagFilter) {
        return taskDao.getOverdueTasks(todayDate, null, categoryCodeFilter, searchQuery, priorityFilter, tagFilter);
    }

    // Lấy công việc quá hạn trong khoảng từ ngày minDate
    public List<Task> getOverdueTasks(String todayDate, String minDateOrNull, String categoryCodeFilter,
                                      String searchQuery, Priority priorityFilter, String tagFilter) {
        return taskDao.getOverdueTasks(todayDate, minDateOrNull, categoryCodeFilter, searchQuery, priorityFilter, tagFilter);
    }

    // Lấy các công việc đã đặt giờ trong ngày
    public List<Task> getScheduledTasksForDate(String date) { return taskDao.getScheduledTasksForDate(date); }
    // Lấy các công việc chưa xong có giờ từ ngày chỉ định
    public List<Task> getUnfinishedScheduledTasks(String fromDate) { return taskDao.getUnfinishedScheduledTasks(fromDate); }

    // Tìm các công việc bị trùng khung giờ
    public List<Task> findConflictingTasks(String date, int startHour, int startMinute,
                                           int durationMinutes, long excludeTaskId) {
        return taskDao.findConflictingTasks(date, startHour, startMinute, durationMinutes, excludeTaskId);
    }

    // Lấy công việc sắp tới hoặc tìm kiếm cơ bản
    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               boolean unscheduledOnly, String searchQuery) {
        UpcomingMode mode = unscheduledOnly ? UpcomingMode.UNSCHEDULED
                : (maxDateOrNull != null && !maxDateOrNull.trim().isEmpty()) ? UpcomingMode.NEXT_7_DAYS
                : UpcomingMode.ALL;
        return taskDao.getUpcomingOrSearchTasks(todayDate, maxDateOrNull, mode, searchQuery,
                null, null, null, false, false, false, null, SortOrder.TIME);
    }

    // Lấy công việc sắp tới hoặc tìm kiếm theo bộ lọc
    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               UpcomingMode mode, String searchQuery,
                                               String categoryCodeFilter, Priority priorityFilter,
                                               String tagFilter, boolean hideCompleted, SortOrder sortOrder) {
        return taskDao.getUpcomingOrSearchTasks(todayDate, maxDateOrNull, mode, searchQuery,
                categoryCodeFilter, priorityFilter, tagFilter, hideCompleted, false, false, null, sortOrder);
    }

    // Lấy công việc sắp tới hoặc tìm kiếm đầy đủ tùy chọn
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

    // Lấy toàn bộ công việc trong cơ sở dữ liệu
    public List<Task> getAllTasks() { return taskDao.getAllTasks(); }
    // Nhập danh sách công việc từ bản sao lưu
    public int importTasks(List<Task> tasks, boolean replaceExisting) { return taskDao.importBackupData(null, null, tasks, replaceExisting); }

    // Nhập đầy đủ danh mục, thẻ và công việc từ bản sao lưu
    public int importBackupData(List<CategoryItem> categories, List<TagItem> tags,
                                List<Task> tasks, boolean replaceExisting) {
        return taskDao.importBackupData(categories, tags, tasks, replaceExisting);
    }

    // Tạo lần lặp tiếp theo dựa trên ngày hôm nay
    public Task createNextOccurrenceIfRecurring(Task completedTask) {
        return taskDao.createNextOccurrenceIfRecurring(completedTask, DateUtils.formatDbDate(new Date()));
    }

    // Tạo lần lặp tiếp theo tính từ mốc todayDate
    public Task createNextOccurrenceIfRecurring(Task completedTask, String todayDate) {
        return taskDao.createNextOccurrenceIfRecurring(completedTask, todayDate);
    }

    // Xóa lần lặp tiếp theo khi bỏ đánh dấu hoàn thành
    public long revertNextOccurrenceIfUncompleted(long srcTaskId) { return taskDao.revertNextOccurrenceIfUncompleted(srcTaskId); }
    // Tạo dữ liệu mẫu khi bảng tasks đang trống
    public void seedSampleDataIfEmpty(String currentDate) { taskDao.seedSampleDataIfEmpty(currentDate); }

    // ==================== SUBTASK DELEGATES ====================

    // Kiểm tra mọi công việc con đã hoàn thành chưa
    public boolean areAllSubtasksCompleted(long taskId) { return subtaskDao.areAllSubtasksCompleted(taskId); }
    // Thêm công việc con mới
    public long insertSubtask(Subtask subtask) { return subtaskDao.insertSubtask(subtask); }
    // Cập nhật trạng thái hoàn thành công việc con
    public void updateSubtaskCompleted(long subtaskId, boolean isCompleted) { subtaskDao.updateSubtaskCompleted(subtaskId, isCompleted); }
    // Lấy danh sách công việc con của công việc
    public List<Subtask> getSubtasksForTask(long taskId) { return subtaskDao.getSubtasksForTask(taskId); }

    // ==================== STATS DELEGATES ====================

    // Lấy tiến độ hoàn thành trong ngày
    public int[] getDailyProgress(String date) { return statsDao.getDailyProgress(date); }
    // Lấy tổng hợp thống kê cho toàn bộ thời gian
    public StatsSummary getStatsSummary(String todayDate) { return statsDao.getStatsSummary(todayDate, StatsRange.ALL); }
    // Lấy tổng hợp thống kê theo khoảng thời gian
    public StatsSummary getStatsSummary(String todayDate, StatsRange range) { return statsDao.getStatsSummary(todayDate, range); }
    // Đếm công việc theo danh mục tích hợp trong ngày
    public Map<Category, Integer> getCategoryCounts(String date) { return statsDao.getCategoryCounts(date); }
    // Đếm công việc theo mã danh mục trong ngày
    public Map<String, Integer> getCategoryCountsByCode(String date) { return statsDao.getCategoryCountsByCode(date); }

    public static class CategoryStat {
        public final String code;
        public final String name;
        public final String colorHex;
        public final int done;
        public final int total;

        // Khởi tạo thống kê của một danh mục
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

        // Khởi tạo StatsSummary với giá trị chuỗi ngày và phút mặc định
        public StatsSummary(int total, int completed, int pending, int overdue,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
            this(total, completed, pending, overdue, 0, 0,
                    categoryTotal, categoryDone, categoryStats, dayLabels, null, dayTotal, dayDone);
        }

        // Khởi tạo StatsSummary không truyền mảng ngày
        public StatsSummary(int total, int completed, int pending, int overdue,
                            int currentStreak, int scheduledMinutes,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
            this(total, completed, pending, overdue, currentStreak, scheduledMinutes,
                    categoryTotal, categoryDone, categoryStats, dayLabels, null, dayTotal, dayDone);
        }

        // Khởi tạo StatsSummary đầy đủ thông tin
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
