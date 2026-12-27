package com.hiennd325.btl_android;

import android.app.Application;

import com.hiennd325.btl_android.util.AppPreferences;

public class TodoApplication extends Application {

    // Áp dụng giao diện đã lưu khi khởi tạo ứng dụng
    @Override
    public void onCreate() {
        super.onCreate();
        AppPreferences.applySavedTheme(this);
    }
}
