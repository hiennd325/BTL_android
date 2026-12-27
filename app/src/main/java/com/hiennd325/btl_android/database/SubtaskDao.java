package com.hiennd325.btl_android.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.hiennd325.btl_android.model.Subtask;

import java.util.ArrayList;
import java.util.List;

import static com.hiennd325.btl_android.database.DatabaseHelper.*;

class SubtaskDao {

    private final DatabaseHelper helper;

    // Khởi tạo SubtaskDao với DatabaseHelper
    SubtaskDao(DatabaseHelper helper) {
        this.helper = helper;
    }

    // Thêm công việc con mới vào cơ sở dữ liệu
    long insertSubtask(Subtask subtask) {
        long id = helper.getWritableDatabase().insert(TABLE_SUBTASKS, null, subtaskCv(subtask));
        subtask.setId(id);
        return id;
    }

    // Cập nhật trạng thái hoàn thành của công việc con
    void updateSubtaskCompleted(long subtaskId, boolean isCompleted) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SUBTASK_COMPLETED, isCompleted ? 1 : 0);
        helper.getWritableDatabase().update(TABLE_SUBTASKS, cv, COL_SUBTASK_ID + " = ?",
                new String[]{String.valueOf(subtaskId)});
    }

    // Lấy danh sách công việc con của một công việc
    List<Subtask> getSubtasksForTask(long taskId) {
        return getSubtasksForTaskInternal(helper.getReadableDatabase(), taskId);
    }

    // Truy vấn danh sách công việc con từ kết nối db
    List<Subtask> getSubtasksForTaskInternal(SQLiteDatabase db, long taskId) {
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

    // Kiểm tra mọi công việc con đã hoàn thành hết chưa
    boolean areAllSubtasksCompleted(long taskId) {
        if (taskId <= 0) return false;
        String sql = "SELECT COUNT(*), COALESCE(SUM(CASE WHEN " + COL_SUBTASK_COMPLETED + " = 1 THEN 1 ELSE 0 END), 0) "
                + "FROM " + TABLE_SUBTASKS + " WHERE " + COL_SUBTASK_TASK_ID + " = ?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(taskId)})) {
            if (c.moveToFirst()) {
                int total = c.getInt(0);
                int done = c.getInt(1);
                return total > 0 && done == total;
            }
        }
        return false;
    }

    // Chèn hàng loạt công việc con cho một công việc cha
    void insertSubtasksForTask(SQLiteDatabase db, long taskId, List<Subtask> subtasks) {
        if (subtasks == null) return;
        for (Subtask s : subtasks) {
            s.setTaskId(taskId);
            s.setId(db.insert(TABLE_SUBTASKS, null, subtaskCv(s)));
        }
    }

    // Chuyển đối tượng Subtask thành ContentValues
    private static ContentValues subtaskCv(Subtask s) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SUBTASK_TASK_ID, s.getTaskId());
        cv.put(COL_SUBTASK_TITLE, s.getTitle());
        cv.put(COL_SUBTASK_COMPLETED, s.isCompleted() ? 1 : 0);
        return cv;
    }
}
