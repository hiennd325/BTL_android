package com.hiennd325.btl_android;

import org.junit.Test;
import static org.junit.Assert.*;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FunctionalityUnitTest {

    @Test
    public void testTaskCreationAndDefaults() {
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
    public void testTimelineMultipleTasksSameHour() {
        Map<Integer, List<Task>> scheduled = new HashMap<>();

        Task t1 = new Task(1, "Task 1", Category.WORK, "2026-11-23", 9, 1, false);
        Task t2 = new Task(2, "Task 2", Category.HEALTH, "2026-11-23", 9, 2, false);

        List<Task> tasksAt9 = scheduled.computeIfAbsent(9, k -> new ArrayList<>());
        tasksAt9.add(t1);
        tasksAt9.add(t2);

        assertEquals(2, scheduled.get(9).size());
        assertEquals("Task 1", scheduled.get(9).get(0).getTitle());
        assertEquals("Task 2", scheduled.get(9).get(1).getTitle());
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
