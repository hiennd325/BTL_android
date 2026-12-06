package com.hiennd325.btl_android;

import android.app.Application;

import com.hiennd325.btl_android.util.AppPreferences;

public class TodoApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppPreferences.applySavedTheme(this);
    }
}
