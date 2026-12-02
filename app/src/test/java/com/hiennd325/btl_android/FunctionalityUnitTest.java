package com.hiennd325.btl_android;

import org.junit.Test;
import static org.junit.Assert.*;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.ReminderScheduler;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FunctionalityUnitTest {

    @Test
    public void testTaskCreationAndDefaults() {
        Task defaultTask = new Task();
        assertEquals(Category.OTHERS, defaultTask.getCategory());
        assertEquals(-1, defaultTask.getStartHour());
        assertEquals(1, defaultTask.getDurationHours());
        assertFalse(defaultTask.isCompleted());
        assertNotNull(defaultTask.getSubtasks());
        assertFalse(defaultTask.hasSubtasks());

        Task task = new Task(1, "Test Title", Category.WORK, "2026-11-23", -1, 1, false);
        assertEquals("Test Title", task.getTitle());
        assertEquals(Category.WORK, task.getCategory());
        assertEquals("2026-11-23", task.getDate());
        assertEquals(-1, task.getStartHour());
        assertEquals(1, task.getDurationHours());
        assertFalse(task.isCompleted());
        assertFalse(task.hasSubtasks());
    }

    @Test
    public void testTaskDurationNormalizationAndNullCategory() {
        Task zeroDuration = new Task(1, "Zero", null, "2026-11-23", 8, 0, false);
        assertEquals(1, zeroDuration.getDurationHours());
        assertEquals(Category.OTHERS, zeroDuration.getCategory());

        Task negativeDuration = new Task(2, "Negative", Category.HEALTH, "2026-11-23", 8, -3, false);
        assertEquals(1, negativeDuration.getDurationHours());

        Task positiveDuration = new Task(3, "Long", Category.WORK, "2026-11-23", 10, 4, true);
        assertEquals(4, positiveDuration.getDurationHours());
        assertTrue(positiveDuration.isCompleted());
    }

    @Test
    public void testHasSubtasksEdgeCases() {
        Task task = new Task(1, "Parent", Category.OTHERS, "2026-11-23", -1, 1, false);
        assertFalse(task.hasSubtasks());

        task.setSubtasks(null);
        assertFalse(task.hasSubtasks());

        task.setSubtasks(Collections.emptyList());
        assertFalse(task.hasSubtasks());

        List<Subtask> subtasks = new ArrayList<>();
        subtasks.add(new Subtask("Step 1"));
        task.setSubtasks(subtasks);
        assertTrue(task.hasSubtasks());
    }

    @Test
    public void testSubtaskStateManagement() {
        Task task = new Task(100, "Main Task", Category.MENTAL_HEALTH, "2026-11-23", 9, 2, false);
        List<Subtask> subtasks = new ArrayList<>();
        Subtask s1 = new Subtask(1, 100, "Sub 1", false);
        Subtask s2 = new Subtask(2, 100, "Sub 2", false);
        subtasks.add(s1);
        subtasks.add(s2);
        task.setSubtasks(subtasks);

        assertEquals(2, task.getSubtasks().size());
        assertFalse(s1.isCompleted());

        s1.setCompleted(true);
        assertTrue(task.getSubtasks().get(0).isCompleted());
    }

    @Test
    public void testTimeline24HourGroupingLogic() {
        List<Task> input = new ArrayList<>();
        input.add(new Task(1, "Unscheduled", Category.OTHERS, "2026-11-23", -1, 1, false));
        input.add(new Task(2, "Midnight", Category.HEALTH, "2026-11-23", 0, 1, false));
        input.add(new Task(3, "Task 1", Category.WORK, "2026-11-23", 9, 1, false));
        input.add(new Task(4, "Task 2", Category.HEALTH, "2026-11-23", 9, 2, false));
        input.add(new Task(5, "Late Night", Category.MENTAL_HEALTH, "2026-11-23", 23, 1, false));
        input.add(new Task(6, "Out of Range", Category.OTHERS, "2026-11-23", 24, 1, false));

        // Mirrors TimelineAdapter.setScheduledTasks grouping over 0..23
        Map<Integer, List<Task>> scheduled = new HashMap<>();
        for (Task t : input) {
            if (t.getStartHour() >= 0 && t.getStartHour() <= 23) {
                scheduled.computeIfAbsent(t.getStartHour(), k -> new ArrayList<>()).add(t);
            }
        }

        assertFalse(scheduled.containsKey(-1));
        assertFalse(scheduled.containsKey(24));
        assertEquals(1, scheduled.get(0).size());
        assertEquals(2, scheduled.get(9).size());
        assertEquals("Task 1", scheduled.get(9).get(0).getTitle());
        assertEquals("Task 2", scheduled.get(9).get(1).getTitle());
        assertEquals(1, scheduled.get(23).size());
    }

    @Test
    public void testReminderSchedulerConstantsAndNullGuards() {
        assertEquals("task_reminders", ReminderScheduler.CHANNEL_ID);
        assertEquals("extra_task_id", ReminderScheduler.EXTRA_TASK_ID);
        assertEquals("extra_task_title", ReminderScheduler.EXTRA_TASK_TITLE);

        // Guard clauses must safely no-op when context, task, or id is invalid
        ReminderScheduler.createNotificationChannel(null);
        ReminderScheduler.scheduleReminder(null, null);
        ReminderScheduler.scheduleReminder(null, new Task(1, "Valid", Category.WORK, "2026-12-26", 10, 1, false));
        ReminderScheduler.cancelReminder(null, 1L);
        ReminderScheduler.cancelReminder(null, 0L);
        ReminderScheduler.cancelReminder(null, -1L);
    }

    @Test
    public void testDateFormattingConsistency() {
        SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat displayFormat = new SimpleDateFormat("EEE, d MMM yyyy", Locale.US);

        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 26);
        Date testDate = cal.getTime();

        String dbStr = dbFormat.format(testDate);
        String displayStr = displayFormat.format(testDate);

        assertEquals("2026-12-26", dbStr);
        assertTrue(displayStr.contains("26 Dec 2026"));
    }
}
