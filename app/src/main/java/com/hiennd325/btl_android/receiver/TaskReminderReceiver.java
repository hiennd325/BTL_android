package com.hiennd325.btl_android.receiver;

import android.Manifest;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.ui.MainActivity;
import com.hiennd325.btl_android.ui.TaskDetailActivity;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.ReminderScheduler;

public class TaskReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        long taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1);
        String title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE);
        if (title == null || title.trim().isEmpty()) {
            title = context.getString(R.string.app_name);
        }

        int notificationId = taskId > 0 ? (int) taskId : (int) System.currentTimeMillis();
        if (ReminderScheduler.ACTION_SNOOZE_REMINDER.equals(intent.getAction())
                || intent.getAction() != null && intent.getAction().startsWith(ReminderScheduler.ACTION_SNOOZE_REMINDER)) {
            int snoozeMinutes = intent.getIntExtra(
                    ReminderScheduler.EXTRA_LEAD_MINUTES,
                    ReminderScheduler.DEFAULT_SNOOZE_MINUTES
            );
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.cancel(notificationId);
            }
            ReminderScheduler.scheduleSnooze(context, taskId, title, snoozeMinutes);
            return;
        }

        boolean isSnooze = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_SNOOZE, false);
        if (!isSnooze && AppPreferences.isQuietHoursEnabled(context)) {
            long now = System.currentTimeMillis();
            long adjusted = ReminderScheduler.adjustForQuietHours(context, now);
            if (adjusted > now) {
                ReminderScheduler.scheduleSnooze(context, taskId, title, 0);
                return;
            }
        }

        int leadMinutes = intent.getIntExtra(
                ReminderScheduler.EXTRA_LEAD_MINUTES,
                AppPreferences.getReminderLeadMinutes(context)
        );
        String bodyText = leadMinutes <= 0
                ? context.getString(R.string.reminder_notification_text_now)
                : context.getResources().getQuantityString(R.plurals.reminder_notification_minutes, leadMinutes, leadMinutes);

        ReminderScheduler.createNotificationChannel(context);

        Intent openIntent;
        if (taskId > 0) {
            openIntent = new Intent(context, TaskDetailActivity.class);
            openIntent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, taskId);
        } else {
            openIntent = new Intent(context, MainActivity.class);
        }
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_today)
                .setContentTitle(title)
                .setContentText(bodyText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        if (taskId > 0) {
            PendingIntent snoozeActionIntent = ReminderScheduler.buildSnoozeActionPendingIntent(
                    context,
                    taskId,
                    title,
                    ReminderScheduler.DEFAULT_SNOOZE_MINUTES
            );
            builder.addAction(0, context.getString(R.string.snooze_10_min), snoozeActionIntent);
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notificationId, builder.build());
        }
    }
}
