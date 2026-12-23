package com.hiennd325.btl_android;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.TaskBackupManager;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class BusinessLogicImprovementsTest {

    @Test
    public void normalizeForSearch_stripsVietnameseDiacriticsAndMapsD() {
        assertEquals("hop nhom do an android", DateUtils.normalizeForSearch("  Họp nhóm đồ án Android "));
        assertEquals("di cho mua do dung", DateUtils.normalizeForSearch("Đi chợ mua đồ dùng"));
        assertEquals("uong du 2 lit nuoc", DateUtils.normalizeForSearch("Uống đủ 2 lít nước"));
        assertEquals("", DateUtils.normalizeForSearch(null));
        assertEquals("", DateUtils.normalizeForSearch("   "));
    }

    @Test
    public void getNextRepeatDate_weekdaysSkipsSaturdayAndSunday() {
        // 2026-12-25 is Friday -> next weekday is Monday 2026-12-28
        assertEquals("2026-12-28", DateUtils.getNextRepeatDate("2026-12-25", RepeatRule.WEEKDAYS));
        // 2026-12-26 is Saturday -> next weekday is Monday 2026-12-28
        assertEquals("2026-12-28", DateUtils.getNextRepeatDate("2026-12-26", RepeatRule.WEEKDAYS));
        // 2026-12-23 is Wednesday -> next weekday is Thursday 2026-12-24
        assertEquals("2026-12-24", DateUtils.getNextRepeatDate("2026-12-23", RepeatRule.WEEKDAYS));
        assertEquals(RepeatRule.WEEKDAYS, RepeatRule.fromString("weekdays"));
    }

    @Test
    public void getNextRepeatDateFromToday_anchorsOverdueRecurringTasksToToday() {
        // Task was due 2026-12-18 (overdue), completed today 2026-12-23 -> next DAILY is 2026-12-24 (not 2026-12-19)
        assertEquals("2026-12-24", DateUtils.getNextRepeatDateFromToday("2026-12-18", RepeatRule.DAILY, "2026-12-23"));
        // Task due today 2026-12-23 -> next WEEKLY is 2026-12-30
        assertEquals("2026-12-30", DateUtils.getNextRepeatDateFromToday("2026-12-23", RepeatRule.WEEKLY, "2026-12-23"));
        // Task due in the future 2026-12-28 -> keeps future anchor -> 2026-12-29
        assertEquals("2026-12-29", DateUtils.getNextRepeatDateFromToday("2026-12-28", RepeatRule.DAILY, "2026-12-23"));
    }

    @Test
    public void taskMinutePrecisionDurationAndInboxDateHandling() {
        Task task = new Task();
        assertFalse(task.hasDate());
        assertFalse(task.hasSchedule());
        assertEquals(60, task.getDurationMinutes());
        assertEquals(1, task.getDurationHours());
        assertEquals(Task.REMINDER_USE_DEFAULT, task.getReminderLeadMinutes());

        task.setDate("   ");
        assertNull(task.getDate());
        assertFalse(task.hasDate());

        task.setDate("2026-12-23");
        assertTrue(task.hasDate());

        task.setStartHour(9);
        task.setStartMinute(30);
        task.setDurationMinutes(90);
        assertTrue(task.hasSchedule());
        assertEquals(9 * 60 + 30, task.getStartTotalMinutes());
        assertEquals(11 * 60, task.getEndTotalMinutes());
        assertEquals(90, task.getDurationMinutes());
        assertEquals(2, task.getDurationHours());

        // Clamping checks
        task.setStartMinute(99);
        assertEquals(59, task.getStartMinute());
        task.setStartMinute(-5);
        assertEquals(0, task.getStartMinute());

        task.setDurationMinutes(5);
        assertEquals(Task.MIN_DURATION_MINUTES, task.getDurationMinutes());
        task.setDurationMinutes(9999);
        assertEquals(Task.MAX_DURATION_MINUTES, task.getDurationMinutes());

        // Per-task reminder lead minutes
        task.setReminderLeadMinutes(Task.REMINDER_DISABLED);
        assertEquals(Task.REMINDER_DISABLED, task.getReminderLeadMinutes());
        task.setReminderLeadMinutes(30);
        assertEquals(30, task.getReminderLeadMinutes());
        task.setReminderLeadMinutes(-99);
        assertEquals(Task.REMINDER_USE_DEFAULT, task.getReminderLeadMinutes());

        // Clearing schedule resets minute
        task.setStartHour(-1);
        assertFalse(task.hasSchedule());
        assertEquals(0, task.getStartMinute());
    }

    @Test
    public void isStaleAfterQuietHours_detectsDeferredTriggerPastTaskEnd() {
        long taskEnd = 1_700_000_000_000L;
        assertTrue(ReminderScheduler.isStaleAfterQuietHours(taskEnd, taskEnd));
        assertTrue(ReminderScheduler.isStaleAfterQuietHours(taskEnd + 60_000L, taskEnd));
        assertFalse(ReminderScheduler.isStaleAfterQuietHours(taskEnd - 60_000L, taskEnd));
        assertFalse(ReminderScheduler.isStaleAfterQuietHours(taskEnd, 0L));
    }

    @Test
    public void backupPayload_preservesOptionalSettings() {
        TaskBackupManager.BackupSettings settings =
                new TaskBackupManager.BackupSettings(2, 30, true, 22 * 60, 7 * 60);
        TaskBackupManager.BackupPayload payload =
                new TaskBackupManager.BackupPayload(null, null, null, settings);
        assertNotNull(payload.settings);
        assertEquals(2, payload.settings.themeMode);
        assertEquals(30, payload.settings.reminderLeadMinutes);
        assertTrue(payload.settings.quietHoursEnabled);
        assertEquals(22 * 60, payload.settings.quietStartMinutes);
        assertEquals(7 * 60, payload.settings.quietEndMinutes);
    }
}
