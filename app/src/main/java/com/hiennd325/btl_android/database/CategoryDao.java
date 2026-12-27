package com.hiennd325.btl_android.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.hiennd325.btl_android.database.DatabaseHelper.*;

class CategoryDao {

    private final DatabaseHelper helper;

    // Khởi tạo CategoryDao với DatabaseHelper
    CategoryDao(DatabaseHelper helper) {
        this.helper = helper;
    }

    // Tạo sẵn các danh mục mặc định nếu chưa có
    void seedDefaultCategories(SQLiteDatabase db) {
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

    // Gán category_id cho các công việc cũ chưa có liên kết
    void backfillTaskCategories(SQLiteDatabase db) {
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

    // Lấy tất cả danh mục theo thứ tự sắp xếp
    List<CategoryItem> getAllCategories() {
        return getAllCategoriesInternal(helper.getReadableDatabase());
    }

    // Truy vấn tất cả danh mục từ kết nối db
    List<CategoryItem> getAllCategoriesInternal(SQLiteDatabase db) {
        List<CategoryItem> list = new ArrayList<>();
        try (Cursor c = db.query(TABLE_CATEGORIES, null, null, null, null, null,
                COL_CAT_SORT_ORDER + " ASC, " + COL_CAT_ID + " ASC")) {
            while (c.moveToNext()) list.add(parseCategory(c));
        }
        return list;
    }

    // Tìm danh mục theo mã code
    CategoryItem getCategoryByCode(String code) {
        if (code == null || code.trim().isEmpty()) return null;
        return getCategoryByCodeInternal(helper.getReadableDatabase(), CategoryItem.normalizeCode(code));
    }

    // Tìm danh mục theo mã đã chuẩn hóa trong db
    CategoryItem getCategoryByCodeInternal(SQLiteDatabase db, String normalizedCode) {
        try (Cursor c = db.query(TABLE_CATEGORIES, null, COL_CAT_CODE + " = ?",
                new String[]{normalizedCode}, null, null, null, "1")) {
            if (c.moveToFirst()) return parseCategory(c);
        }
        return null;
    }

    // Tìm danh mục theo id
    CategoryItem getCategoryById(long id) {
        if (id <= 0) return null;
        try (Cursor c = helper.getReadableDatabase().query(TABLE_CATEGORIES, null, COL_CAT_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null, "1")) {
            if (c.moveToFirst()) return parseCategory(c);
        }
        return null;
    }

    // Lấy id danh mục theo mã code
    long findCategoryIdByCode(SQLiteDatabase db, String code) {
        if (code == null || code.trim().isEmpty()) return -1;
        try (Cursor c = db.query(TABLE_CATEGORIES, new String[]{COL_CAT_ID}, COL_CAT_CODE + " = ?",
                new String[]{CategoryItem.normalizeCode(code)}, null, null, null, "1")) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        return -1;
    }

    // Thêm danh mục mới trong transaction
    long insertCategory(CategoryItem item) {
        if (item == null || item.getName().trim().isEmpty()) return -1;
        return helper.inTx(db -> insertCategoryInternal(db, item));
    }

    // Thực hiện chèn danh mục và sinh mã duy nhất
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

    // Tạo mã code duy nhất cho danh mục tùy chỉnh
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

    // Cập nhật thông tin danh mục
    int updateCategory(CategoryItem item) {
        if (item == null || item.getId() <= 0 || item.getName().trim().isEmpty()) return 0;
        ContentValues cv = new ContentValues();
        cv.put(COL_CAT_NAME, item.getName().trim());
        cv.put(COL_CAT_COLOR_HEX, item.getColorHex());
        cv.put(COL_CAT_ICON_KEY, item.getIconKey());
        return helper.getWritableDatabase().update(TABLE_CATEGORIES, cv, COL_CAT_ID + " = ?",
                new String[]{String.valueOf(item.getId())});
    }

    // Xóa danh mục tùy chỉnh và chuyển công việc sang danh mục đích
    boolean deleteCategory(long categoryId, long targetCategoryId) {
        if (categoryId <= 0) return false;
        return helper.inTx(db -> {
            String code;
            boolean isDefault;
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

    // Đếm tổng số công việc thuộc danh mục
    int getTaskCountForCategory(long categoryId) {
        if (categoryId <= 0) return 0;
        CategoryItem item = getCategoryById(categoryId);
        if (item == null) return 0;
        String sql = "SELECT COUNT(*) FROM " + TABLE_TASKS + " WHERE " + COL_TASK_CATEGORY_ID + " = ? OR " + COL_TASK_CATEGORY + " = ?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(categoryId), item.getCode()})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    // Đếm số công việc chưa lưu trữ theo từng mã danh mục
    Map<String, Integer> getCategoryTotalTaskCounts() {
        Map<String, Integer> counts = new HashMap<>();
        String sql = "SELECT " + COL_TASK_CATEGORY + ", COUNT(*) FROM " + TABLE_TASKS
                + " WHERE " + COL_TASK_ARCHIVED + " = 0 GROUP BY " + COL_TASK_CATEGORY;
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String code = c.getString(0);
                if (code != null) counts.put(CategoryItem.normalizeCode(code), c.getInt(1));
            }
        }
        return counts;
    }

    // Xác định danh mục phù hợp nhất cho công việc
    CategoryItem resolveCategoryForTask(SQLiteDatabase db, Task t) {
        if (t.getCategoryId() > 0) {
            try (Cursor c = db.query(TABLE_CATEGORIES, null, COL_CAT_ID + " = ?",
                    new String[]{String.valueOf(t.getCategoryId())}, null, null, null, "1")) {
                if (c.moveToFirst()) return parseCategory(c);
            }
        }
        CategoryItem byCode = getCategoryByCodeInternal(db, t.getCategoryCode());
        if (byCode != null) return byCode;
        return getCategoryByCodeInternal(db, Category.OTHERS.name());
    }

    // Chuyển dòng Cursor thành đối tượng CategoryItem
    static CategoryItem parseCategory(Cursor c) {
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
}
