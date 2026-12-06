package com.hiennd325.btl_android.util;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.receiver.TaskReminderReceiver;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

public final class ReminderScheduler {

    public static final String CHANNEL_ID = "task_reminders";
    public static final String EXTRA_TASK_ID = "extra_task_id";
    public static final String EXTRA_TASK_TITLE = "extra_task_title";
    public static final String EXTRA_LEAD_MINUTES = "extra_lead_minutes";

    private ReminderScheduler() {
    }

    public static void createNotificationChannel(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        Context appContext = context.getApplicationContext();
        NotificationManager manager = appContext.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(appContext.getString(R.string.reminder_channel_desc));
        manager.createNotificationChannel(channel);
    }

    public static void scheduleReminder(Context context, Task task) {
        if (context == null || task == null || task.getId() <= 0) {
            return;
        }
        if (task.isCompleted() || task.getStartHour() < 0) {
            cancelReminder(context, task.getId());
            return;
        }

        Date date = DateUtils.parseDbDate(task.getDate());
        if (date == null) {
            cancelReminder(context, task.getId());
            return;
        }

        Context appContext = context.getApplicationContext();
        int leadMinutes = AppPreferences.getReminderLeadMinutes(appContext);

        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, task.getStartHour());
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.MINUTE, -leadMinutes);

        long triggerAtMillis = cal.getTimeInMillis();
        if (triggerAtMillis <= System.currentTimeMillis()) {
            cancelReminder(appContext, task.getId());
            return;
        }

        createNotificationChannel(appContext);

        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = buildPendingIntent(
                appContext,
                task.getId(),
                task.getTitle(),
                leadMinutes,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
    }

    public static void rescheduleAllReminders(Context context) {
        if (context == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        String today = DateUtils.formatDbDate(new Date());
        List<Task> upcoming = DatabaseHelper.getInstance(appContext).getUnfinishedScheduledTasks(today);
        for (Task task : upcoming) {
            scheduleReminder(appContext, task);
        }
    }

    public static void cancelReminders(Context context, List<Task> tasks) {
        if (context == null || tasks == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        for (Task task : tasks) {
            if (task != null && task.getId() > 0) {
                cancelReminder(appContext, task.getId());
            }
        }
    }

    public static void cancelReminder(Context context, long taskId) {
        if (context == null || taskId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = buildPendingIntent(
                appContext,
                taskId,
                null,
                AppPreferences.DEFAULT_REMINDER_LEAD_MINUTES,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (pendingIntent != null) {
            if (alarmManager != null) {
                alarmManager.cancel(pendingIntent);
            }
            pendingIntent.cancel();
        }
    }

    private static PendingIntent buildPendingIntent(
            Context appContext,
            long taskId,
            String title,
            int leadMinutes,
            int flags
    ) {
        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_LEAD_MINUTES, leadMinutes);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        return PendingIntent.getBroadcast(appContext, (int) taskId, intent, flags);
    }
}
