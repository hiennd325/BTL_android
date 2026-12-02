package com.hiennd325.btl_android;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperInstrumentedTest {

    private DatabaseHelper dbHelper;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        dbHelper = DatabaseHelper.getInstance(context);
        clearDatabase();
    }

    @After
    public void tearDown() {
        clearDatabase();
    }

    private void clearDatabase() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DatabaseHelper.TABLE_SUBTASKS, null, null);
        db.delete(DatabaseHelper.TABLE_TASKS, null, null);
    }

    @Test
    public void insertTaskWithSubtasks_andGetTaskById_persistsAllFields() {
        Task task = new Task(-1, "Morning Workout", Category.HEALTH, "2026-12-26", 7, 2, false);
        task.setSubtasks(Arrays.asList(
                new Subtask("Warm up"),
                new Subtask(-1, -1, "Stretch", true)
        ));

        long taskId = dbHelper.insertTask(task);
        assertTrue(taskId > 0);
        assertEquals(taskId, task.getId());

        Task loaded = dbHelper.getTaskById(taskId);
        assertNotNull(loaded);
        assertEquals("Morning Workout", loaded.getTitle());
        assertEquals(Category.HEALTH, loaded.getCategory());
        assertEquals("2026-12-26", loaded.getDate());
        assertEquals(7, loaded.getStartHour());
        assertEquals(2, loaded.getDurationHours());
        assertFalse(loaded.isCompleted());
        assertEquals(2, loaded.getSubtasks().size());
        assertEquals("Warm up", loaded.getSubtasks().get(0).getTitle());
        assertFalse(loaded.getSubtasks().get(0).isCompleted());
        assertEquals("Stretch", loaded.getSubtasks().get(1).getTitle());
        assertTrue(loaded.getSubtasks().get(1).isCompleted());
        assertEquals(taskId, loaded.getSubtasks().get(0).getTaskId());
    }

    @Test
    public void updateTask_modifiesFieldsAndReplacesSubtasks() {
        Task task = new Task(-1, "Draft Report", Category.WORK, "2026-12-26", 9, 1, false);
        task.setSubtasks(Collections.singletonList(new Subtask("Old step")));
        long taskId = dbHelper.insertTask(task);

        task.setTitle("Final Report");
        task.setCategory(Category.OTHERS);
        task.setDate("2026-12-27");
        task.setStartHour(14);
        task.setDurationHours(3);
        task.setCompleted(true);
        task.setSubtasks(Arrays.asList(
                new Subtask("New step 1"),
                new Subtask("New step 2")
        ));

        int updatedRows = dbHelper.updateTask(task);
        assertEquals(1, updatedRows);

        Task reloaded = dbHelper.getTaskById(taskId);
        assertNotNull(reloaded);
        assertEquals("Final Report", reloaded.getTitle());
        assertEquals(Category.OTHERS, reloaded.getCategory());
        assertEquals("2026-12-27", reloaded.getDate());
        assertEquals(14, reloaded.getStartHour());
        assertEquals(3, reloaded.getDurationHours());
        assertTrue(reloaded.isCompleted());
        assertEquals(2, reloaded.getSubtasks().size());
        assertEquals("New step 1", reloaded.getSubtasks().get(0).getTitle());
        assertEquals("New step 2", reloaded.getSubtasks().get(1).getTitle());
    }

    @Test
    public void deleteTask_cascadesDeleteToSubtasks() {
        Task task = new Task(-1, "Task To Delete", Category.MENTAL_HEALTH, "2026-12-26", -1, 1, false);
        task.setSubtasks(Arrays.asList(new Subtask("Sub A"), new Subtask("Sub B")));
        long taskId = dbHelper.insertTask(task);

        assertEquals(2, dbHelper.getSubtasksForTask(taskId).size());

        int deletedRows = dbHelper.deleteTask(taskId);
        assertEquals(1, deletedRows);
        assertNull(dbHelper.getTaskById(taskId));
        assertTrue(dbHelper.getSubtasksForTask(taskId).isEmpty());

        try (Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_SUBTASKS + " WHERE " + DatabaseHelper.COL_SUBTASK_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)})) {
            assertTrue(cursor.moveToFirst());
            assertEquals(0, cursor.getInt(0));
        }
    }

    @Test
    public void getTasks_filtersByDateCategoryAndCaseInsensitiveSearch() {
        dbHelper.insertTask(new Task(-1, "Drink Water", Category.HEALTH, "2026-12-26", -1, 1, false));
        dbHelper.insertTask(new Task(-1, "Drink Coffee", Category.OTHERS, "2026-12-26", -1, 1, false));
        dbHelper.insertTask(new Task(-1, "Review Pull Request", Category.WORK, "2026-12-26", 10, 2, true));
        dbHelper.insertTask(new Task(-1, "Drink Tea", Category.HEALTH, "2026-12-27", -1, 1, false));

        List<Task> byDate = dbHelper.getTasks("2026-12-26", null, null);
        assertEquals(3, byDate.size());

        List<Task> byCategory = dbHelper.getTasks("2026-12-26", Category.HEALTH, null);
        assertEquals(1, byCategory.size());
        assertEquals("Drink Water", byCategory.get(0).getTitle());

        List<Task> bySearchCaseInsensitive = dbHelper.getTasks("2026-12-26", null, "  dRiNk  ");
        assertEquals(2, bySearchCaseInsensitive.size());

        List<Task> byAllFilters = dbHelper.getTasks("2026-12-26", Category.WORK, "pull");
        assertEquals(1, byAllFilters.size());
        assertEquals("Review Pull Request", byAllFilters.get(0).getTitle());
    }

    @Test
    public void getScheduledTasksForDate_excludesUnscheduledAndOrdersByStartHour() {
        String date = "2026-12-26";
        dbHelper.insertTask(new Task(-1, "Unscheduled", Category.OTHERS, date, -1, 1, false));
        dbHelper.insertTask(new Task(-1, "Afternoon", Category.WORK, date, 15, 2, false));
        dbHelper.insertTask(new Task(-1, "Early Morning", Category.HEALTH, date, 6, 1, false));
        dbHelper.insertTask(new Task(-1, "Midnight", Category.MENTAL_HEALTH, date, 0, 1, false));
        dbHelper.insertTask(new Task(-1, "Other Date", Category.WORK, "2026-12-27", 8, 1, false));

        List<Task> scheduled = dbHelper.getScheduledTasksForDate(date);
        assertEquals(3, scheduled.size());
        assertEquals("Midnight", scheduled.get(0).getTitle());
        assertEquals(0, scheduled.get(0).getStartHour());
        assertEquals("Early Morning", scheduled.get(1).getTitle());
        assertEquals(6, scheduled.get(1).getStartHour());
        assertEquals("Afternoon", scheduled.get(2).getTitle());
        assertEquals(15, scheduled.get(2).getStartHour());
    }

    @Test
    public void getCategoryCounts_returnsCountsPerCategoryForDate() {
        String date = "2026-12-26";
        dbHelper.insertTask(new Task(-1, "H1", Category.HEALTH, date, -1, 1, false));
        dbHelper.insertTask(new Task(-1, "H2", Category.HEALTH, date, -1, 1, false));
        dbHelper.insertTask(new Task(-1, "W1", Category.WORK, date, -1, 1, false));
        dbHelper.insertTask(new Task(-1, "O1", Category.OTHERS, "2026-12-27", -1, 1, false));

        Map<Category, Integer> counts = dbHelper.getCategoryCounts(date);
        assertEquals(Integer.valueOf(2), counts.get(Category.HEALTH));
        assertEquals(Integer.valueOf(1), counts.get(Category.WORK));
        assertEquals(Integer.valueOf(0), counts.get(Category.MENTAL_HEALTH));
        assertEquals(Integer.valueOf(0), counts.get(Category.OTHERS));
    }

    @Test
    public void updateTaskCompleted_andUpdateSubtaskCompleted_toggleState() {
        Task task = new Task(-1, "Toggle Task", Category.WORK, "2026-12-26", -1, 1, false);
        List<Subtask> subtasks = new ArrayList<>();
        subtasks.add(new Subtask("Sub 1"));
        task.setSubtasks(subtasks);
        long taskId = dbHelper.insertTask(task);
        long subtaskId = task.getSubtasks().get(0).getId();

        dbHelper.updateTaskCompleted(taskId, true);
        dbHelper.updateSubtaskCompleted(subtaskId, true);

        Task reloaded = dbHelper.getTaskById(taskId);
        assertNotNull(reloaded);
        assertTrue(reloaded.isCompleted());
        assertTrue(reloaded.getSubtasks().get(0).isCompleted());

        dbHelper.updateTaskCompleted(taskId, false);
        dbHelper.updateSubtaskCompleted(subtaskId, false);

        Task toggledBack = dbHelper.getTaskById(taskId);
        assertNotNull(toggledBack);
        assertFalse(toggledBack.isCompleted());
        assertFalse(toggledBack.getSubtasks().get(0).isCompleted());
    }

    @Test
    public void seedSampleDataIfEmpty_inserts28TasksAndIsIdempotent() {
        String date = "2026-12-26";
        dbHelper.seedSampleDataIfEmpty(date);

        List<Task> firstSeed = dbHelper.getTasks(null, null, null);
        assertEquals(28, firstSeed.size());

        Map<Category, Integer> counts = dbHelper.getCategoryCounts(date);
        assertEquals(Integer.valueOf(5), counts.get(Category.WORK));
        assertEquals(Integer.valueOf(6), counts.get(Category.HEALTH));
        assertEquals(Integer.valueOf(4), counts.get(Category.MENTAL_HEALTH));
        assertEquals(Integer.valueOf(13), counts.get(Category.OTHERS));

        // Second call must not duplicate rows
        dbHelper.seedSampleDataIfEmpty(date);
        List<Task> secondSeed = dbHelper.getTasks(null, null, null);
        assertEquals(28, secondSeed.size());
    }
}
