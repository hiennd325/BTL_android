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
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.ui.MainActivity;
import com.hiennd325.btl_android.ui.TaskDetailActivity;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.ReminderScheduler;

public class TaskReminderReceiver extends BroadcastReceiver {

    // Nhận broadcast nhắc nhở và xử lý hành động từ thông báo
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        long taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1);
        String title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE);
        if (title == null || title.trim().isEmpty()) {
            title = context.getString(R.string.app_name);
        }

        int notificationId = taskId > 0 ? (int) taskId : (int) System.currentTimeMillis();
        String action = intent.getAction();
        if (action != null && action.startsWith(ReminderScheduler.ACTION_COMPLETE_REMINDER)) {
            handleCompleteAction(context, taskId, notificationId);
            return;
        }
        if (action != null && action.startsWith(ReminderScheduler.ACTION_SNOOZE_REMINDER)) {
            handleSnoozeAction(context, intent, taskId, title, notificationId);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        int leadMinutes = intent.getIntExtra(
                ReminderScheduler.EXTRA_LEAD_MINUTES,
                AppPreferences.getReminderLeadMinutes(context)
        );
        boolean isSnooze = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_SNOOZE, false);

        if (taskId <= 0) {
            if (!isSnooze && AppPreferences.isQuietHoursEnabled(context)) {
                long now = System.currentTimeMillis();
                if (ReminderScheduler.adjustForQuietHours(context, now) > now) {
                    ReminderScheduler.scheduleDeferredForQuietHours(context, taskId, title, leadMinutes);
                    return;
                }
            }
            showNotification(context, taskId, notificationId, title, leadMinutes);
            return;
        }

        Context appCtx = context.getApplicationContext();
        String finalTitle = title;
        PendingResult pendingResult = goAsync();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                Task task = DatabaseHelper.getInstance(appCtx).getTaskById(taskId);
                if (task == null || task.isCompleted() || task.isArchived()
                        || task.getReminderLeadMinutes() == Task.REMINDER_DISABLED) {
                    ReminderScheduler.cancelReminder(appCtx, taskId);
                    return;
                }
                if (!isSnooze && AppPreferences.isQuietHoursEnabled(appCtx)) {
                    long now = System.currentTimeMillis();
                    long deferred = ReminderScheduler.adjustForQuietHours(appCtx, now);
                    if (deferred > now) {
                        java.util.Date parsed = com.hiennd325.btl_android.util.DateUtils.parseDbDate(task.getDate());
                        long taskEndMillis = 0L;
                        if (parsed != null && task.hasSchedule()) {
                            java.util.Calendar cal = java.util.Calendar.getInstance();
                            cal.setTime(parsed);
                            cal.set(java.util.Calendar.HOUR_OF_DAY, task.getStartHour());
                            cal.set(java.util.Calendar.MINUTE, task.getStartMinute());
                            cal.set(java.util.Calendar.SECOND, 0);
                            cal.set(java.util.Calendar.MILLISECOND, 0);
                            taskEndMillis = cal.getTimeInMillis() + (task.getDurationMinutes() * 60_000L);
                        }
                        if (!ReminderScheduler.isStaleAfterQuietHours(deferred, taskEndMillis)) {
                            ReminderScheduler.scheduleDeferredForQuietHours(appCtx, taskId, task.getTitle(), leadMinutes);
                        }
                        return;
                    }
                }
                String displayTitle = (task.getTitle() != null && !task.getTitle().trim().isEmpty())
                        ? task.getTitle().trim()
                        : finalTitle;
                showNotification(appCtx, taskId, notificationId, displayTitle, leadMinutes);
            } finally {
                if (pendingResult != null) pendingResult.finish();
            }
        });
    }

    // Hủy thông báo theo id
    private void cancelNotification(Context context, int notificationId) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(notificationId);
        }
    }

    // Đánh dấu hoàn thành công việc từ nút trên thông báo
    private void handleCompleteAction(Context context, long taskId, int notificationId) {
        cancelNotification(context, notificationId);
        if (taskId <= 0) {
            return;
        }
        Context appCtx = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                DatabaseHelper dbHelper = DatabaseHelper.getInstance(appCtx);
                Task task = dbHelper.getTaskById(taskId);
                if (task == null || task.isCompleted() || task.isArchived()) {
                    ReminderScheduler.cancelReminder(appCtx, taskId);
                    return;
                }
                dbHelper.updateTaskCompleted(taskId, true);
                ReminderScheduler.cancelReminder(appCtx, taskId);
                if (task.getRepeatRule() != RepeatRule.NONE) {
                    Task next = dbHelper.createNextOccurrenceIfRecurring(task);
                    if (next != null) {
                        ReminderScheduler.scheduleReminder(appCtx, next);
                    }
                }
                appCtx.sendBroadcast(new Intent(ReminderScheduler.ACTION_TASK_STATE_CHANGED)
                        .setPackage(appCtx.getPackageName()));
            } finally {
                if (pendingResult != null) pendingResult.finish();
            }
        });
    }

    // Hoãn nhắc nhở theo số phút người dùng chọn
    private void handleSnoozeAction(Context context, Intent intent, long taskId, String title, int notificationId) {
        int snoozeMinutes = intent.getIntExtra(
                ReminderScheduler.EXTRA_LEAD_MINUTES,
                ReminderScheduler.DEFAULT_SNOOZE_MINUTES
        );
        cancelNotification(context, notificationId);
        ReminderScheduler.scheduleSnooze(context, taskId, title, snoozeMinutes);
    }

    // Tạo và hiển thị thông báo nhắc nhở công việc
    private void showNotification(Context context, long taskId, int notificationId, String title, int leadMinutes) {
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
            PendingIntent snooze10Intent = ReminderScheduler.buildSnoozeActionPendingIntent(
                    context,
                    taskId,
                    title,
                    ReminderScheduler.DEFAULT_SNOOZE_MINUTES
            );
            builder.addAction(0, context.getString(R.string.snooze_10_min), snooze10Intent);

            PendingIntent snooze30Intent = ReminderScheduler.buildSnoozeActionPendingIntent(
                    context,
                    taskId,
                    title,
                    ReminderScheduler.LONG_SNOOZE_MINUTES
            );
            builder.addAction(0, context.getString(R.string.snooze_30_min), snooze30Intent);

            PendingIntent completeActionIntent = ReminderScheduler.buildCompleteActionPendingIntent(
                    context,
                    taskId,
                    title
            );
            builder.addAction(0, context.getString(R.string.mark_done), completeActionIntent);
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notificationId, builder.build());
        }
    }
}
