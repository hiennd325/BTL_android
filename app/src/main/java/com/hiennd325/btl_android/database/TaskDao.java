package com.hiennd325.btl_android.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.hiennd325.btl_android.database.DatabaseHelper.*;

class TaskDao {

    private static final String SELECT_TASK_WITH_CAT =
            "SELECT t.*, c." + COL_CAT_NAME + " AS joined_cat_name, "
                    + "c." + COL_CAT_COLOR_HEX + " AS joined_cat_color, "
                    + "c." + COL_CAT_CODE + " AS joined_cat_code "
                    + "FROM " + TABLE_TASKS + " t "
                    + "LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_TASK_CATEGORY_ID + " = c." + COL_CAT_ID + " ";

    private final DatabaseHelper helper;
    private final CategoryDao categoryDao;
    private final TagDao tagDao;
    private final SubtaskDao subtaskDao;

    // Khởi tạo TaskDao với các DAO phụ thuộc
    TaskDao(DatabaseHelper helper, CategoryDao categoryDao, TagDao tagDao, SubtaskDao subtaskDao) {
        this.helper = helper;
        this.categoryDao = categoryDao;
        this.tagDao = tagDao;
        this.subtaskDao = subtaskDao;
    }

    // Chuyển đối tượng Task thành ContentValues để ghi db
    private ContentValues taskCv(SQLiteDatabase db, Task t) {
        CategoryItem resolvedCat = categoryDao.resolveCategoryForTask(db, t);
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
        cv.put(COL_TASK_TAGS, TagDao.serializeTags(t.getTags()));
        cv.put(COL_TASK_ARCHIVED, t.isArchived() ? 1 : 0);
        return cv;
    }

    // Chèn công việc cùng công việc con và thẻ trong db
    private long insertTaskInternal(SQLiteDatabase db, Task task) {
        long id = db.insert(TABLE_TASKS, null, taskCv(db, task));
        task.setId(id);
        subtaskDao.insertSubtasksForTask(db, id, task.getSubtasks());
        tagDao.syncTaskTagsInternal(db, id, task.getTags());
        return id;
    }

    // Thêm công việc mới trong transaction
    long insertTask(Task task) {
        return helper.inTx(db -> insertTaskInternal(db, task));
    }

    // Cập nhật công việc, công việc con và thẻ liên quan
    int updateTask(Task task) {
        return helper.inTx(db -> {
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
                subtaskDao.insertSubtasksForTask(db, task.getId(), task.getSubtasks());
                tagDao.syncTaskTagsInternal(db, task.getId(), task.getTags());
            }
            return rows;
        });
    }

    // Cập nhật trạng thái hoàn thành của công việc
    void updateTaskCompleted(long taskId, boolean isCompleted) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_COMPLETED, isCompleted ? 1 : 0);
        helper.getWritableDatabase().update(TABLE_TASKS, cv, COL_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)});
    }

    // Dời một công việc sang ngày mới
    Task rescheduleTaskToDate(long taskId, String newDate) {
        if (taskId <= 0 || newDate == null || newDate.trim().isEmpty()) return null;
        List<Task> res = rescheduleTasksToDates(Collections.singletonMap(taskId, newDate));
        return res.isEmpty() ? null : res.get(0);
    }

    // Dời danh sách công việc sang cùng một ngày mới
    List<Task> rescheduleTasksToDate(List<Long> taskIds, String newDate) {
        if (taskIds == null || taskIds.isEmpty() || newDate == null || newDate.trim().isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, String> map = new HashMap<>();
        for (Long id : taskIds) if (id != null && id > 0) map.put(id, newDate);
        return rescheduleTasksToDates(map);
    }

    // Dời nhiều công việc sang các ngày đích tương ứng
    List<Task> rescheduleTasksToDates(Map<Long, String> taskDates) {
        if (taskDates == null || taskDates.isEmpty()) return new ArrayList<>();
        return helper.inTx(db -> {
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

    // Cập nhật trạng thái lưu trữ của công việc
    void setTaskArchived(long taskId, boolean archived) {
        if (taskId <= 0) return;
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_ARCHIVED, archived ? 1 : 0);
        helper.getWritableDatabase().update(TABLE_TASKS, cv, COL_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)});
    }

    // Lấy danh sách công việc đã lưu trữ theo từ khóa
    List<Task> getArchivedTasks(String searchQuery) {
        return queryTasks(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 1 ORDER BY t."
                + COL_TASK_DATE + " DESC, t." + COL_TASK_ID + " DESC", null, normalizeSearch(searchQuery), true);
    }

    // Xóa công việc và gỡ tham chiếu lặp lại trỏ tới nó
    int deleteTask(long taskId) {
        return helper.inTx(db -> {
            ContentValues clearNext = new ContentValues();
            clearNext.put(COL_TASK_NEXT_OCCURRENCE_ID, 0);
            db.update(TABLE_TASKS, clearNext, COL_TASK_NEXT_OCCURRENCE_ID + " = ?",
                    new String[]{String.valueOf(taskId)});
            return db.delete(TABLE_TASKS, COL_TASK_ID + " = ?", new String[]{String.valueOf(taskId)});
        });
    }

    // Lấy công việc theo id
    Task getTaskById(long id) {
        return getTaskByIdInternal(helper.getReadableDatabase(), id);
    }

    // Truy vấn công việc kèm danh sách công việc con theo id
    private Task getTaskByIdInternal(SQLiteDatabase db, long id) {
        try (Cursor c = db.rawQuery(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ID + " = ? LIMIT 1",
                new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) {
                Task t = parseTask(db, c);
                t.setSubtasks(subtaskDao.getSubtasksForTaskInternal(db, t.getId()));
                return t;
            }
        }
        return null;
    }

    // Lấy danh sách công việc theo các bộ lọc và sắp xếp
    List<Task> getTasks(String dateFilter, String categoryCodeFilter, String searchQuery,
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
        String normTag = TagDao.normalizeTag(tagFilter);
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

    // Lấy danh sách công việc quá hạn chưa hoàn thành
    List<Task> getOverdueTasks(String todayDate, String minDateOrNull, String categoryCodeFilter,
                               String searchQuery, Priority priorityFilter, String tagFilter) {
        if (todayDate == null || todayDate.trim().isEmpty()) return new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_TASK_WITH_CAT
                + "WHERE t." + COL_TASK_ARCHIVED + " = 0 AND t." + COL_TASK_COMPLETED + " = 0 AND t." + COL_TASK_DATE
                + " IS NOT NULL AND t." + COL_TASK_DATE + " != '' AND t." + COL_TASK_DATE + " < ?");
        List<String> args = new ArrayList<>();
        args.add(todayDate.trim());
        if (minDateOrNull != null && !minDateOrNull.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_DATE + " >= ?");
            args.add(minDateOrNull.trim());
        }
        if (categoryCodeFilter != null && !categoryCodeFilter.trim().isEmpty()) {
            sql.append(" AND t." + COL_TASK_CATEGORY + " = ?");
            args.add(CategoryItem.normalizeCode(categoryCodeFilter));
        }
        if (priorityFilter != null) {
            sql.append(" AND t." + COL_TASK_PRIORITY + " = ?");
            args.add(String.valueOf(priorityFilter.getLevel()));
        }
        String normTag = TagDao.normalizeTag(tagFilter);
        if (!normTag.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM " + TABLE_TASK_TAGS + " tt INNER JOIN " + TABLE_TAGS
                    + " tg ON tt." + COL_TT_TAG_ID + " = tg." + COL_TAG_ID + " WHERE tt." + COL_TT_TASK_ID
                    + " = t." + COL_TASK_ID + " AND tg." + COL_TAG_NAME + " = ? COLLATE NOCASE)");
            args.add(normTag);
        }
        sql.append(" ORDER BY t." + COL_TASK_DATE + " ASC, t." + COL_TASK_PRIORITY + " DESC, t." + COL_TASK_ID + " ASC");
        return queryTasks(sql.toString(), args.toArray(new String[0]), normalizeSearch(searchQuery), true);
    }

    // Lấy các công việc đã đặt giờ trong một ngày
    List<Task> getScheduledTasksForDate(String date) {
        if (date == null || date.trim().isEmpty()) return new ArrayList<>();
        return queryTasks(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 0 AND t." + COL_TASK_DATE
                        + " = ? AND t." + COL_TASK_START_HOUR + " >= 0 ORDER BY t." + COL_TASK_START_HOUR + " ASC, t."
                        + COL_TASK_START_MINUTE + " ASC",
                new String[]{date.trim()}, null, false);
    }

    // Lấy các công việc chưa xong có giờ từ ngày chỉ định
    List<Task> getUnfinishedScheduledTasks(String fromDate) {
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

    // Tìm các công việc bị trùng khung giờ trong ngày
    List<Task> findConflictingTasks(String date, int startHour, int startMinute,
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

    // Lấy công việc sắp tới hoặc kết quả tìm kiếm nâng cao
    List<Task> getUpcomingOrSearchTasks(String todayDate, String maxDateOrNull,
                                        UpcomingMode mode, String searchQuery,
                                        String categoryCodeFilter, Priority priorityFilter,
                                        String tagFilter, boolean hideCompleted,
                                        boolean completedOnly, boolean includePast,
                                        String minDateOrNull, SortOrder sortOrder) {
        String normalizedSearch = normalizeSearch(searchQuery);
        UpcomingMode safeMode = mode != null ? mode : UpcomingMode.ALL;
        StringBuilder sql = new StringBuilder(SELECT_TASK_WITH_CAT + "WHERE t." + COL_TASK_ARCHIVED + " = 0");
        List<String> args = new ArrayList<>();

        if (normalizedSearch == null) {
            if (safeMode == UpcomingMode.NO_DATE) {
                sql.append(" AND (t." + COL_TASK_DATE + " IS NULL OR t." + COL_TASK_DATE + " = '')");
            } else if (includePast) {
                boolean hasMinRange = minDateOrNull != null && !minDateOrNull.trim().isEmpty();
                boolean hasMaxRange = maxDateOrNull != null && !maxDateOrNull.trim().isEmpty();
                if (hasMinRange || hasMaxRange) {
                    sql.append(" AND t." + COL_TASK_DATE + " IS NOT NULL AND t." + COL_TASK_DATE + " != ''");
                    if (hasMinRange) {
                        sql.append(" AND t." + COL_TASK_DATE + " >= ?");
                        args.add(minDateOrNull.trim());
                    }
                    if (hasMaxRange) {
                        sql.append(" AND t." + COL_TASK_DATE + " <= ?");
                        args.add(maxDateOrNull.trim());
                    }
                }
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
        String normTag = TagDao.normalizeTag(tagFilter);
        if (!normTag.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM " + TABLE_TASK_TAGS + " tt INNER JOIN " + TABLE_TAGS
                    + " tg ON tt." + COL_TT_TAG_ID + " = tg." + COL_TAG_ID + " WHERE tt." + COL_TT_TASK_ID
                    + " = t." + COL_TASK_ID + " AND tg." + COL_TAG_NAME + " = ? COLLATE NOCASE)");
            args.add(normTag);
        }
        if (completedOnly) {
            sql.append(" AND t." + COL_TASK_COMPLETED + " = 1");
        } else if (hideCompleted) {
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

    // Lấy toàn bộ công việc không phân biệt trạng thái
    List<Task> getAllTasks() {
        return queryTasks(SELECT_TASK_WITH_CAT + "ORDER BY t." + COL_TASK_DATE + " ASC, t." + COL_TASK_ID + " ASC",
                null, null, true);
    }

    // Nhập danh mục, thẻ và công việc từ bản sao lưu
    int importBackupData(List<CategoryItem> categories, List<TagItem> tags,
                         List<Task> tasks, boolean replaceExisting) {
        if (tasks == null && categories == null && tags == null) return 0;
        return helper.inTx(db -> {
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
                    CategoryItem existing = categoryDao.getCategoryByCodeInternal(db, cat.getCode());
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
                    tagDao.insertOrGetTagInternal(db, TagDao.normalizeTag(tg.getName()), tg.getColorHex());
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

    // Kiểm tra công việc trùng tiêu đề, ngày và giờ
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

    // Tạo lần lặp tiếp theo cho công việc định kỳ
    Task createNextOccurrenceIfRecurring(Task completedTask, String todayDate) {
        if (completedTask == null || completedTask.getRepeatRule() == RepeatRule.NONE) return null;
        String nextDate = DateUtils.getNextRepeatDateFromToday(
                completedTask.getDate(), completedTask.getRepeatRule(), todayDate);
        return helper.inTx(db -> {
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
                srcSubs = subtaskDao.getSubtasksForTaskInternal(db, srcId);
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

    // Hoàn tác lần lặp tiếp theo nếu chưa hoàn thành
    long revertNextOccurrenceIfUncompleted(long srcTaskId) {
        if (srcTaskId <= 0) return -1;
        return helper.inTx(db -> {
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

    // Liên kết id lần lặp tiếp theo vào công việc gốc
    private void linkNextOccurrence(SQLiteDatabase db, long srcId, long nextId) {
        if (srcId <= 0) return;
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_NEXT_OCCURRENCE_ID, nextId);
        db.update(TABLE_TASKS, cv, COL_TASK_ID + " = ?", new String[]{String.valueOf(srcId)});
    }

    // Khởi tạo dữ liệu mẫu nếu bảng công việc trống
    void seedSampleDataIfEmpty(String currentDate) {
        if (currentDate == null || currentDate.trim().isEmpty()) return;
        helper.inTx(db -> {
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_TASKS, null)) {
                if (c.moveToFirst() && c.getInt(0) > 0) return null;
            }
            String minus3 = StatsDao.offsetDbDate(currentDate, -3);
            String minus2 = StatsDao.offsetDbDate(currentDate, -2);
            String yesterday = StatsDao.offsetDbDate(currentDate, -1);
            String tomorrow = StatsDao.offsetDbDate(currentDate, 1);
            String plus2 = StatsDao.offsetDbDate(currentDate, 2);
            String plus4 = StatsDao.offsetDbDate(currentDate, 4);

            Task[] seeds = {
                    makeSeed("Thiết kế cơ sở dữ liệu SQLite", Category.WORK, minus3, 9, 0, 90, true,
                            Priority.HIGH, RepeatRule.NONE, "Chuẩn hóa bảng danh mục và nhãn",
                            Arrays.asList("đồ-án", "code"), null),
                    makeSeed("Chạy bộ buổi sáng 3km", Category.HEALTH, minus2, 6, 30, 45, true,
                            Priority.LOW, RepeatRule.DAILY, null, Arrays.asList("chạy-bộ", "sức-khỏe"), null),
                    makeSeed("Kiểm thử giao diện chế độ tối", Category.WORK, minus2, 15, 0, 60, true,
                            Priority.MEDIUM, RepeatRule.NONE, "Kiểm tra tương phản màu và các thẻ thống kê",
                            Arrays.asList("android", "đồ-án"), null),
                    makeSeed("Đóng gói và kiểm thử APK", Category.WORK, yesterday, 16, 0, 60, true,
                            Priority.HIGH, RepeatRule.NONE, "Chạy thử trên máy thật qua ADB",
                            Arrays.asList("đồ-án", "android"), null),
                    makeSeed("Đọc 20 trang sách", Category.MENTAL_HEALTH, yesterday, 21, 0, 30, true,
                            Priority.NONE, RepeatRule.DAILY, null, Collections.singletonList("đọc-sách"), null),
                    makeSeed("Gửi slide thuyết trình bản cuối", Category.WORK, yesterday, -1, 0, 60, false,
                            Priority.HIGH, RepeatRule.NONE, "Gửi bản PDF cho giảng viên và nhóm",
                            Arrays.asList("bảo-vệ", "gấp"), null),
                    makeSeed("Uống đủ 2 lít nước", Category.HEALTH, currentDate, 7, 0, 30, true,
                            Priority.LOW, RepeatRule.DAILY, null, Collections.singletonList("sức-khỏe"), null),
                    makeSeed("Họp tổng duyệt nhóm trước giờ G", Category.WORK, currentDate, 8, 0, 45, true,
                            Priority.HIGH, RepeatRule.NONE, "Chốt kịch bản demo và phân công trình bày",
                            Arrays.asList("đồ-án", "nhóm"), null),
                    makeSeed("Demo & Thuyết trình Bài tập lớn Android", Category.WORK, currentDate, 9, 0, 90, false,
                            Priority.HIGH, RepeatRule.NONE, "Kiểm tra máy chiếu, cáp và APK cài sẵn trên máy",
                            Arrays.asList("bảo-vệ", "đồ-án"),
                            Arrays.asList(
                                    new Subtask(-1, -1, "Kiểm tra dữ liệu mẫu trên thiết bị thật", true),
                                    new Subtask(-1, -1, "Trình bày Lịch, Nhắc nhở và Thống kê", false),
                                    new Subtask(-1, -1, "Hỏi đáp cùng giảng viên", false))),
                    makeSeed("Hoàn thiện báo cáo tổng kết", Category.WORK, currentDate, 14, 30, 90, false,
                            Priority.MEDIUM, RepeatRule.NONE, "Bổ sung ảnh chụp màn hình bản cuối",
                            Arrays.asList("báo-cáo", "đồ-án"), null),
                    makeSeed("Thiền thư giãn 15 phút", Category.MENTAL_HEALTH, currentDate, 19, 30, 15, false,
                            Priority.NONE, RepeatRule.DAILY, null, Collections.singletonList("thư-giãn"), null),
                    makeSeed("Tập giãn cơ cổ vai gáy", Category.HEALTH, currentDate, -1, 0, 30, false,
                            Priority.MEDIUM, RepeatRule.DAILY, null, Collections.singletonList("sức-khỏe"), null),
                    makeSeed("Viết nhật ký sau buổi bảo vệ", Category.MENTAL_HEALTH, currentDate, -1, 0, 30, false,
                            Priority.NONE, RepeatRule.NONE, null, null,
                            Arrays.asList(
                                    new Subtask("Ghi lại góp ý của giảng viên"),
                                    new Subtask("Tổng kết bài học kinh nghiệm"))),
                    makeSeed("Dọn dẹp góc học tập", Category.OTHERS, currentDate, -1, 0, 30, true,
                            Priority.LOW, RepeatRule.NONE, null, null, null),
                    makeSeed("Mua đồ dùng cá nhân", Category.OTHERS, currentDate, -1, 0, 60, false,
                            Priority.NONE, RepeatRule.NONE, "Sổ tay, bút bi, kẹp tài liệu", null, null),
                    makeSeed("Khám sức khỏe định kỳ", Category.HEALTH, tomorrow, 8, 30, 90, false,
                            Priority.HIGH, RepeatRule.NONE, "Mang theo thẻ BHYT", Collections.singletonList("sức-khỏe"), null),
                    makeSeed("Nộp bản báo cáo hoàn chỉnh", Category.WORK, plus2, 10, 0, 60, false,
                            Priority.HIGH, RepeatRule.NONE, "Cập nhật theo góp ý sau buổi demo",
                            Arrays.asList("báo-cáo", "đồ-án"), null),
                    makeSeed("Gặp gỡ nhóm ăn mừng", Category.MENTAL_HEALTH, plus4, 18, 30, 120, false,
                            Priority.LOW, RepeatRule.NONE, null, Collections.singletonList("cuối-tuần"), null),
                    makeSeed("Thanh toán hóa đơn điện nước", Category.OTHERS, plus4, -1, 0, 60, false,
                            Priority.MEDIUM, RepeatRule.MONTHLY, null, Collections.singletonList("sinh-hoạt"), null),
                    makeSeed("Tìm hiểu Jetpack Compose cho phiên bản v2", Category.WORK, null, -1, 0, 60, false,
                            Priority.LOW, RepeatRule.NONE, "Lên ý tưởng nâng cấp giao diện sau môn học",
                            Arrays.asList("ý-tưởng", "android"), null)
            };
            for (Task t : seeds) insertTaskInternal(db, t);
            return null;
        });
    }

    // Tạo nhanh một đối tượng Task cho dữ liệu mẫu
    private static Task makeSeed(String title, Category category, String date, int startHour, int startMinute,
                                 int durationMinutes, boolean completed, Priority priority, RepeatRule repeat,
                                 String notes, List<String> tags, List<Subtask> subtasks) {
        Task t = new Task(-1, title, category, date, startHour, 1, completed);
        if (startHour >= 0) t.setStartMinute(startMinute);
        t.setDurationMinutes(durationMinutes);
        t.setPriority(priority);
        t.setRepeatRule(repeat);
        if (notes != null) t.setNotes(notes);
        if (tags != null) t.setTags(tags);
        if (subtasks != null) t.setSubtasks(subtasks);
        return t;
    }

    // Chuẩn hóa từ khóa tìm kiếm bỏ dấu tiếng Việt
    private static String normalizeSearch(String q) {
        if (q == null) return null;
        String t = DateUtils.normalizeForSearch(q);
        return t.isEmpty() ? null : t;
    }

    // Kiểm tra công việc có khớp từ khóa tìm kiếm không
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

    // Chạy truy vấn SQL và lọc theo từ khóa tìm kiếm
    private List<Task> queryTasks(String sql, String[] args, String normalizedSearch, boolean withSubtasks) {
        List<Task> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                Task t = parseTask(db, c);
                if (!matchesSearch(t, normalizedSearch)) continue;
                if (withSubtasks) t.setSubtasks(subtaskDao.getSubtasksForTaskInternal(db, t.getId()));
                list.add(t);
            }
        }
        return list;
    }

    // Chuyển dòng Cursor thành đối tượng Task đầy đủ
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

        List<String> relTags = tagDao.getTagsForTaskInternal(db, task.getId());
        if (!relTags.isEmpty()) {
            task.setTags(relTags);
        } else {
            int tagsIdx = c.getColumnIndex(COL_TASK_TAGS);
            if (tagsIdx != -1) task.setTags(TagDao.parseTags(c.getString(tagsIdx)));
        }

        int archIdx = c.getColumnIndex(COL_TASK_ARCHIVED);
        if (archIdx != -1) task.setArchived(c.getInt(archIdx) == 1);
        return task;
    }
}
