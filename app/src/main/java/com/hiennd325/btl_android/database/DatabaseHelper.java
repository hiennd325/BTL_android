package com.hiennd325.btl_android.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.DateUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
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

    private static final String SELECT_TASK_WITH_CAT =
            "SELECT t.*, c." + COL_CAT_NAME + " AS joined_cat_name, "
                    + "c." + COL_CAT_COLOR_HEX + " AS joined_cat_color, "
                    + "c." + COL_CAT_CODE + " AS joined_cat_code "
                    + "FROM " + TABLE_TASKS + " t "
                    + "LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_TASK_CATEGORY_ID + " = c." + COL_CAT_ID + " ";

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
        seedDefaultCategories(db);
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
        seedDefaultCategories(db);
        backfillTaskCategories(db);
        backfillTaskTags(db);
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

    private void seedDefaultCategories(SQLiteDatabase db) {
        Object[][] defaults = {
                {Category.HEALTH.name(), "Sức khỏe", CategoryItem.DEFAULT_COLOR_HEALTH, CategoryItem.ICON_HEART, 0},
                {Category.WORK.name(), "Công việc", CategoryItem.DEFAULT_COLOR_WORK, CategoryItem.ICON_WORK, 1},
                {Category.MENTAL_HEALTH.name(), "Tinh thần", CategoryItem.DEFAULT_COLOR_MENTAL, CategoryItem.ICON_MENTAL, 2},
                {Category.OTHERS.name(), "Khác", CategoryItem.DEFAULT_COLOR_OTHERS, CategoryItem.ICON_FOLDER, 3}
        };
        for (Object[] row : defaults) {
            ContentValues cv = new ContentValues();
            cv.put(COL_CAT_CODE, (String) row[0]);
            cv.put(COL_CAT_NAME, (String) row[1]);
            cv.put(COL_CAT_COLOR_HEX, (String) row[2]);
            cv.put(COL_CAT_ICON_KEY, (String) row[3]);
            cv.put(COL_CAT_IS_DEFAULT, 1);
            cv.put(COL_CAT_SORT_ORDER, (Integer) row[4]);
            db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private void backfillTaskCategories(SQLiteDatabase db) {
        long othersId = findCategoryIdByCode(db, Category.OTHERS.name());
        db.execSQL("UPDATE " + TABLE_TASKS + " SET " + COL_TASK_CATEGORY_ID
                + " = (SELECT c." + COL_CAT_ID + " FROM " + TABLE_CATEGORIES + " c WHERE c." + COL_CAT_CODE
                + " = " + TABLE_TASKS + "." + COL_TASK_CATEGORY + " LIMIT 1) "
                + "WHERE " + COL_TASK_CATEGORY_ID + " IS NULL");
        if (othersId > 0) {
            db.execSQL("UPDATE " + TABLE_TASKS + " SET " + COL_TASK_CATEGORY_ID + " = ?, "
                    + COL_TASK_CATEGORY + " = ? WHERE " + COL_TASK_CATEGORY_ID + " IS NULL",
                    new Object[]{othersId, Category.OTHERS.name()});
        }
    }

    private void backfillTaskTags(SQLiteDatabase db) {
        String sql = "SELECT t." + COL_TASK_ID + ", t." + COL_TASK_TAGS + " FROM " + TABLE_TASKS + " t "
                + "WHERE t." + COL_TASK_TAGS + " IS NOT NULL AND t." + COL_TASK_TAGS + " != '' "
                + "AND NOT EXISTS (SELECT 1 FROM " + TABLE_TASK_TAGS + " tt WHERE tt." + COL_TT_TASK_ID + " = t." + COL_TASK_ID + ")";
        List<long[]> taskIds = new ArrayList<>();
        List<String> rawTagStrings = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                taskIds.add(new long[]{c.getLong(0)});
                rawTagStrings.add(c.getString(1));
            }
        }
        for (int i = 0; i < taskIds.size(); i++) {
            syncTaskTagsInternal(db, taskIds.get(i)[0], parseTags(rawTagStrings.get(i)));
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

    // ==================== CATEGORY CRUD ====================

    public List<CategoryItem> getAllCategories() {
        return getAllCategoriesInternal(getReadableDatabase());
    }

    private List<CategoryItem> getAllCategoriesInternal(SQLiteDatabase db) {
        List<CategoryItem> list = new ArrayList<>();
        try (Cursor c = db.query(TABLE_CATEGORIES, null, null, null, null, null,
                COL_CAT_SORT_ORDER + " ASC, " + COL_CAT_ID + " ASC")) {
            while (c.moveToNext()) list.add(parseCategory(c));
        }
        return list;
    }

    public CategoryItem getCategoryByCode(String code) {
        if (code == null || code.trim().isEmpty()) return null;
        return getCategoryByCodeInternal(getReadableDatabase(), CategoryItem.normalizeCode(code));
    }

    private CategoryItem getCategoryByCodeInternal(SQLiteDatabase db, String normalizedCode) {
        try (Cursor c = db.query(TABLE_CATEGORIES, null, COL_CAT_CODE + " = ?",
                new String[]{normalizedCode}, null, null, null, "1")) {
            if (c.moveToFirst()) return parseCategory(c);
        }
        return null;
    }

    public CategoryItem getCategoryById(long id) {
        if (id <= 0) return null;
        try (Cursor c = getReadableDatabase().query(TABLE_CATEGORIES, null, COL_CAT_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null, "1")) {
            if (c.moveToFirst()) return parseCategory(c);
        }
        return null;
    }

    private long findCategoryIdByCode(SQLiteDatabase db, String code) {
        if (code == null || code.trim().isEmpty()) return -1;
        try (Cursor c = db.query(TABLE_CATEGORIES, new String[]{COL_CAT_ID}, COL_CAT_CODE + " = ?",
                new String[]{CategoryItem.normalizeCode(code)}, null, null, null, "1")) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        return -1;
    }

    public long insertCategory(CategoryItem item) {
        if (item == null || item.getName().trim().isEmpty()) return -1;
        return inTx(db -> insertCategoryInternal(db, item));
    }

    private long insertCategoryInternal(SQLiteDatabase db, CategoryItem item) {
        String name = item.getName().trim();
        if (name.isEmpty()) return -1;
        String code = item.getCode();
        if (code == null || code.trim().isEmpty() || Category.OTHERS.name().equals(code) && !item.isDefault()) {
            code = generateUniqueCategoryCode(db, name);
        } else {
            code = CategoryItem.normalizeCode(code);
            if (findCategoryIdByCode(db, code) > 0) {
                code = generateUniqueCategoryCode(db, name);
            }
        }
        int nextOrder = item.getSortOrder();
        if (nextOrder <= 0) {
            try (Cursor c = db.rawQuery("SELECT COALESCE(MAX(" + COL_CAT_SORT_ORDER + "), 0) + 1 FROM " + TABLE_CATEGORIES, null)) {
                if (c.moveToFirst()) nextOrder = c.getInt(0);
            }
        }
        ContentValues cv = new ContentValues();
        cv.put(COL_CAT_CODE, code);
        cv.put(COL_CAT_NAME, name);
        cv.put(COL_CAT_COLOR_HEX, item.getColorHex());
        cv.put(COL_CAT_ICON_KEY, item.getIconKey());
        cv.put(COL_CAT_IS_DEFAULT, item.isDefault() ? 1 : 0);
        cv.put(COL_CAT_SORT_ORDER, nextOrder);
        long id = db.insert(TABLE_CATEGORIES, null, cv);
        if (id > 0) {
            item.setId(id);
            item.setCode(code);
            item.setSortOrder(nextOrder);
        }
        return id;
    }

    private String generateUniqueCategoryCode(SQLiteDatabase db, String name) {
        String base = "CUSTOM_" + CategoryItem.normalizeCode(name);
        if (base.length() > 28) base = base.substring(0, 28);
        String candidate = base;
        int suffix = 1;
        while (findCategoryIdByCode(db, candidate) > 0) {
            candidate = base + "_" + suffix++;
        }
        return candidate;
    }

    public int updateCategory(CategoryItem item) {
        if (item == null || item.getId() <= 0 || item.getName().trim().isEmpty()) return 0;
        ContentValues cv = new ContentValues();
        cv.put(COL_CAT_NAME, item.getName().trim());
        cv.put(COL_CAT_COLOR_HEX, item.getColorHex());
        cv.put(COL_CAT_ICON_KEY, item.getIconKey());
        return getWritableDatabase().update(TABLE_CATEGORIES, cv, COL_CAT_ID + " = ?",
                new String[]{String.valueOf(item.getId())});
    }

    public boolean deleteCategory(long categoryId) {
        return deleteCategory(categoryId, -1L);
    }

    public boolean deleteCategory(long categoryId, long targetCategoryId) {
        if (categoryId <= 0) return false;
        return inTx(db -> {
            String code = null;
            boolean isDefault = false;
            try (Cursor c = db.query(TABLE_CATEGORIES, new String[]{COL_CAT_CODE, COL_CAT_IS_DEFAULT},
                    COL_CAT_ID + " = ?", new String[]{String.valueOf(categoryId)}, null, null, null)) {
                if (!c.moveToFirst()) return false;
                code = c.getString(0);
                isDefault = c.getInt(1) == 1;
            }
            if (isDefault || Category.OTHERS.name().equalsIgnoreCase(code)) return false;

            CategoryItem targetCat = null;
            if (targetCategoryId > 0 && targetCategoryId != categoryId) {
                try (Cursor c = db.query(TABLE_CATEGORIES, null, COL_CAT_ID + " = ?",
                        new String[]{String.valueOf(targetCategoryId)}, null, null, null, "1")) {
                    if (c.moveToFirst()) targetCat = parseCategory(c);
                }
            }
            if (targetCat == null) {
                targetCat = getCategoryByCodeInternal(db, Category.OTHERS.name());
            }

            ContentValues reassign = new ContentValues();
            if (targetCat != null) {
                reassign.put(COL_TASK_CATEGORY, targetCat.getCode());
                reassign.put(COL_TASK_CATEGORY_ID, targetCat.getId());
            } else {
                reassign.put(COL_TASK_CATEGORY, Category.OTHERS.name());
                reassign.putNull(COL_TASK_CATEGORY_ID);
            }
            db.update(TABLE_TASKS, reassign, COL_TASK_CATEGORY_ID + " = ? OR " + COL_TASK_CATEGORY + " = ?",
                    new String[]{String.valueOf(categoryId), code});

            return db.delete(TABLE_CATEGORIES, COL_CAT_ID + " = ?",
                    new String[]{String.valueOf(categoryId)}) > 0;
        });
    }

    public int getTaskCountForCategory(long categoryId) {
        if (categoryId <= 0) return 0;
        CategoryItem item = getCategoryById(categoryId);
        if (item == null) return 0;
        String sql = "SELECT COUNT(*) FROM " + TABLE_TASKS + " WHERE " + COL_TASK_CATEGORY_ID + " = ? OR " + COL_TASK_CATEGORY + " = ?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(categoryId), item.getCode()})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    public Map<String, Integer> getCategoryTotalTaskCounts() {
        Map<String, Integer> counts = new HashMap<>();
        String sql = "SELECT " + COL_TASK_CATEGORY + ", COUNT(*) FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 GROUP BY " + COL_TASK_CATEGORY;
        try (Cursor c = getReadableDatabase().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String code = c.getString(0);
                if (code != null) counts.put(CategoryItem.normalizeCode(code), c.getInt(1));
            }
        }
        return counts;
    }

    private static CategoryItem parseCategory(Cursor c) {
        return new CategoryItem(
                c.getLong(c.getColumnIndexOrThrow(COL_CAT_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_CAT_CODE)),
                c.getString(c.getColumnIndexOrThrow(COL_CAT_NAME)),
                c.getString(c.getColumnIndexOrThrow(COL_CAT_COLOR_HEX)),
                c.getString(c.getColumnIndexOrThrow(COL_CAT_ICON_KEY)),
                c.getInt(c.getColumnIndexOrThrow(COL_CAT_IS_DEFAULT)) == 1,
                c.getInt(c.getColumnIndexOrThrow(COL_CAT_SORT_ORDER))
        );
    }

    // ==================== TAG CRUD ====================

    public List<TagItem> getAllTags() {
        List<TagItem> list = new ArrayList<>();
        String sql = "SELECT tg." + COL_TAG_ID + ", tg." + COL_TAG_NAME + ", tg." + COL_TAG_COLOR_HEX + ", "
                + "COUNT(CASE WHEN t." + COL_TASK_ARCHIVED + " = 0 THEN 1 END) AS task_count "
                + "FROM " + TABLE_TAGS + " tg "
                + "LEFT JOIN " + TABLE_TASK_TAGS + " tt ON tg." + COL_TAG_ID + " = tt." + COL_TT_TAG_ID + " "
                + "LEFT JOIN " + TABLE_TASKS + " t ON tt." + COL_TT_TASK_ID + " = t." + COL_TASK_ID + " "
                + "GROUP BY tg." + COL_TAG_ID + " "
                + "ORDER BY task_count DESC, LOWER(tg." + COL_TAG_NAME + ") ASC";
        try (Cursor c = getReadableDatabase().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                list.add(new TagItem(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3)));
            }
        }
        return list;
    }

    public long insertOrGetTag(String rawName, String colorHex) {
        String norm = normalizeTag(rawName);
        if (norm.isEmpty()) return -1;
        return inTx(db -> insertOrGetTagInternal(db, norm, colorHex));
    }

    private long insertOrGetTagInternal(SQLiteDatabase db, String normalizedName, String colorHex) {
        if (normalizedName == null || normalizedName.isEmpty()) return -1;
        try (Cursor c = db.query(TABLE_TAGS, new String[]{COL_TAG_ID},
                COL_TAG_NAME + " = ? COLLATE NOCASE", new String[]{normalizedName}, null, null, null, "1")) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        ContentValues cv = new ContentValues();
        cv.put(COL_TAG_NAME, normalizedName);
        cv.put(COL_TAG_COLOR_HEX, CategoryItem.normalizeColorHex(
                colorHex != null ? colorHex : TagItem.DEFAULT_COLOR_HEX));
        return db.insert(TABLE_TAGS, null, cv);
    }

    public boolean renameTag(long tagId, String newRawName) {
        String norm = normalizeTag(newRawName);
        if (tagId <= 0 || norm.isEmpty()) return false;
        return inTx(db -> {
            List<Long> affectedTaskIds = getTaskIdsForTagInternal(db, tagId);
            long existingOtherId = -1;
            try (Cursor c = db.query(TABLE_TAGS, new String[]{COL_TAG_ID},
                    COL_TAG_NAME + " = ? COLLATE NOCASE AND " + COL_TAG_ID + " != ?",
                    new String[]{norm, String.valueOf(tagId)}, null, null, null, "1")) {
                if (c.moveToFirst()) existingOtherId = c.getLong(0);
            }
            if (existingOtherId > 0) {
                for (Long tid : affectedTaskIds) {
                    ContentValues tt = new ContentValues();
                    tt.put(COL_TT_TASK_ID, tid);
                    tt.put(COL_TT_TAG_ID, existingOtherId);
                    db.insertWithOnConflict(TABLE_TASK_TAGS, null, tt, SQLiteDatabase.CONFLICT_IGNORE);
                }
                db.delete(TABLE_TAGS, COL_TAG_ID + " = ?", new String[]{String.valueOf(tagId)});
            } else {
                ContentValues cv = new ContentValues();
                cv.put(COL_TAG_NAME, norm);
                if (db.update(TABLE_TAGS, cv, COL_TAG_ID + " = ?", new String[]{String.valueOf(tagId)}) <= 0) {
                    return false;
                }
            }
            for (Long tid : affectedTaskIds) refreshTaskTagsCacheInternal(db, tid);
            return true;
        });
    }

    public boolean deleteTag(long tagId) {
        if (tagId <= 0) return false;
        return inTx(db -> {
            List<Long> affectedTaskIds = getTaskIdsForTagInternal(db, tagId);
            int deleted = db.delete(TABLE_TAGS, COL_TAG_ID + " = ?", new String[]{String.valueOf(tagId)});
            if (deleted > 0) {
                for (Long tid : affectedTaskIds) refreshTaskTagsCacheInternal(db, tid);
                return true;
            }
            return false;
        });
    }

    private List<Long> getTaskIdsForTagInternal(SQLiteDatabase db, long tagId) {
        List<Long> ids = new ArrayList<>();
        try (Cursor c = db.query(TABLE_TASK_TAGS, new String[]{COL_TT_TASK_ID},
                COL_TT_TAG_ID + " = ?", new String[]{String.valueOf(tagId)}, null, null, null)) {
            while (c.moveToNext()) ids.add(c.getLong(0));
        }
        return ids;
    }

    private List<String> getTagsForTaskInternal(SQLiteDatabase db, long taskId) {
        List<String> tags = new ArrayList<>();
        String sql = "SELECT tg." + COL_TAG_NAME + " FROM " + TABLE_TAGS + " tg "
                + "INNER JOIN " + TABLE_TASK_TAGS + " tt ON tg." + COL_TAG_ID + " = tt." + COL_TT_TAG_ID + " "
                + "WHERE tt." + COL_TT_TASK_ID + " = ? ORDER BY LOWER(tg." + COL_TAG_NAME + ") ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(taskId)})) {
            while (c.moveToNext()) {
                String name = c.getString(0);
                if (name != null && !name.trim().isEmpty()) tags.add(name.trim());
            }
        }
        return tags;
    }

    private void syncTaskTagsInternal(SQLiteDatabase db, long taskId, List<String> tags) {
        if (taskId <= 0) return;
        db.delete(TABLE_TASK_TAGS, COL_TT_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
        List<String> normalized = parseTags(serializeTags(tags));
        for (String tagName : normalized) {
            long tagId = insertOrGetTagInternal(db, tagName, TagItem.DEFAULT_COLOR_HEX);
            if (tagId > 0) {
                ContentValues tt = new ContentValues();
                tt.put(COL_TT_TASK_ID, taskId);
                tt.put(COL_TT_TAG_ID, tagId);
                db.insertWithOnConflict(TABLE_TASK_TAGS, null, tt, SQLiteDatabase.CONFLICT_IGNORE);
            }
        }
    }

    private void refreshTaskTagsCacheInternal(SQLiteDatabase db, long taskId) {
        List<String> currentTags = getTagsForTaskInternal(db, taskId);
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_TAGS, serializeTags(currentTags));
        db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
    }

    // ==================== TASK HELPERS ====================

    private CategoryItem resolveCategoryForTask(SQLiteDatabase db, Task t) {
        if (t.getCategoryId() > 0) {
            try (Cursor c = db.query(TABLE_CATEGORIES, null, COL_CAT_ID + " = ?",
                    new String[]{String.valueOf(t.getCategoryId())}, null, null, null, "1")) {
                if (c.moveToFirst()) return parseCategory(c);
            }
        }
        CategoryItem byCode = getCategoryByCodeInternal(db, t.getCategoryCode());
        if (byCode != null) return byCode;
        CategoryItem others = getCategoryByCodeInternal(db, Category.OTHERS.name());
        return others;
    }

    private ContentValues taskCv(SQLiteDatabase db, Task t) {
        CategoryItem resolvedCat = resolveCategoryForTask(db, t);
        String catCode = resolvedCat != null ? resolvedCat.getCode() : t.getCategoryCode();
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_TITLE, t.getTitle());
        cv.put(COL_TASK_CATEGORY, catCode);
        if (resolvedCat != null && resolvedCat.getId() > 0) {
            cv.put(COL_TASK_CATEGORY_ID, resolvedCat.getId());
            t.applyCategoryItem(resolvedCat);
        } else {
            cv.putNull(COL_TASK_CATEGORY_ID);
        }
        cv.put(COL_TASK_DATE, t.getDate());
        cv.put(COL_TASK_START_HOUR, t.getStartHour());
        cv.put(COL_TASK_START_MINUTE, t.getStartMinute());
        cv.put(COL_TASK_DURATION, t.getDurationHours());
        cv.put(COL_TASK_DURATION_MINUTES, t.getDurationMinutes());
        cv.put(COL_TASK_REMINDER_LEAD_MINUTES, t.getReminderLeadMinutes());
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
        long id = db.insert(TABLE_TASKS, null, taskCv(db, task));
        task.setId(id);
        insertSubtasksForTask(db, id, task.getSubtasks());
        syncTaskTagsInternal(db, id, task.getTags());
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
            ContentValues cv = taskCv(db, task);
            if (scheduleChanged) cv.put(COL_TASK_NEXT_OCCURRENCE_ID, 0);
            int rows = db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", idArg);
            if (rows > 0) {
                db.delete(TABLE_SUBTASKS, COL_SUBTASK_TASK_ID + " = ?", idArg);
                insertSubtasksForTask(db, task.getId(), task.getSubtasks());
                syncTaskTagsInternal(db, task.getId(), task.getTags());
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
        return getArchivedTasks(null);
    }

    public List<Task> getArchivedTasks(String searchQuery) {
        return queryTasks(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 1 ORDER BY t."
                + COL_TASK_DATE + " DESC, t." + COL_TASK_ID + " DESC", null, normalizeSearch(searchQuery), true);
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
        try (Cursor c = db.rawQuery(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ID + " = ? LIMIT 1",
                new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) {
                Task t = parseTask(db, c);
                t.setSubtasks(getSubtasksForTaskInternal(db, t.getId()));
                return t;
            }
        }
        return null;
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter) {
        return getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                null, null, null, false, SortOrder.PRIORITY);
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery) {
        return getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, null, null, false, SortOrder.PRIORITY);
    }

    public List<Task> getTasks(String dateFilter, Category categoryFilter, String searchQuery,
                               Priority priorityFilter, boolean hideCompleted, SortOrder sortOrder) {
        return getTasks(dateFilter, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, priorityFilter, null, hideCompleted, sortOrder);
    }

    public List<Task> getTasks(String dateFilter, String categoryCodeFilter, String searchQuery,
                               Priority priorityFilter, String tagFilter,
                               boolean hideCompleted, SortOrder sortOrder) {
        StringBuilder sql = new StringBuilder(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 0");
        List<String> args = new ArrayList<>();
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_DATE + " = ?");
            args.add(dateFilter.trim());
        }
        if (categoryCodeFilter != null && !categoryCodeFilter.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_CATEGORY + " = ?");
            args.add(CategoryItem.normalizeCode(categoryCodeFilter));
        }
        if (priorityFilter != null) {
            sql.append(" AND t." + COL_TASK_PRIORITY + " = ?");
            args.add(String.valueOf(priorityFilter.getLevel()));
        }
        String normTag = normalizeTag(tagFilter);
        if (!normTag.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM " + TABLE_TASK_TAGS + " tt INNER JOIN " + TABLE_TAGS
                    + " tg ON tt." + COL_TT_TAG_ID + " = tg." + COL_TAG_ID + " WHERE tt." + COL_TT_TASK_ID
                    + " = t." + COL_TASK_ID + " AND tg." + COL_TAG_NAME + " = ? COLLATE NOCASE)");
            args.add(normTag);
        }
        if (hideCompleted) sql.append(" AND t." + COL_TASK_COMPLETED + " = 0");

        SortOrder sort = sortOrder != null ? sortOrder : SortOrder.PRIORITY;
        if (sort == SortOrder.TIME) {
            sql.append(" ORDER BY t." + COL_TASK_COMPLETED + " ASC, CASE WHEN t." + COL_TASK_START_HOUR
                    + " >= 0 THEN 0 ELSE 1 END ASC, t." + COL_TASK_START_HOUR + " ASC, t."
                    + COL_TASK_START_MINUTE + " ASC, t." + COL_TASK_PRIORITY + " DESC, t." + COL_TASK_ID + " ASC");
        } else if (sort == SortOrder.TITLE) {
            sql.append(" ORDER BY t." + COL_TASK_COMPLETED + " ASC, LOWER(t." + COL_TASK_TITLE + ") ASC, t." + COL_TASK_ID + " ASC");
        } else {
            sql.append(" ORDER BY t." + COL_TASK_COMPLETED + " ASC, t." + COL_TASK_PRIORITY + " DESC, t." + COL_TASK_ID + " ASC");
        }
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizeSearch(searchQuery), true);
    }

    public List<Task> getOverdueTasks(String todayDate, Category categoryFilter,
                                      String searchQuery, Priority priorityFilter) {
        return getOverdueTasks(todayDate, categoryFilter != null ? categoryFilter.name() : null,
                searchQuery, priorityFilter, null);
    }

    public List<Task> getOverdueTasks(String todayDate, String categoryCodeFilter,
                                      String searchQuery, Priority priorityFilter, String tagFilter) {
        if (todayDate == null || todayDate.trim().isEmpty()) return new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_TASK_WITH_CAT
                + "WHERE t." + COL_TASK_ARCHIVED + " = 0 AND t." + COL_TASK_COMPLETED + " = 0 AND t." + COL_TASK_DATE
                + " IS NOT NULL AND t." + COL_TASK_DATE + " != '' AND t." + COL_TASK_DATE + " < ?");
        List<String> args = new ArrayList<>();
        args.add(todayDate.trim());
        if (categoryCodeFilter != null && !categoryCodeFilter.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_CATEGORY + " = ?");
            args.add(CategoryItem.normalizeCode(categoryCodeFilter));
        }
        if (priorityFilter != null) {
            sql.append(" AND t." + COL_TASK_PRIORITY + " = ?");
            args.add(String.valueOf(priorityFilter.getLevel()));
        }
        String normTag = normalizeTag(tagFilter);
        if (!normTag.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM " + TABLE_TASK_TAGS + " tt INNER JOIN " + TABLE_TAGS
                    + " tg ON tt." + COL_TT_TAG_ID + " = tg." + COL_TAG_ID + " WHERE tt." + COL_TT_TASK_ID
                    + " = t." + COL_TASK_ID + " AND tg." + COL_TAG_NAME + " = ? COLLATE NOCASE)");
            args.add(normTag);
        }
        sql.append(" ORDER BY t." + COL_TASK_DATE + " ASC, t." + COL_TASK_PRIORITY + " DESC, t." + COL_TASK_ID + " ASC");
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizeSearch(searchQuery), true);
    }

    private static String normalizeSearch(String q) {
        if (q == null) return null;
        String t = DateUtils.normalizeForSearch(q);
        return t.isEmpty() ? null : t;
    }

    private static boolean matchesSearch(Task t, String q) {
        if (q == null) return true;
        if (t.getTitle() != null && DateUtils.normalizeForSearch(t.getTitle()).contains(q)) return true;
        if (t.getNotes() != null && DateUtils.normalizeForSearch(t.getNotes()).contains(q)) return true;
        if (t.getCategoryName() != null && DateUtils.normalizeForSearch(t.getCategoryName()).contains(q)) return true;
        if (t.getTags() != null) {
            for (String tag : t.getTags()) {
                if (tag != null && DateUtils.normalizeForSearch(tag).contains(q)) return true;
            }
        }
        return false;
    }

    private List<Task> queryTasks(String sql, String[] args, String normalizedSearch, boolean withSubtasks) {
        List<Task> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                Task t = parseTask(db, c);
                if (!matchesSearch(t, normalizedSearch)) continue;
                if (withSubtasks) t.setSubtasks(getSubtasksForTaskInternal(db, t.getId()));
                list.add(t);
            }
        }
        return list;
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
        return queryTasks(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 0 AND t." + COL_TASK_DATE
                + " = ? AND t." + COL_TASK_START_HOUR + " >= 0 ORDER BY t." + COL_TASK_START_HOUR + " ASC, t."
                + COL_TASK_START_MINUTE + " ASC",
                new String[]{date.trim()}, null, false);
    }

    public List<Task> getUnfinishedScheduledTasks(String fromDate) {
        StringBuilder sql = new StringBuilder(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED
                + " = 0 AND t." + COL_TASK_COMPLETED + " = 0 AND t." + COL_TASK_START_HOUR
                + " >= 0 AND t." + COL_TASK_DATE + " IS NOT NULL AND t." + COL_TASK_DATE + " != ''");
        List<String> args = new ArrayList<>();
        if (fromDate != null && !fromDate.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_DATE + " >= ?");
            args.add(fromDate.trim());
        }
        sql.append(" ORDER BY t." + COL_TASK_DATE + " ASC, t." + COL_TASK_START_HOUR + " ASC, t." + COL_TASK_START_MINUTE + " ASC");
        return queryTasks(sql.toString(), args.toArray(new String[0]), null, false);
    }

    public List<Task> findConflictingTasks(String date, int startHour, int startMinute,
                                           int durationMinutes, long excludeTaskId) {
        List<Task> conflicts = new ArrayList<>();
        if (date == null || date.trim().isEmpty() || startHour < 0 || startHour > 23) return conflicts;
        int newStart = startHour * 60 + Math.max(0, Math.min(59, startMinute));
        int newEnd = newStart + Math.max(Task.MIN_DURATION_MINUTES, durationMinutes);
        List<Task> sameDay = getScheduledTasksForDate(date);
        for (Task t : sameDay) {
            if (t.getId() == excludeTaskId || t.isCompleted() || t.isArchived()) continue;
            int s = t.getStartTotalMinutes();
            int e = t.getEndTotalMinutes();
            if (s >= 0 && newStart < e && s < newEnd) {
                conflicts.add(t);
            }
        }
        return conflicts;
    }

    public boolean areAllSubtasksCompleted(long taskId) {
        if (taskId <= 0) return false;
        String sql = "SELECT COUNT(*), COALESCE(SUM(CASE WHEN " + COL_SUBTASK_COMPLETED + " = 1 THEN 1 ELSE 0 END), 0) "
                + "FROM " + TABLE_SUBTASKS + " WHERE " + COL_SUBTASK_TASK_ID + " = ?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(taskId)})) {
            if (c.moveToFirst()) {
                int total = c.getInt(0);
                int done = c.getInt(1);
                return total > 0 && done == total;
            }
        }
        return false;
    }

    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               boolean unscheduledOnly, String searchQuery) {
        UpcomingMode mode = unscheduledOnly ? UpcomingMode.UNSCHEDULED
                : (maxDateOrNull != null && !maxDateOrNull.trim().isEmpty()) ? UpcomingMode.NEXT_7_DAYS
                : UpcomingMode.ALL;
        return getUpcomingOrSearchTasks(todayDate, maxDateOrNull, mode, searchQuery,
                null, null, null, false, SortOrder.TIME);
    }

    public List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                               UpcomingMode mode, String searchQuery,
                                               String categoryCodeFilter, Priority priorityFilter,
                                               String tagFilter, boolean hideCompleted, SortOrder sortOrder) {
        String normalizedSearch = normalizeSearch(searchQuery);
        UpcomingMode safeMode = mode != null ? mode : UpcomingMode.ALL;
        StringBuilder sql = new StringBuilder(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 0");
        List<String> args = new ArrayList<>();

        if (normalizedSearch == null) {
            if (safeMode == UpcomingMode.NO_DATE) {
                sql.append(" AND (t." + COL_TASK_DATE + " IS NULL OR t." + COL_TASK_DATE + " = '')");
            } else {
                boolean hasMin = todayDate != null && !todayDate.trim().isEmpty();
                boolean hasMax = safeMode == UpcomingMode.NEXT_7_DAYS
                        && maxDateOrNull != null && !maxDateOrNull.trim().isEmpty();
                if (hasMax) {
                    sql.append(" AND t." + COL_TASK_DATE + " IS NOT NULL AND t." + COL_TASK_DATE + " != ''");
                    if (hasMin) {
                        sql.append(" AND t." + COL_TASK_DATE + " >= ?");
                        args.add(todayDate.trim());
                    }
                    sql.append(" AND t." + COL_TASK_DATE + " <= ?");
                    args.add(maxDateOrNull.trim());
                } else if (hasMin) {
                    // ALL & UNSCHEDULED include today/future tasks AND no-date (Inbox) tasks
                    sql.append(" AND (t." + COL_TASK_DATE + " IS NULL OR t." + COL_TASK_DATE
                            + " = '' OR t." + COL_TASK_DATE + " >= ?)");
                    args.add(todayDate.trim());
                }
            }
        }
        if (safeMode == UpcomingMode.UNSCHEDULED) {
            sql.append(" AND t." + COL_TASK_START_HOUR + " < 0");
        }
        if (categoryCodeFilter != null && !categoryCodeFilter.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_CATEGORY + " = ?");
            args.add(CategoryItem.normalizeCode(categoryCodeFilter));
        }
        if (priorityFilter != null) {
            sql.append(" AND t." + COL_TASK_PRIORITY + " = ?");
            args.add(String.valueOf(priorityFilter.getLevel()));
        }
        String normTag = normalizeTag(tagFilter);
        if (!normTag.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM " + TABLE_TASK_TAGS + " tt INNER JOIN " + TABLE_TAGS
                    + " tg ON tt." + COL_TT_TAG_ID + " = tg." + COL_TAG_ID + " WHERE tt." + COL_TT_TASK_ID
                    + " = t." + COL_TASK_ID + " AND tg." + COL_TAG_NAME + " = ? COLLATE NOCASE)");
            args.add(normTag);
        }
        if (hideCompleted) {
            sql.append(" AND t." + COL_TASK_COMPLETED + " = 0");
        }

        SortOrder sort = sortOrder != null ? sortOrder : SortOrder.TIME;
        if (sort == SortOrder.PRIORITY) {
            sql.append(" ORDER BY t." + COL_TASK_COMPLETED + " ASC, t." + COL_TASK_PRIORITY
                    + " DESC, CASE WHEN t." + COL_TASK_DATE + " IS NULL OR t." + COL_TASK_DATE + " = '' THEN 1 ELSE 0 END ASC, t."
                    + COL_TASK_DATE + " ASC, t." + COL_TASK_START_HOUR + " ASC, t." + COL_TASK_START_MINUTE + " ASC, t." + COL_TASK_ID + " DESC");
        } else if (sort == SortOrder.TITLE) {
            sql.append(" ORDER BY t." + COL_TASK_COMPLETED + " ASC, LOWER(t." + COL_TASK_TITLE + ") ASC, t." + COL_TASK_ID + " DESC");
        } else {
            sql.append(" ORDER BY t." + COL_TASK_COMPLETED + " ASC, CASE WHEN t." + COL_TASK_DATE
                    + " IS NULL OR t." + COL_TASK_DATE + " = '' THEN 1 ELSE 0 END ASC, t." + COL_TASK_DATE
                    + " ASC, CASE WHEN t." + COL_TASK_START_HOUR + " >= 0 THEN 0 ELSE 1 END ASC, t."
                    + COL_TASK_START_HOUR + " ASC, t." + COL_TASK_START_MINUTE + " ASC, t."
                    + COL_TASK_PRIORITY + " DESC, t." + COL_TASK_ID + " DESC");
        }
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizedSearch, true);
    }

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
        public final int[] dayTotal;
        public final int[] dayDone;

        public StatsSummary(int total, int completed, int pending, int overdue,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
            this(total, completed, pending, overdue, 0, 0,
                    categoryTotal, categoryDone, categoryStats, dayLabels, dayTotal, dayDone);
        }

        public StatsSummary(int total, int completed, int pending, int overdue,
                            int currentStreak, int scheduledMinutes,
                            int[] categoryTotal, int[] categoryDone,
                            List<CategoryStat> categoryStats,
                            String[] dayLabels, int[] dayTotal, int[] dayDone) {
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
            this.dayTotal = dayTotal;
            this.dayDone = dayDone;
        }
    }

    public StatsSummary getStatsSummary(String todayDate) {
        return getStatsSummary(todayDate, StatsRange.ALL);
    }

    public StatsSummary getStatsSummary(String todayDate, StatsRange range) {
        SQLiteDatabase db = getReadableDatabase();
        List<CategoryItem> allCategories = getAllCategoriesInternal(db);
        StatsRange safeRange = range != null ? range : StatsRange.ALL;

        int catCount = Category.values().length;
        int[] categoryTotal = new int[catCount];
        int[] categoryDone = new int[catCount];
        Map<String, int[]> dynamicCatCounts = new LinkedHashMap<>();
        for (CategoryItem ci : allCategories) {
            dynamicCatCounts.put(ci.getCode(), new int[]{0, 0}); // [done, total]
        }

        String[] dayLabels = new String[7];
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
            dayIndexMap.put(DateUtils.formatDbDate(d), i);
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
                categoryTotal, categoryDone, categoryStats, dayLabels, dayTotal, dayDone);
    }

    public List<Task> getAllTasks() {
        return queryTasks(SELECT_TASK_WITH_CAT + "ORDER BY t." + COL_TASK_DATE + " ASC, t." + COL_TASK_ID + " ASC",
                null, null, true);
    }

    public int importTasks(List<Task> tasks, boolean replaceExisting) {
        return importBackupData(null, null, tasks, replaceExisting);
    }

    public int importBackupData(List<CategoryItem> categories, List<TagItem> tags,
                                List<Task> tasks, boolean replaceExisting) {
        if (tasks == null && categories == null && tags == null) return 0;
        return inTx(db -> {
            if (replaceExisting) {
                db.delete(TABLE_TASK_TAGS, null, null);
                db.delete(TABLE_SUBTASKS, null, null);
                db.delete(TABLE_TASKS, null, null);
                db.delete(TABLE_TAGS, null, null);
                db.delete(TABLE_CATEGORIES, COL_CAT_IS_DEFAULT + " = 0", null);
            }
            if (categories != null) {
                for (CategoryItem cat : categories) {
                    if (cat == null || cat.getName().trim().isEmpty()) continue;
                    CategoryItem existing = getCategoryByCodeInternal(db, cat.getCode());
                    if (existing != null) {
                        ContentValues cv = new ContentValues();
                        cv.put(COL_CAT_NAME, cat.getName().trim());
                        cv.put(COL_CAT_COLOR_HEX, cat.getColorHex());
                        cv.put(COL_CAT_ICON_KEY, cat.getIconKey());
                        db.update(TABLE_CATEGORIES, cv, COL_CAT_ID + " = ?",
                                new String[]{String.valueOf(existing.getId())});
                    } else {
                        ContentValues cv = new ContentValues();
                        cv.put(COL_CAT_CODE, cat.getCode());
                        cv.put(COL_CAT_NAME, cat.getName().trim());
                        cv.put(COL_CAT_COLOR_HEX, cat.getColorHex());
                        cv.put(COL_CAT_ICON_KEY, cat.getIconKey());
                        cv.put(COL_CAT_IS_DEFAULT, cat.isDefault() ? 1 : 0);
                        cv.put(COL_CAT_SORT_ORDER, cat.getSortOrder());
                        db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
                    }
                }
            }
            if (tags != null) {
                for (TagItem tg : tags) {
                    if (tg == null || tg.getName().trim().isEmpty()) continue;
                    insertOrGetTagInternal(db, normalizeTag(tg.getName()), tg.getColorHex());
                }
            }
            int imported = 0;
            if (tasks != null) {
                for (Task t : tasks) {
                    if (t == null || t.getTitle() == null || t.getTitle().trim().isEmpty()) continue;
                    Task copy = new Task(-1, t.getTitle().trim(), t.getCategory(), t.getDate(),
                            t.getStartHour(), t.getDurationHours(), t.isCompleted());
                    copy.setStartMinute(t.getStartMinute());
                    copy.setDurationMinutes(t.getDurationMinutes());
                    copy.setReminderLeadMinutes(t.getReminderLeadMinutes());
                    copy.setCategoryCode(t.getCategoryCode());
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
            }
            return imported;
        });
    }

    private static boolean taskExists(SQLiteDatabase db, Task t) {
        String date = t.getDate();
        String sql = "SELECT 1 FROM " + TABLE_TASKS + " WHERE LOWER(TRIM(" + COL_TASK_TITLE + ")) = LOWER(TRIM(?)) AND "
                + (date == null ? "(" + COL_TASK_DATE + " IS NULL OR " + COL_TASK_DATE + " = '')" : COL_TASK_DATE + " = ?")
                + " AND " + COL_TASK_START_HOUR + " = ? AND " + COL_TASK_START_MINUTE + " = ? LIMIT 1";
        List<String> args = new ArrayList<>();
        args.add(t.getTitle());
        if (date != null) args.add(date);
        args.add(String.valueOf(t.getStartHour()));
        args.add(String.valueOf(t.getStartMinute()));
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

    public Map<String, Integer> getCategoryCountsByCode(String date) {
        Map<String, Integer> counts = new HashMap<>();
        if (date == null || date.trim().isEmpty()) return counts;
        String sql = "SELECT " + COL_TASK_CATEGORY + ", COUNT(*) FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 AND " + COL_TASK_DATE + " = ? GROUP BY " + COL_TASK_CATEGORY;
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{date.trim()})) {
            while (c.moveToNext()) {
                String code = c.getString(0);
                if (code != null) counts.put(CategoryItem.normalizeCode(code), c.getInt(1));
            }
        }
        return counts;
    }

    private Task parseTask(SQLiteDatabase db, Cursor c) {
        String rawCatCode = c.getString(c.getColumnIndexOrThrow(COL_TASK_CATEGORY));
        Task task = new Task(
                c.getLong(c.getColumnIndexOrThrow(COL_TASK_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_TASK_TITLE)),
                Category.fromString(rawCatCode),
                c.getString(c.getColumnIndexOrThrow(COL_TASK_DATE)),
                c.getInt(c.getColumnIndexOrThrow(COL_TASK_START_HOUR)),
                c.getInt(c.getColumnIndexOrThrow(COL_TASK_DURATION)),
                c.getInt(c.getColumnIndexOrThrow(COL_TASK_COMPLETED)) == 1
        );
        int startMinIdx = c.getColumnIndex(COL_TASK_START_MINUTE);
        if (startMinIdx != -1 && !c.isNull(startMinIdx)) task.setStartMinute(c.getInt(startMinIdx));
        int durMinIdx = c.getColumnIndex(COL_TASK_DURATION_MINUTES);
        if (durMinIdx != -1 && !c.isNull(durMinIdx)) {
            int dm = c.getInt(durMinIdx);
            if (dm > 0) task.setDurationMinutes(dm);
        }
        int leadIdx = c.getColumnIndex(COL_TASK_REMINDER_LEAD_MINUTES);
        if (leadIdx != -1 && !c.isNull(leadIdx)) task.setReminderLeadMinutes(c.getInt(leadIdx));

        task.setCategoryCode(rawCatCode);
        int catIdIdx = c.getColumnIndex(COL_TASK_CATEGORY_ID);
        if (catIdIdx != -1 && !c.isNull(catIdIdx)) task.setCategoryId(c.getLong(catIdIdx));
        int joinedCodeIdx = c.getColumnIndex("joined_cat_code");
        if (joinedCodeIdx != -1 && !c.isNull(joinedCodeIdx)) task.setCategoryCode(c.getString(joinedCodeIdx));
        int joinedNameIdx = c.getColumnIndex("joined_cat_name");
        if (joinedNameIdx != -1 && !c.isNull(joinedNameIdx)) task.setCategoryName(c.getString(joinedNameIdx));
        int joinedColorIdx = c.getColumnIndex("joined_cat_color");
        if (joinedColorIdx != -1 && !c.isNull(joinedColorIdx)) task.setCategoryColorHex(c.getString(joinedColorIdx));

        int priIdx = c.getColumnIndex(COL_TASK_PRIORITY);
        if (priIdx != -1) task.setPriority(Priority.fromLevel(c.getInt(priIdx)));
        int notesIdx = c.getColumnIndex(COL_TASK_NOTES);
        if (notesIdx != -1) task.setNotes(c.getString(notesIdx));
        int repIdx = c.getColumnIndex(COL_TASK_REPEAT_RULE);
        if (repIdx != -1) task.setRepeatRule(RepeatRule.fromString(c.getString(repIdx)));

        List<String> relTags = getTagsForTaskInternal(db, task.getId());
        if (!relTags.isEmpty()) {
            task.setTags(relTags);
        } else {
            int tagsIdx = c.getColumnIndex(COL_TASK_TAGS);
            if (tagsIdx != -1) task.setTags(parseTags(c.getString(tagsIdx)));
        }

        int archIdx = c.getColumnIndex(COL_TASK_ARCHIVED);
        if (archIdx != -1) task.setArchived(c.getInt(archIdx) == 1);
        return task;
    }

    public Task createNextOccurrenceIfRecurring(Task completedTask) {
        return createNextOccurrenceIfRecurring(completedTask, DateUtils.formatDbDate(new Date()));
    }

    public Task createNextOccurrenceIfRecurring(Task completedTask, String todayDate) {
        if (completedTask == null || completedTask.getRepeatRule() == RepeatRule.NONE) return null;
        String nextDate = DateUtils.getNextRepeatDateFromToday(
                completedTask.getDate(), completedTask.getRepeatRule(), todayDate);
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
                            + COL_TASK_START_MINUTE + " = ? AND " + COL_TASK_REPEAT_RULE + " = ?",
                    new String[]{nextDate, completedTask.getTitle(), completedTask.getCategoryCode(),
                            String.valueOf(completedTask.getStartHour()),
                            String.valueOf(completedTask.getStartMinute()),
                            completedTask.getRepeatRule().name()},
                    null, null, null, "1")) {
                if (c.moveToFirst()) {
                    linkNextOccurrence(db, srcId, c.getLong(0));
                    return null;
                }
            }
            Task next = new Task(-1, completedTask.getTitle(), completedTask.getCategory(), nextDate,
                    completedTask.getStartHour(), completedTask.getDurationHours(), false);
            next.setStartMinute(completedTask.getStartMinute());
            next.setDurationMinutes(completedTask.getDurationMinutes());
            next.setReminderLeadMinutes(completedTask.getReminderLeadMinutes());
            next.setCategoryId(completedTask.getCategoryId());
            next.setCategoryCode(completedTask.getCategoryCode());
            next.setCategoryName(completedTask.getCategoryName());
            next.setCategoryColorHex(completedTask.getCategoryColorHex());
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

    /**
     * If a recurring task is unchecked after being checked, deletes the auto-generated next
     * occurrence (only if it has not been completed yet) and returns its ID (> 0) so the caller
     * can cancel its scheduled reminder.
     */
    public long revertNextOccurrenceIfUncompleted(long srcTaskId) {
        if (srcTaskId <= 0) return -1;
        return inTx(db -> {
            long nextId = -1;
            try (Cursor c = db.query(TABLE_TASKS, new String[]{COL_TASK_NEXT_OCCURRENCE_ID},
                    COL_TASK_ID + " = ?", new String[]{String.valueOf(srcTaskId)}, null, null, null, "1")) {
                if (c.moveToFirst()) nextId = c.getLong(0);
            }
            if (nextId <= 0) return -1L;

            boolean nextStillPending = false;
            try (Cursor c = db.query(TABLE_TASKS, new String[]{COL_TASK_COMPLETED},
                    COL_TASK_ID + " = ?", new String[]{String.valueOf(nextId)}, null, null, null, "1")) {
                if (c.moveToFirst()) nextStillPending = c.getInt(0) == 0;
            }
            linkNextOccurrence(db, srcTaskId, 0);
            if (nextStillPending) {
                int deleted = db.delete(TABLE_TASKS, COL_TASK_ID + " = ?", new String[]{String.valueOf(nextId)});
                if (deleted > 0) return nextId;
            }
            return -1L;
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
