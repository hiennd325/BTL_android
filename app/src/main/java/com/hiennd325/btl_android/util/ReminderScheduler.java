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
    public static final int LONG_SNOOZE_MINUTES = 30;
    private static final int SNOOZE_REQUEST_OFFSET = 100_000_000;
    private static final int COMPLETE_REQUEST_OFFSET = 200_000_000;

    // Ngăn khởi tạo trực tiếp lớp lập lịch nhắc nhở
    private ReminderScheduler() {
    }

    // Tạo kênh thông báo nhắc nhở cho Android 8+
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

    // Đặt lịch thông báo nhắc nhở cho một công việc
    public static void scheduleReminder(Context context, Task task) {
        if (context == null || task == null || task.getId() <= 0) {
            return;
        }
        if (task.isCompleted() || task.isArchived() || !task.hasSchedule()
                || task.getReminderLeadMinutes() == Task.REMINDER_DISABLED) {
            cancelReminder(context, task.getId());
            return;
        }

        Date date = DateUtils.parseDbDate(task.getDate());
        if (date == null) {
            cancelReminder(context, task.getId());
            return;
        }

        Context appContext = context.getApplicationContext();
        int leadMinutes = task.getReminderLeadMinutes() >= 0
                ? task.getReminderLeadMinutes()
                : AppPreferences.getReminderLeadMinutes(appContext);

        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, task.getStartHour());
        cal.set(Calendar.MINUTE, task.getStartMinute());
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long taskStartMillis = cal.getTimeInMillis();
        long taskEndMillis = taskStartMillis + (task.getDurationMinutes() * 60_000L);

        cal.add(Calendar.MINUTE, -leadMinutes);

        long rawTriggerAt = cal.getTimeInMillis();
        if (rawTriggerAt <= System.currentTimeMillis()) {
            cancelReminder(appContext, task.getId());
            return;
        }
        long triggerAtMillis = adjustForQuietHours(appContext, rawTriggerAt);
        if (isStaleAfterQuietHours(triggerAtMillis, taskEndMillis)) {
            cancelReminder(appContext, task.getId());
            return;
        }

        scheduleBroadcast(
                appContext,
                (int) task.getId(),
                buildReminderIntent(appContext, task.getId(), task.getTitle(), leadMinutes),
                triggerAtMillis
        );
    }

    // Kiểm tra giờ nhắc sau khi dời có bị quá hạn không
    public static boolean isStaleAfterQuietHours(long adjustedTriggerAtMillis, long taskEndMillis) {
        return taskEndMillis > 0 && adjustedTriggerAtMillis >= taskEndMillis;
    }

    // Đặt lại nhắc nhở cho tất cả công việc sắp tới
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

    // Hủy nhắc nhở của một danh sách công việc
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

    // Hủy cả nhắc nhở chính lẫn nhắc hoãn của công việc
    public static void cancelReminder(Context context, long taskId) {
        if (context == null || taskId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        int flags = PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE;
        cancelPendingIntent(alarmManager, PendingIntent.getBroadcast(
                appContext,
                (int) taskId,
                buildReminderIntent(appContext, taskId, null, AppPreferences.DEFAULT_REMINDER_LEAD_MINUTES),
                flags
        ));
        cancelPendingIntent(alarmManager, PendingIntent.getBroadcast(
                appContext,
                snoozeRequestCode(taskId),
                new Intent(appContext, TaskReminderReceiver.class),
                flags
        ));
    }

    // Hủy một PendingIntent khỏi AlarmManager nếu tồn tại
    private static void cancelPendingIntent(AlarmManager alarmManager, PendingIntent pendingIntent) {
        if (pendingIntent == null) {
            return;
        }
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        pendingIntent.cancel();
    }

    // Tạo Intent gửi tới TaskReminderReceiver kèm dữ liệu công việc
    private static Intent buildReminderIntent(Context appContext, long taskId, String title, int leadMinutes) {
        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_LEAD_MINUTES, leadMinutes);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        return intent;
    }

    // Lên lịch phát broadcast bằng AlarmManager
    private static void scheduleBroadcast(Context appContext, int requestCode, Intent intent, long triggerAtMillis) {
        createNotificationChannel(appContext);
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }

    // Đặt lịch nhắc lại sau khi người dùng bấm hoãn
    public static void scheduleSnooze(Context context, long taskId, String title, int snoozeMinutes) {
        if (context == null || taskId <= 0) {
            return;
        }
        int safeSnoozeMinutes = snoozeMinutes > 0 ? snoozeMinutes : DEFAULT_SNOOZE_MINUTES;
        Context appContext = context.getApplicationContext();
        long triggerAtMillis = adjustForQuietHours(appContext, System.currentTimeMillis() + (safeSnoozeMinutes * 60_000L));
        Intent intent = buildReminderIntent(appContext, taskId, title, 0);
        intent.putExtra(EXTRA_IS_SNOOZE, true);
        scheduleBroadcast(appContext, snoozeRequestCode(taskId), intent, triggerAtMillis);
    }

    // Dời lịch nhắc tới lúc kết thúc giờ yên lặng
    public static void scheduleDeferredForQuietHours(Context context, long taskId, String title, int leadMinutes) {
        if (context == null || taskId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        long triggerAtMillis = adjustForQuietHours(appContext, System.currentTimeMillis());
        Intent intent = buildReminderIntent(appContext, taskId, title, leadMinutes);
        intent.putExtra(EXTRA_IS_SNOOZE, true);
        scheduleBroadcast(appContext, snoozeRequestCode(taskId), intent, triggerAtMillis);
    }

    // Tạo Intent cho các nút hành động trên thông báo
    private static Intent buildActionIntent(Context appContext, String action, long taskId, String title) {
        Intent intent = new Intent(appContext, TaskReminderReceiver.class);
        intent.setAction(action + "." + taskId);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        if (title != null) {
            intent.putExtra(EXTRA_TASK_TITLE, title);
        }
        return intent;
    }

    // Tạo PendingIntent cho nút hoãn trên thông báo
    public static PendingIntent buildSnoozeActionPendingIntent(
            Context appContext,
            long taskId,
            String title,
            int snoozeMinutes
    ) {
        int safeSnoozeMinutes = snoozeMinutes > 0 ? snoozeMinutes : DEFAULT_SNOOZE_MINUTES;
        Intent intent = buildActionIntent(appContext, ACTION_SNOOZE_REMINDER + "." + safeSnoozeMinutes, taskId, title);
        intent.putExtra(EXTRA_LEAD_MINUTES, safeSnoozeMinutes);
        intent.putExtra(EXTRA_IS_SNOOZE, true);
        return PendingIntent.getBroadcast(
                appContext,
                snoozeRequestCode(taskId) + safeSnoozeMinutes,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    // Tạo PendingIntent cho nút hoàn thành trên thông báo
    public static PendingIntent buildCompleteActionPendingIntent(
            Context context,
            long taskId,
            String title
    ) {
        Context appContext = context.getApplicationContext();
        Intent intent = buildActionIntent(appContext, ACTION_COMPLETE_REMINDER, taskId, title);
        return PendingIntent.getBroadcast(
                appContext,
                completeRequestCode(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    // Tạo requestCode cho báo thức hoãn của công việc
    private static int snoozeRequestCode(long taskId) {
        return offsetRequestCode(SNOOZE_REQUEST_OFFSET, taskId);
    }

    // Tạo requestCode cho nút hoàn thành của công việc
    private static int completeRequestCode(long taskId) {
        return offsetRequestCode(COMPLETE_REQUEST_OFFSET, taskId);
    }

    // Tính requestCode duy nhất theo offset và id công việc
    private static int offsetRequestCode(int offset, long taskId) {
        return (int) (offset + (Math.abs(taskId) % 900_000_000L));
    }

    // Dời mốc thời gian thông báo nếu rơi vào giờ yên lặng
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
