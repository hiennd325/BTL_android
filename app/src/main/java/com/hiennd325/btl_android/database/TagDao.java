package com.hiennd325.btl_android.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.TagItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static com.hiennd325.btl_android.database.DatabaseHelper.*;

class TagDao {

    private final DatabaseHelper helper;

    // Khởi tạo TagDao với DatabaseHelper
    TagDao(DatabaseHelper helper) {
        this.helper = helper;
    }

    // Đồng bộ thẻ từ cột chuỗi cũ sang bảng quan hệ
    void backfillTaskTags(SQLiteDatabase db) {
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

    // Lấy tất cả thẻ kèm số lượng công việc chưa lưu trữ
    List<TagItem> getAllTags() {
        List<TagItem> list = new ArrayList<>();
        String sql = "SELECT tg." + COL_TAG_ID + ", tg." + COL_TAG_NAME + ", tg." + COL_TAG_COLOR_HEX + ", "
                + "COUNT(CASE WHEN t." + COL_TASK_ARCHIVED + " = 0 THEN 1 END) AS task_count "
                + "FROM " + TABLE_TAGS + " tg "
                + "LEFT JOIN " + TABLE_TASK_TAGS + " tt ON tg." + COL_TAG_ID + " = tt." + COL_TT_TAG_ID + " "
                + "LEFT JOIN " + TABLE_TASKS + " t ON tt." + COL_TT_TASK_ID + " = t." + COL_TASK_ID + " "
                + "GROUP BY tg." + COL_TAG_ID + " "
                + "ORDER BY task_count DESC, LOWER(tg." + COL_TAG_NAME + ") ASC";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                list.add(new TagItem(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3)));
            }
        }
        return list;
    }

    // Thêm thẻ mới hoặc lấy id thẻ đã tồn tại
    long insertOrGetTag(String rawName, String colorHex) {
        String norm = normalizeTag(rawName);
        if (norm.isEmpty()) return -1;
        return helper.inTx(db -> insertOrGetTagInternal(db, norm, colorHex));
    }

    // Tìm hoặc thêm thẻ trong kết nối db hiện tại
    long insertOrGetTagInternal(SQLiteDatabase db, String normalizedName, String colorHex) {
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

    // Đổi tên thẻ và gộp nếu trùng thẻ khác
    boolean renameTag(long tagId, String newRawName) {
        String norm = normalizeTag(newRawName);
        if (tagId <= 0 || norm.isEmpty()) return false;
        return helper.inTx(db -> {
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

    // Xóa thẻ và cập nhật lại cache thẻ của công việc
    boolean deleteTag(long tagId) {
        if (tagId <= 0) return false;
        return helper.inTx(db -> {
            List<Long> affectedTaskIds = getTaskIdsForTagInternal(db, tagId);
            int deleted = db.delete(TABLE_TAGS, COL_TAG_ID + " = ?", new String[]{String.valueOf(tagId)});
            if (deleted > 0) {
                for (Long tid : affectedTaskIds) refreshTaskTagsCacheInternal(db, tid);
                return true;
            }
            return false;
        });
    }

    // Lấy danh sách id công việc đang gắn thẻ
    private List<Long> getTaskIdsForTagInternal(SQLiteDatabase db, long tagId) {
        List<Long> ids = new ArrayList<>();
        try (Cursor c = db.query(TABLE_TASK_TAGS, new String[]{COL_TT_TASK_ID},
                COL_TT_TAG_ID + " = ?", new String[]{String.valueOf(tagId)}, null, null, null)) {
            while (c.moveToNext()) ids.add(c.getLong(0));
        }
        return ids;
    }

    // Lấy tên các thẻ thuộc về một công việc
    List<String> getTagsForTaskInternal(SQLiteDatabase db, long taskId) {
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

    // Đồng bộ lại liên kết thẻ cho một công việc
    void syncTaskTagsInternal(SQLiteDatabase db, long taskId, List<String> tags) {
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

    // Cập nhật lại chuỗi thẻ cache trên bảng công việc
    private void refreshTaskTagsCacheInternal(SQLiteDatabase db, long taskId) {
        List<String> currentTags = getTagsForTaskInternal(db, taskId);
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_TAGS, serializeTags(currentTags));
        db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
    }

    // Chuẩn hóa tên thẻ và bỏ ký tự # ở đầu
    static String normalizeTag(String raw) {
        if (raw == null) return "";
        String norm = raw.trim();
        while (norm.startsWith("#")) norm = norm.substring(1).trim();
        return norm;
    }

    // Ghép danh sách thẻ thành chuỗi phân tách bằng dấu phẩy
    static String serializeTags(List<String> tags) {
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

    // Tách chuỗi thẻ thành danh sách đã loại trùng
    static List<String> parseTags(String raw) {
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
}
