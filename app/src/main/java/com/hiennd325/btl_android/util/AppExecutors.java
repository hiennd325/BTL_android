package com.hiennd325.btl_android.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AppExecutors {

    private static AppExecutors instance;

    private final Executor diskIO;
    private final Executor mainThread;

    // Khởi tạo executor nền và luồng giao diện chính
    private AppExecutors(Executor diskIO, Executor mainThread) {
        this.diskIO = diskIO;
        this.mainThread = mainThread;
    }

    // Lấy instance singleton của AppExecutors
    public static synchronized AppExecutors getInstance() {
        if (instance == null) {
            instance = new AppExecutors(
                    Executors.newSingleThreadExecutor(),
                    new MainThreadExecutor()
            );
        }
        return instance;
    }

    // Lấy executor chạy tác vụ đọc ghi ổ đĩa
    public Executor diskIO() {
        return diskIO;
    }

    // Lấy executor chạy tác vụ trên luồng UI chính
    public Executor mainThread() {
        return mainThread;
    }

    private static class MainThreadExecutor implements Executor {
        private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

        // Đẩy tác vụ lên luồng chính thông qua Handler
        @Override
        public void execute(Runnable command) {
            mainThreadHandler.post(command);
        }
    }
}
