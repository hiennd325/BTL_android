package com.hiennd325.btl_android.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.ReminderScheduler;

public class BootReceiver extends BroadcastReceiver {

    // Đặt lại toàn bộ nhắc nhở sau khi khởi động lại máy
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }

        final Context appContext = context.getApplicationContext();
        final PendingResult pendingResult = goAsync();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                ReminderScheduler.rescheduleAllReminders(appContext);
            } finally {
                if (pendingResult != null) {
                    pendingResult.finish();
                }
            }
        });
    }
}
