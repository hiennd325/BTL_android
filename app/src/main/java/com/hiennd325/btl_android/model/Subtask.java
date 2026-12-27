package com.hiennd325.btl_android.model;

import java.io.Serializable;

public class Subtask implements Serializable {
    private long id;
    private long taskId;
    private String title;
    private boolean isCompleted;

    // Khởi tạo công việc con rỗng
    public Subtask() {}

    // Khởi tạo công việc con đầy đủ thông tin
    public Subtask(long id, long taskId, String title, boolean isCompleted) {
        this.id = id;
        this.taskId = taskId;
        this.title = title;
        this.isCompleted = isCompleted;
    }

    // Khởi tạo công việc con mới từ tiêu đề
    public Subtask(String title) {
        this(-1, -1, title, false);
    }

    // Lấy id công việc con
    public long getId() { return id; }
    // Gán id công việc con
    public void setId(long id) { this.id = id; }

    // Lấy id công việc cha
    public long getTaskId() { return taskId; }
    // Gán id công việc cha
    public void setTaskId(long taskId) { this.taskId = taskId; }

    // Lấy tiêu đề công việc con
    public String getTitle() { return title; }
    // Gán tiêu đề công việc con
    public void setTitle(String title) { this.title = title; }

    // Kiểm tra trạng thái hoàn thành
    public boolean isCompleted() { return isCompleted; }
    // Cập nhật trạng thái hoàn thành
    public void setCompleted(boolean completed) { isCompleted = completed; }
}
