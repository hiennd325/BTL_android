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
    public static final String EXTRA_IS_SNOOZE = "extra_is_snooze";
    public static final String ACTION_SNOOZE_REMINDER = "com.hiennd325.btl_android.action.SNOOZE_REMINDER";
    public static final String ACTION_COMPLETE_REMINDER = "com.hiennd325.btl_android.action.COMPLETE_REMINDER";
    public static final String ACTION_TASK_STATE_CHANGED = "com.hiennd325.btl_android.action.TASK_STATE_CHANGED";
    public static final int DEFAULT_SNOOZE_MINUTES = 10;
    private static final int SNOOZE_REQUEST_OFFSET = 100_000_000;
    private static final int COMPLETE_REQUEST_OFFSET = 200_000_000;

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
        if (task.isCompleted() || task.isArchived() || task.getStartHour() < 0) {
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

        long triggerAtMillis = adjustForQuietHours(appContext, cal.getTimeInMillis());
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
        PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(
                appContext,
                snoozeRequestCode(taskId),
                new Intent(appContext, TaskReminderReceiver.class),
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (snoozePendingIntent != null) {
            if (alarmManager != null) {
                alarmManager.cancel(snoozePendingIntent);
            }
            snoozePendingIntent.cancel();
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

    public static void scheduleSnooze(Context context, long taskId, String title, int snoozeMinutes) {
        if (context == null || taskId <= 0) {
            return;
        }
        int safeSnoozeMinutes = snoozeMinutes > 0 ? snoozeMinutes : DEFAULT_SNOOZE_MINUTES;
        Context appContext = context.getApplicationContext();
        long now = System.currentTimeMillis();
        long desiredTriggerAt = now + (safeSnoozeMinutes * 60_000L);
        long triggerAtMillis = adjustForQuietHours(appContext, desiredTriggerAt);

        createNotificationChannel(appContext);
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_LEAD_MINUTES, 0);
        intent.putExtra(EXTRA_IS_SNOOZE, true);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(
                appContext,
                snoozeRequestCode(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, snoozePendingIntent);
    }

    public static void scheduleDeferredForQuietHours(Context context, long taskId, String title, int leadMinutes) {
        if (context == null || taskId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        long triggerAtMillis = adjustForQuietHours(appContext, System.currentTimeMillis());

        createNotificationChannel(appContext);
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_LEAD_MINUTES, leadMinutes);
        intent.putExtra(EXTRA_IS_SNOOZE, true);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        PendingIntent deferredPendingIntent = PendingIntent.getBroadcast(
                appContext,
                snoozeRequestCode(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, deferredPendingIntent);
    }

    public static PendingIntent buildSnoozeActionPendingIntent(
            Context appContext,
            long taskId,
            String title,
            int snoozeMinutes
    ) {
        int safeSnoozeMinutes = snoozeMinutes > 0 ? snoozeMinutes : DEFAULT_SNOOZE_MINUTES;
        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.setAction(ACTION_SNOOZE_REMINDER + "." + taskId);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_LEAD_MINUTES, safeSnoozeMinutes);
        intent.putExtra(EXTRA_IS_SNOOZE, true);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        return PendingIntent.getBroadcast(
                appContext,
                snoozeRequestCode(taskId) + 1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    public static PendingIntent buildCompleteActionPendingIntent(
            Context context,
            long taskId,
            String title
    ) {
        Context appContext = context.getApplicationContext();
        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.setAction(ACTION_COMPLETE_REMINDER + "." + taskId);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        return PendingIntent.getBroadcast(
                appContext,
                completeRequestCode(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static int snoozeRequestCode(long taskId) {
        long base = Math.abs(taskId) % 900_000_000L;
        return (int) (SNOOZE_REQUEST_OFFSET + base);
    }

    private static int completeRequestCode(long taskId) {
        long base = Math.abs(taskId) % 900_000_000L;
        return (int) (COMPLETE_REQUEST_OFFSET + base);
    }

    public static long adjustForQuietHours(Context context, long triggerAtMillis) {
        if (context == null || !AppPreferences.isQuietHoursEnabled(context)) {
            return triggerAtMillis;
        }
        int startMins = AppPreferences.getQuietStartMinutes(context);
        int endMins = AppPreferences.getQuietEndMinutes(context);
        if (startMins == endMins) {
            return triggerAtMillis;
        }

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(triggerAtMillis);
        int minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);

        boolean inQuietHours;
        if (startMins < endMins) {
            inQuietHours = minuteOfDay >= startMins && minuteOfDay < endMins;
        } else {
            inQuietHours = minuteOfDay >= startMins || minuteOfDay < endMins;
        }

        if (!inQuietHours) {
            return triggerAtMillis;
        }

        Calendar endCal = (Calendar) cal.clone();
        endCal.set(Calendar.HOUR_OF_DAY, endMins / 60);
        endCal.set(Calendar.MINUTE, endMins % 60);
        endCal.set(Calendar.SECOND, 0);
        endCal.set(Calendar.MILLISECOND, 0);
        if (startMins > endMins && minuteOfDay >= startMins) {
            endCal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return Math.max(triggerAtMillis, endCal.getTimeInMillis());
    }
}
