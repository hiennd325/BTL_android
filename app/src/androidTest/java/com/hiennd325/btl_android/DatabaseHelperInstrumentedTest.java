package com.hiennd325.btl_android;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.receiver.BootReceiver;
import com.hiennd325.btl_android.receiver.TaskReminderReceiver;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.TaskBackupManager;

import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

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
        db.delete(DatabaseHelper.TABLE_TASK_TAGS, null, null);
        db.delete(DatabaseHelper.TABLE_SUBTASKS, null, null);
        db.delete(DatabaseHelper.TABLE_TASKS, null, null);
        db.delete(DatabaseHelper.TABLE_TAGS, null, null);
        db.delete(DatabaseHelper.TABLE_CATEGORIES, DatabaseHelper.COL_CAT_IS_DEFAULT + " = 0", null);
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
    public void seedSampleDataIfEmpty_insertsSampleTasksAndIsIdempotent() {
        String date = "2026-12-26";
        dbHelper.seedSampleDataIfEmpty(date);

        List<Task> firstSeed = dbHelper.getTasks(null, null, null);
        assertEquals(16, firstSeed.size());

        Map<Category, Integer> todayCounts = dbHelper.getCategoryCounts(date);
        assertEquals(Integer.valueOf(3), todayCounts.get(Category.WORK));
        assertEquals(Integer.valueOf(2), todayCounts.get(Category.HEALTH));
        assertEquals(Integer.valueOf(2), todayCounts.get(Category.MENTAL_HEALTH));
        assertEquals(Integer.valueOf(2), todayCounts.get(Category.OTHERS));

        assertEquals(1, dbHelper.getOverdueTasks(date, null, null, null).size());
        assertEquals(13, dbHelper.getUpcomingOrSearchTasks(date, null, false, null).size());

        // Second call must not duplicate rows
        dbHelper.seedSampleDataIfEmpty(date);
        List<Task> secondSeed = dbHelper.getTasks(null, null, null);
        assertEquals(16, secondSeed.size());
    }

    @Test
    public void createNextOccurrenceIfRecurring_doesNotDuplicateWhenToggledOffAndOn() {
        Task recurring = new Task(-1, "Daily Standup", Category.WORK, "2026-12-03", 9, 1, false);
        recurring.setPriority(Priority.HIGH);
        recurring.setNotes("Sync blockers");
        recurring.setRepeatRule(RepeatRule.DAILY);
        recurring.setTags(Arrays.asList("work", "standup"));
        recurring.setSubtasks(Arrays.asList(
                new Subtask(-1, -1, "Check board", true),
                new Subtask(-1, -1, "Share update", false)
        ));
        long originalId = dbHelper.insertTask(recurring);

        // First completion creates next occurrence
        dbHelper.updateTaskCompleted(originalId, true);
        Task next = dbHelper.createNextOccurrenceIfRecurring(recurring);
        assertNotNull(next);
        assertEquals("2026-12-04", next.getDate());
        assertEquals(Priority.HIGH, next.getPriority());
        assertEquals(Arrays.asList("work", "standup"), next.getTags());
        assertEquals(2, next.getSubtasks().size());
        assertFalse(next.getSubtasks().get(0).isCompleted());

        // Toggle off and back on -> must NOT create a duplicate
        dbHelper.updateTaskCompleted(originalId, false);
        dbHelper.updateTaskCompleted(originalId, true);
        Task duplicateAttempt = dbHelper.createNextOccurrenceIfRecurring(recurring);
        assertNull(duplicateAttempt);
        assertEquals(1, dbHelper.getTasks("2026-12-04", null).size());

        // Even if the spawned occurrence is renamed, toggling original again still does not duplicate
        next.setTitle("Renamed Standup");
        dbHelper.updateTask(next);
        Task duplicateAfterRename = dbHelper.createNextOccurrenceIfRecurring(recurring);
        assertNull(duplicateAfterRename);
        assertEquals(1, dbHelper.getTasks("2026-12-04", null).size());

        // Changing repeatRule resets next_occurrence_id so updated recurrence schedule can spawn
        recurring.setRepeatRule(RepeatRule.WEEKLY);
        dbHelper.updateTask(recurring);
        Task weeklyNext = dbHelper.createNextOccurrenceIfRecurring(recurring);
        assertNotNull(weeklyNext);
        assertEquals("2026-12-10", weeklyNext.getDate());
    }

    @Test
    public void getTasks_sortsByPriorityDescAndMatchesNotesInSearch() {
        String date = "2026-12-03";
        Task low = new Task(-1, "Low task", Category.OTHERS, date, 14, 1, false);
        low.setPriority(Priority.LOW);
        low.setNotes("buy groceries milk");

        Task high = new Task(-1, "High task", Category.WORK, date, 10, 1, false);
        high.setPriority(Priority.HIGH);
        high.setNotes("prepare slides");

        Task none = new Task(-1, "Alpha none", Category.HEALTH, date, -1, 1, false);
        none.setPriority(Priority.NONE);

        Task medium = new Task(-1, "Medium task", Category.WORK, date, 8, 1, false);
        medium.setPriority(Priority.MEDIUM);

        Task doneHigh = new Task(-1, "Completed high", Category.WORK, date, 7, 1, true);
        doneHigh.setPriority(Priority.HIGH);

        dbHelper.insertTask(low);
        dbHelper.insertTask(high);
        dbHelper.insertTask(none);
        dbHelper.insertTask(medium);
        dbHelper.insertTask(doneHigh);

        // Default order: completed ASC, priority DESC, id ASC
        List<Task> defaultOrder = dbHelper.getTasks(date, null, null);
        assertEquals(5, defaultOrder.size());
        assertEquals("High task", defaultOrder.get(0).getTitle());
        assertEquals("Medium task", defaultOrder.get(1).getTitle());
        assertEquals("Low task", defaultOrder.get(2).getTitle());
        assertEquals("Alpha none", defaultOrder.get(3).getTitle());
        assertEquals("Completed high", defaultOrder.get(4).getTitle());

        // Search matches notes as well as title
        List<Task> noteMatches = dbHelper.getTasks(date, null, "GROCERIES");
        assertEquals(1, noteMatches.size());
        assertEquals("Low task", noteMatches.get(0).getTitle());

        // Sort by TIME puts scheduled before unscheduled
        List<Task> timeOrder = dbHelper.getTasks(date, null, null, null, true, DatabaseHelper.SortOrder.TIME);
        assertEquals(4, timeOrder.size()); // completed excluded
        assertEquals("Medium task", timeOrder.get(0).getTitle()); // 8:00
        assertEquals("High task", timeOrder.get(1).getTitle());   // 10:00
        assertEquals("Low task", timeOrder.get(2).getTitle());    // 14:00
        assertEquals("Alpha none", timeOrder.get(3).getTitle());  // unscheduled

        // Sort by TITLE
        List<Task> titleOrder = dbHelper.getTasks(date, null, null, null, true, DatabaseHelper.SortOrder.TITLE);
        assertEquals("Alpha none", titleOrder.get(0).getTitle());

        // Priority filter
        List<Task> highOnly = dbHelper.getTasks(date, null, null, Priority.HIGH, false, DatabaseHelper.SortOrder.PRIORITY);
        assertEquals(2, highOnly.size());
    }

    @Test
    public void overdueTasks_dailyProgress_andReschedulingWorkEndToEnd() {
        String today = "2026-12-03";
        Task overdueOld = new Task(-1, "Old unfinished", Category.WORK, "2026-12-01", 9, 1, false);
        overdueOld.setNotes("urgent follow-up");
        Task overdueRecent = new Task(-1, "Yesterday unfinished", Category.HEALTH, "2026-12-02", -1, 1, false);
        Task pastDone = new Task(-1, "Yesterday done", Category.WORK, "2026-12-02", -1, 1, true);
        Task todayDone = new Task(-1, "Today done", Category.HEALTH, today, 8, 1, true);
        Task todayOpen = new Task(-1, "Today open", Category.WORK, today, 11, 2, false);
        Task futureOpen = new Task(-1, "Tomorrow open", Category.OTHERS, "2026-12-04", 10, 1, false);

        long oldId = dbHelper.insertTask(overdueOld);
        long recentId = dbHelper.insertTask(overdueRecent);
        dbHelper.insertTask(pastDone);
        dbHelper.insertTask(todayDone);
        dbHelper.insertTask(todayOpen);
        dbHelper.insertTask(futureOpen);

        List<Task> overdue = dbHelper.getOverdueTasks(today, null, null, null);
        assertEquals(2, overdue.size());
        assertEquals("Old unfinished", overdue.get(0).getTitle());
        assertEquals("Yesterday unfinished", overdue.get(1).getTitle());

        // Overdue search matches notes
        List<Task> overdueSearch = dbHelper.getOverdueTasks(today, null, "follow-up", null);
        assertEquals(1, overdueSearch.size());
        assertEquals(oldId, overdueSearch.get(0).getId());

        // Daily progress counts only today's tasks
        int[] progress = dbHelper.getDailyProgress(today);
        assertEquals(1, progress[0]);
        assertEquals(2, progress[1]);

        // Unfinished scheduled tasks from today onward
        List<Task> upcomingScheduled = dbHelper.getUnfinishedScheduledTasks(today);
        assertEquals(2, upcomingScheduled.size());
        assertEquals("Today open", upcomingScheduled.get(0).getTitle());
        assertEquals("Tomorrow open", upcomingScheduled.get(1).getTitle());

        // Single reschedule
        Task moved = dbHelper.rescheduleTaskToDate(oldId, today);
        assertNotNull(moved);
        assertEquals(today, moved.getDate());
        assertEquals(1, dbHelper.getOverdueTasks(today, null, null, null).size());

        // Batch reschedule remaining overdue
        List<Task> batchMoved = dbHelper.rescheduleTasksToDate(Collections.singletonList(recentId), today);
        assertEquals(1, batchMoved.size());
        assertEquals(0, dbHelper.getOverdueTasks(today, null, null, null).size());
        assertEquals(4, dbHelper.getTasks(today, null).size());
    }

    @Test
    public void backupManager_roundTripValidationAndImportModes() throws JSONException {
        Task t1 = new Task(-1, "Exported Task", Category.MENTAL_HEALTH, "2026-12-05", 15, 2, false);
        t1.setPriority(Priority.HIGH);
        t1.setNotes("Remember breathing exercise");
        t1.setRepeatRule(RepeatRule.WEEKLY);
        t1.setTags(Arrays.asList("wellness", "daily"));
        t1.setArchived(true);
        t1.setSubtasks(Arrays.asList(
                new Subtask(-1, -1, "Find quiet place", true),
                new Subtask(-1, -1, "Set timer", false)
        ));
        dbHelper.insertTask(t1);

        String json = TaskBackupManager.serializeTasksToJson(dbHelper.getAllTasks());
        List<Task> parsed = TaskBackupManager.parseTasksFromJson(json);
        assertEquals(1, parsed.size());
        Task restored = parsed.get(0);
        assertEquals("Exported Task", restored.getTitle());
        assertEquals(Category.MENTAL_HEALTH, restored.getCategory());
        assertEquals("2026-12-05", restored.getDate());
        assertEquals(15, restored.getStartHour());
        assertEquals(2, restored.getDurationHours());
        assertFalse(restored.isCompleted());
        assertEquals(Priority.HIGH, restored.getPriority());
        assertEquals("Remember breathing exercise", restored.getNotes());
        assertEquals(RepeatRule.WEEKLY, restored.getRepeatRule());
        assertEquals(Arrays.asList("wellness", "daily"), restored.getTags());
        assertTrue(restored.isArchived());
        assertEquals(2, restored.getSubtasks().size());
        assertTrue(restored.getSubtasks().get(0).isCompleted());
        assertFalse(restored.getSubtasks().get(1).isCompleted());

        // Merge import keeps existing + adds imported
        int mergedCount = dbHelper.importTasks(parsed, false);
        assertEquals(1, mergedCount);
        assertEquals(2, dbHelper.getAllTasks().size());

        // Replace import wipes existing and inserts only imported
        int replacedCount = dbHelper.importTasks(parsed, true);
        assertEquals(1, replacedCount);
        assertEquals(1, dbHelper.getAllTasks().size());

        // Invalid / malformed JSON rejected
        try {
            TaskBackupManager.parseTasksFromJson("{not-valid-json");
            throw new AssertionError("Expected JSONException for malformed JSON");
        } catch (JSONException expected) {
            // expected
        }

        // Unsupported schema version rejected
        try {
            TaskBackupManager.parseTasksFromJson("{\"version\": 99, \"tasks\": []}");
            throw new AssertionError("Expected JSONException for unsupported version");
        } catch (JSONException expected) {
            // expected
        }

        // Sanitizes out-of-range fields safely
        String messyJson = "{\"version\":1,\"tasks\":[{\"title\":\"Sanitized\",\"category\":\"UNKNOWN\",\"date\":\"bad-date\",\"startHour\":99,\"durationHours\":0,\"priority\":\"HIGH\",\"repeatRule\":\"daily\",\"subtasks\":[{\"title\":\"  \"},{\"title\":\"Valid sub\",\"isCompleted\":true}]}]}";
        List<Task> sanitized = TaskBackupManager.parseTasksFromJson(messyJson);
        assertEquals(1, sanitized.size());
        assertEquals(Category.OTHERS, sanitized.get(0).getCategory());
        assertEquals(-1, sanitized.get(0).getStartHour());
        assertEquals(1, sanitized.get(0).getDurationHours());
        assertEquals(Priority.HIGH, sanitized.get(0).getPriority());
        assertEquals(RepeatRule.DAILY, sanitized.get(0).getRepeatRule());
        assertEquals(1, sanitized.get(0).getSubtasks().size());
        assertEquals("Valid sub", sanitized.get(0).getSubtasks().get(0).getTitle());
    }

    @Test
    public void appPreferences_persistsThemeAndReminderLeadTime() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        int origTheme = AppPreferences.getThemeMode(context);
        int origLead = AppPreferences.getReminderLeadMinutes(context);
        try {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                    AppPreferences.setThemeMode(context, AppCompatDelegate.MODE_NIGHT_YES));
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppPreferences.getThemeMode(context));

            AppPreferences.setReminderLeadMinutes(context, 30);
            assertEquals(30, AppPreferences.getReminderLeadMinutes(context));

            AppPreferences.setReminderLeadMinutes(context, 0);
            assertEquals(0, AppPreferences.getReminderLeadMinutes(context));

            AppPreferences.setReminderLeadMinutes(context, 999);
            assertEquals(AppPreferences.DEFAULT_REMINDER_LEAD_MINUTES, AppPreferences.getReminderLeadMinutes(context));
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                    AppPreferences.setThemeMode(context, origTheme));
            AppPreferences.setReminderLeadMinutes(context, origLead);
        }
    }

    @Test
    public void bootReceiver_handlesNullAndUnrelatedActionsSafely() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        BootReceiver receiver = new BootReceiver();
        receiver.onReceive(null, null);
        receiver.onReceive(context, null);
        receiver.onReceive(context, new Intent("com.example.UNRELATED_ACTION"));
    }

    @Test
    public void search_escapesWildcardsAndMatchesUnicodeCaseInsensitively() {
        String today = "2026-12-03";
        Task percentTask = new Task(-1, "Finish 50% report", Category.WORK, today, -1, 1, false);
        percentTask.setNotes("verify_column");
        Task vnTask = new Task(-1, "Đi bộ buổi sáng", Category.HEALTH, today, -1, 1, false);
        vnTask.setNotes("Đọc sách 20 phút");
        Task plainTask = new Task(-1, "Plain task", Category.OTHERS, today, -1, 1, false);
        Task overdueVn = new Task(-1, "Đi khám răng 100%", Category.HEALTH, "2026-12-01", -1, 1, false);

        dbHelper.insertTask(percentTask);
        dbHelper.insertTask(vnTask);
        dbHelper.insertTask(plainTask);
        dbHelper.insertTask(overdueVn);

        // '%' and '_' must match literally, not as SQL LIKE wildcards
        List<Task> percentMatches = dbHelper.getTasks(today, null, "%");
        assertEquals(1, percentMatches.size());
        assertEquals("Finish 50% report", percentMatches.get(0).getTitle());

        List<Task> underscoreMatches = dbHelper.getTasks(today, null, "_");
        assertEquals(1, underscoreMatches.size());
        assertEquals("Finish 50% report", underscoreMatches.get(0).getTitle());

        // Unicode (Vietnamese) case-insensitive match on title and notes
        List<Task> vnTitleMatches = dbHelper.getTasks(today, null, "đi bộ");
        assertEquals(1, vnTitleMatches.size());
        assertEquals("Đi bộ buổi sáng", vnTitleMatches.get(0).getTitle());

        List<Task> vnNotesMatches = dbHelper.getTasks(today, null, "ĐỌC SÁCH");
        assertEquals(1, vnNotesMatches.size());
        assertEquals("Đi bộ buổi sáng", vnNotesMatches.get(0).getTitle());

        // Overdue search matches Unicode and literal '%'
        assertEquals(1, dbHelper.getOverdueTasks(today, null, "đi khám", null).size());
        assertEquals(1, dbHelper.getOverdueTasks(today, null, "100%", null).size());
        assertEquals(0, dbHelper.getOverdueTasks(today, null, "_", null).size());
    }

    @Test
    public void backupManager_handlesJsonNullValuesAndRejectsNonCanonicalDates() throws JSONException {
        String today = DateUtils.formatDbDate(new Date());
        String evilJson = "{\"version\":1,\"tasks\":["
                + "{\"title\":null,\"notes\":null,\"date\":null,\"subtasks\":[{\"title\":null}]},"
                + "{\"title\":\"BadDate\",\"date\":\"2026-2-5\",\"notes\":null,\"subtasks\":[{\"title\":null},{\"title\":\"Valid sub\"}]},"
                + "{\"title\":\"RolloverDate\",\"date\":\"2026-13-45\",\"notes\":\"ok\"}"
                + "]}";

        List<Task> parsed = TaskBackupManager.parseTasksFromJson(evilJson);
        assertEquals(2, parsed.size());

        Task badDateTask = parsed.get(0);
        assertEquals("BadDate", badDateTask.getTitle());
        assertEquals(today, badDateTask.getDate());
        assertEquals("", badDateTask.getNotes());
        assertEquals(1, badDateTask.getSubtasks().size());
        assertEquals("Valid sub", badDateTask.getSubtasks().get(0).getTitle());

        Task rolloverTask = parsed.get(1);
        assertEquals("RolloverDate", rolloverTask.getTitle());
        assertEquals(today, rolloverTask.getDate());
        assertEquals("ok", rolloverTask.getNotes());
    }

    @Test
    public void rescheduleTasksToDates_restoresDistinctOriginalDates() {
        long id1 = dbHelper.insertTask(new Task(-1, "Overdue 1", Category.WORK, "2026-12-01", -1, 1, false));
        long id2 = dbHelper.insertTask(new Task(-1, "Overdue 2", Category.HEALTH, "2026-12-02", -1, 1, false));

        dbHelper.rescheduleTasksToDate(Arrays.asList(id1, id2), "2026-12-03");
        assertEquals("2026-12-03", dbHelper.getTaskById(id1).getDate());
        assertEquals("2026-12-03", dbHelper.getTaskById(id2).getDate());

        Map<Long, String> originalDates = new HashMap<>();
        originalDates.put(id1, "2026-12-01");
        originalDates.put(id2, "2026-12-02");
        List<Task> reverted = dbHelper.rescheduleTasksToDates(originalDates);
        assertEquals(2, reverted.size());
        assertEquals("2026-12-01", dbHelper.getTaskById(id1).getDate());
        assertEquals("2026-12-02", dbHelper.getTaskById(id2).getDate());
    }

    @Test
    public void bootReceiver_reschedulesFutureUnfinishedAlarmsAndSkipsCompletedOrPast() throws InterruptedException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        long futureId = dbHelper.insertTask(new Task(-1, "Future Boot Task", Category.WORK, "2099-12-04", 10, 1, false));
        long completedId = dbHelper.insertTask(new Task(-1, "Completed Boot Task", Category.WORK, "2099-12-04", 11, 1, true));
        long pastId = dbHelper.insertTask(new Task(-1, "Past Boot Task", Category.WORK, "2020-01-01", 10, 1, false));

        try {
            ReminderScheduler.cancelReminder(context, futureId);
            ReminderScheduler.cancelReminder(context, completedId);
            ReminderScheduler.cancelReminder(context, pastId);

            new BootReceiver().onReceive(context, new Intent(Intent.ACTION_BOOT_COMPLETED));

            CountDownLatch latch = new CountDownLatch(1);
            AppExecutors.getInstance().diskIO().execute(latch::countDown);
            assertTrue(latch.await(5, TimeUnit.SECONDS));

            PendingIntent futurePi = PendingIntent.getBroadcast(
                    context,
                    (int) futureId,
                    new Intent(context, TaskReminderReceiver.class),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            PendingIntent completedPi = PendingIntent.getBroadcast(
                    context,
                    (int) completedId,
                    new Intent(context, TaskReminderReceiver.class),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            PendingIntent pastPi = PendingIntent.getBroadcast(
                    context,
                    (int) pastId,
                    new Intent(context, TaskReminderReceiver.class),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );

            assertNotNull("Expected future unfinished task alarm to be registered after boot", futurePi);
            assertNull("Completed task must not have an alarm after boot", completedPi);
            assertNull("Past task must not have an alarm after boot", pastPi);

            // Verify cancellation removes the PendingIntent cleanly
            ReminderScheduler.cancelReminder(context, futureId);
            PendingIntent afterCancel = PendingIntent.getBroadcast(
                    context,
                    (int) futureId,
                    new Intent(context, TaskReminderReceiver.class),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            assertNull("Cancelled alarm PendingIntent should be removed", afterCancel);
        } finally {
            ReminderScheduler.cancelReminder(context, futureId);
            ReminderScheduler.cancelReminder(context, completedId);
            ReminderScheduler.cancelReminder(context, pastId);
        }
    }

    @Test
    public void setTaskArchived_andGetArchivedTasks_excludesFromActiveAndStatsUntilRestored() {
        String date = "2026-12-07";
        Task active = new Task(-1, "Active Task", Category.WORK, date, 9, 1, false);
        Task toArchive = new Task(-1, "Archive Me", Category.HEALTH, date, 11, 1, false);
        toArchive.setTags(Arrays.asList("routine", "health"));

        dbHelper.insertTask(active);
        long archivedId = dbHelper.insertTask(toArchive);

        dbHelper.setTaskArchived(archivedId, true);
        Task loadedArchived = dbHelper.getTaskById(archivedId);
        assertNotNull(loadedArchived);
        assertTrue(loadedArchived.isArchived());

        // Excluded from active queries and stats
        assertEquals(1, dbHelper.getTasks(date, null, null).size());
        assertEquals(1, dbHelper.getStatsSummary(date).total);

        // Included in getArchivedTasks
        List<Task> archivedList = dbHelper.getArchivedTasks();
        assertEquals(1, archivedList.size());
        assertEquals(archivedId, archivedList.get(0).getId());
        assertTrue(archivedList.get(0).isArchived());

        // Restored when unarchived
        dbHelper.setTaskArchived(archivedId, false);
        assertTrue(dbHelper.getArchivedTasks().isEmpty());
        assertEquals(2, dbHelper.getTasks(date, null, null).size());
        assertEquals(2, dbHelper.getStatsSummary(date).total);
    }

    @Test
    public void getUpcomingOrSearchTasks_filtersByDateRangeUnscheduledAndSearchAcrossTitleNotesTags() {
        Task pastTask = new Task(-1, "Past Errand", Category.OTHERS, "2026-12-01", -1, 1, false);
        pastTask.setTags(Collections.singletonList("errand"));

        Task todayScheduled = new Task(-1, "Team Sync", Category.WORK, "2026-12-03", 9, 1, false);
        todayScheduled.setNotes("discuss roadmap");
        todayScheduled.setTags(Arrays.asList("work", "meeting"));

        Task soonUnscheduled = new Task(-1, "Read Book", Category.MENTAL_HEALTH, "2026-12-05", -1, 1, false);
        soonUnscheduled.setNotes("chapter 3");
        soonUnscheduled.setTags(Arrays.asList("growth", "quiet"));

        Task laterTask = new Task(-1, "Dentist", Category.HEALTH, "2026-12-15", 14, 1, false);
        laterTask.setNotes("annual checkup");
        laterTask.setTags(Collections.singletonList("health"));

        Task archivedUpcoming = new Task(-1, "Archived Future", Category.WORK, "2026-12-04", -1, 1, false);
        archivedUpcoming.setTags(Collections.singletonList("work"));
        archivedUpcoming.setArchived(true);

        dbHelper.insertTask(pastTask);
        dbHelper.insertTask(todayScheduled);
        dbHelper.insertTask(soonUnscheduled);
        dbHelper.insertTask(laterTask);
        dbHelper.insertTask(archivedUpcoming);

        // Date range [2026-12-03, 2026-12-09] excludes past, later, and archived
        List<Task> inRange = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", false, null);
        assertEquals(2, inRange.size());
        assertEquals("Team Sync", inRange.get(0).getTitle());
        assertEquals("Read Book", inRange.get(1).getTitle());

        // Unscheduled only within range
        List<Task> unscheduledInRange = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", true, null);
        assertEquals(1, unscheduledInRange.size());
        assertEquals("Read Book", unscheduledInRange.get(0).getTitle());

        // Search by title across all non-archived dates
        List<Task> byTitle = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", false, "Dentist");
        assertEquals(1, byTitle.size());
        assertEquals("Dentist", byTitle.get(0).getTitle());

        // Search by notes
        List<Task> byNotes = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", false, "ROADMAP");
        assertEquals(1, byNotes.size());
        assertEquals("Team Sync", byNotes.get(0).getTitle());

        // Search by tags (excludes archived)
        List<Task> byQuietTag = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", false, "quiet");
        assertEquals(1, byQuietTag.size());
        assertEquals("Read Book", byQuietTag.get(0).getTitle());

        List<Task> byWorkTag = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", false, "work");
        assertEquals(1, byWorkTag.size());
        assertEquals("Team Sync", byWorkTag.get(0).getTitle());

        // Search + unscheduledOnly
        List<Task> byTagUnscheduled = dbHelper.getUpcomingOrSearchTasks("2026-12-03", "2026-12-09", true, "errand");
        assertEquals(1, byTagUnscheduled.size());
        assertEquals("Past Errand", byTagUnscheduled.get(0).getTitle());
    }

    @Test
    public void getStatsSummary_computesTotalsOverdueCategoryAndSevenDayArrays() {
        String today = "2026-12-07";
        // Window: 2026-12-01 (idx 0) .. 2026-12-07 (idx 6); 2026-12-05 is idx 4
        dbHelper.insertTask(new Task(-1, "Overdue Work", Category.WORK, "2026-12-05", 9, 1, false));
        dbHelper.insertTask(new Task(-1, "Done Work", Category.WORK, "2026-12-05", 10, 1, true));
        dbHelper.insertTask(new Task(-1, "Today Health", Category.HEALTH, today, 8, 1, false));
        dbHelper.insertTask(new Task(-1, "Today Mental Done", Category.MENTAL_HEALTH, today, 20, 1, true));
        dbHelper.insertTask(new Task(-1, "Future Others", Category.OTHERS, "2026-12-10", -1, 1, false));

        Task archived = new Task(-1, "Archived Work", Category.WORK, "2026-12-05", -1, 1, false);
        archived.setArchived(true);
        dbHelper.insertTask(archived);

        DatabaseHelper.StatsSummary summary = dbHelper.getStatsSummary(today);
        assertEquals(5, summary.total);
        assertEquals(2, summary.completed);
        assertEquals(3, summary.pending);
        assertEquals(1, summary.overdue);

        assertEquals(Category.values().length, summary.categoryTotal.length);
        assertEquals(Category.values().length, summary.categoryDone.length);
        assertEquals(2, summary.categoryTotal[Category.WORK.ordinal()]);
        assertEquals(1, summary.categoryDone[Category.WORK.ordinal()]);
        assertEquals(1, summary.categoryTotal[Category.HEALTH.ordinal()]);
        assertEquals(0, summary.categoryDone[Category.HEALTH.ordinal()]);
        assertEquals(1, summary.categoryTotal[Category.MENTAL_HEALTH.ordinal()]);
        assertEquals(1, summary.categoryDone[Category.MENTAL_HEALTH.ordinal()]);
        assertEquals(1, summary.categoryTotal[Category.OTHERS.ordinal()]);
        assertEquals(0, summary.categoryDone[Category.OTHERS.ordinal()]);

        assertEquals(7, summary.dayLabels.length);
        assertEquals(7, summary.dayTotal.length);
        assertEquals(7, summary.dayDone.length);
        assertEquals(0, summary.dayTotal[0]); // 2026-12-01
        assertEquals(2, summary.dayTotal[4]); // 2026-12-05
        assertEquals(1, summary.dayDone[4]);
        assertEquals(2, summary.dayTotal[6]); // 2026-12-07
        assertEquals(1, summary.dayDone[6]);
    }

    @Test
    public void getScheduledTasksForDate_andGetCategoryCounts_handleNullAndBlankDateSafely() {
        dbHelper.insertTask(new Task(-1, "Sample", Category.WORK, "2026-12-07", 9, 1, false));

        assertTrue(dbHelper.getScheduledTasksForDate(null).isEmpty());
        assertTrue(dbHelper.getScheduledTasksForDate("   ").isEmpty());

        Map<Category, Integer> nullCounts = dbHelper.getCategoryCounts(null);
        assertEquals(Category.values().length, nullCounts.size());
        for (Category c : Category.values()) {
            assertEquals(Integer.valueOf(0), nullCounts.get(c));
        }

        Map<Category, Integer> blankCounts = dbHelper.getCategoryCounts(" ");
        for (Category c : Category.values()) {
            assertEquals(Integer.valueOf(0), blankCounts.get(c));
        }
    }

    @Test
    public void reminderScheduler_adjustForQuietHours_defersInsideWindowAndPreservesOutside() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        boolean prevEnabled = AppPreferences.isQuietHoursEnabled(context);
        int prevStart = AppPreferences.getQuietStartMinutes(context);
        int prevEnd = AppPreferences.getQuietEndMinutes(context);
        try {
            // Overnight quiet hours: 22:00 (1320) -> 07:00 (420)
            AppPreferences.setQuietHoursEnabled(context, true);
            AppPreferences.setQuietStartMinutes(context, 22 * 60);
            AppPreferences.setQuietEndMinutes(context, 7 * 60);

            Calendar lateNight = Calendar.getInstance();
            lateNight.set(2026, Calendar.DECEMBER, 7, 23, 30, 0);
            lateNight.set(Calendar.MILLISECOND, 0);

            Calendar expectedNextMorning = Calendar.getInstance();
            expectedNextMorning.set(2026, Calendar.DECEMBER, 8, 7, 0, 0);
            expectedNextMorning.set(Calendar.MILLISECOND, 0);

            assertEquals(
                    expectedNextMorning.getTimeInMillis(),
                    ReminderScheduler.adjustForQuietHours(context, lateNight.getTimeInMillis())
            );

            Calendar daytime = Calendar.getInstance();
            daytime.set(2026, Calendar.DECEMBER, 7, 14, 15, 0);
            daytime.set(Calendar.MILLISECOND, 0);
            assertEquals(
                    daytime.getTimeInMillis(),
                    ReminderScheduler.adjustForQuietHours(context, daytime.getTimeInMillis())
            );
        } finally {
            AppPreferences.setQuietHoursEnabled(context, prevEnabled);
            AppPreferences.setQuietStartMinutes(context, prevStart);
            AppPreferences.setQuietEndMinutes(context, prevEnd);
        }
    }

    @Test
    public void deleteTask_clearsParentNextOccurrenceId_allowingRespawn() {
        Task parent = new Task(-1, "Daily Standup", Category.WORK, "2026-12-07", 9, 1, false);
        parent.setRepeatRule(RepeatRule.DAILY);
        long parentId = dbHelper.insertTask(parent);
        parent.setId(parentId);

        dbHelper.updateTaskCompleted(parentId, true);
        Task firstNext = dbHelper.createNextOccurrenceIfRecurring(dbHelper.getTaskById(parentId));
        assertNotNull(firstNext);
        assertEquals("2026-12-08", firstNext.getDate());

        // Deleting the spawned occurrence should clear next_occurrence_id on parent
        assertEquals(1, dbHelper.deleteTask(firstNext.getId()));
        assertNull(dbHelper.getTaskById(firstNext.getId()));

        // Re-completing parent should now spawn a fresh occurrence
        dbHelper.updateTaskCompleted(parentId, false);
        dbHelper.updateTaskCompleted(parentId, true);
        Task secondNext = dbHelper.createNextOccurrenceIfRecurring(dbHelper.getTaskById(parentId));
        assertNotNull(secondNext);
        assertTrue(secondNext.getId() != firstNext.getId());
        assertEquals("2026-12-08", secondNext.getDate());
    }

    @Test
    public void importTasks_mergeMode_skipsDuplicateTasks() {
        Task existing = new Task(-1, "Weekly Review", Category.WORK, "2026-12-07", 15, 1, false);
        Task duplicate = new Task(-1, "Weekly Review", Category.WORK, "2026-12-07", 15, 1, false);
        Task distinct = new Task(-1, "Weekly Review", Category.WORK, "2026-12-14", 15, 1, false);

        assertEquals(1, dbHelper.importTasks(Collections.singletonList(existing), false));
        assertEquals(1, dbHelper.importTasks(Arrays.asList(duplicate, distinct), false));

        List<Task> all = dbHelper.getAllTasks();
        assertEquals(2, all.size());
    }

    @Test
    public void defaultCategories_areSeededOnDatabaseCreation() {
        List<CategoryItem> categories = dbHelper.getAllCategories();
        assertEquals(4, categories.size());

        assertEquals(Category.HEALTH.name(), categories.get(0).getCode());
        assertEquals(CategoryItem.DEFAULT_COLOR_HEALTH, categories.get(0).getColorHex());
        assertEquals(CategoryItem.ICON_HEART, categories.get(0).getIconKey());
        assertTrue(categories.get(0).isDefault());

        assertEquals(Category.WORK.name(), categories.get(1).getCode());
        assertEquals(CategoryItem.DEFAULT_COLOR_WORK, categories.get(1).getColorHex());
        assertEquals(CategoryItem.ICON_WORK, categories.get(1).getIconKey());
        assertTrue(categories.get(1).isDefault());

        assertEquals(Category.MENTAL_HEALTH.name(), categories.get(2).getCode());
        assertEquals(CategoryItem.DEFAULT_COLOR_MENTAL, categories.get(2).getColorHex());
        assertEquals(CategoryItem.ICON_MENTAL, categories.get(2).getIconKey());
        assertTrue(categories.get(2).isDefault());

        assertEquals(Category.OTHERS.name(), categories.get(3).getCode());
        assertEquals(CategoryItem.DEFAULT_COLOR_OTHERS, categories.get(3).getColorHex());
        assertEquals(CategoryItem.ICON_FOLDER, categories.get(3).getIconKey());
        assertTrue(categories.get(3).isDefault());
    }

    @Test
    public void categoryCrud_insertUpdateDelete_reassignsTasksAndProtectsDefaults() {
        CategoryItem custom = new CategoryItem(0, "CUSTOM_STUDY", "Học tập", "#FF9800", CategoryItem.ICON_FOLDER, false, 0);
        long customId = dbHelper.insertCategory(custom);
        assertTrue(customId > 0);
        assertEquals(5, dbHelper.getAllCategories().size());

        CategoryItem loaded = dbHelper.getCategoryById(customId);
        assertNotNull(loaded);
        assertEquals("CUSTOM_STUDY", loaded.getCode());
        assertEquals("Học tập", loaded.getName());
        assertEquals("#FF9800", loaded.getColorHex());
        assertFalse(loaded.isDefault());

        // Update custom category
        loaded.setName("Tự học");
        loaded.setColorHex("#E91E63");
        loaded.setIconKey(CategoryItem.ICON_WORK);
        assertEquals(1, dbHelper.updateCategory(loaded));

        CategoryItem updated = dbHelper.getCategoryByCode("CUSTOM_STUDY");
        assertNotNull(updated);
        assertEquals("Tự học", updated.getName());
        assertEquals("#E91E63", updated.getColorHex());
        assertEquals(CategoryItem.ICON_WORK, updated.getIconKey());

        // Assign a task to the custom category
        Task task = new Task(-1, "Đọc tài liệu Android", Category.OTHERS, "2026-12-20", 10, 1, false);
        task.applyCategoryItem(updated);
        long taskId = dbHelper.insertTask(task);

        Task loadedTask = dbHelper.getTaskById(taskId);
        assertNotNull(loadedTask);
        assertEquals(customId, loadedTask.getCategoryId());
        assertEquals("CUSTOM_STUDY", loadedTask.getCategoryCode());
        assertEquals("Tự học", loadedTask.getCategoryName());
        assertEquals("#E91E63", loadedTask.getCategoryColorHex());

        // Deleting default categories must be rejected
        for (Category c : Category.values()) {
            CategoryItem defCat = dbHelper.getCategoryByCode(c.name());
            assertNotNull(defCat);
            assertFalse("Default category " + c.name() + " must not be deletable",
                    dbHelper.deleteCategory(defCat.getId()));
        }

        // Deleting custom category removes it and reassigns its tasks to OTHERS
        assertTrue(dbHelper.deleteCategory(customId));
        assertNull(dbHelper.getCategoryById(customId));
        assertEquals(4, dbHelper.getAllCategories().size());

        CategoryItem others = dbHelper.getCategoryByCode(Category.OTHERS.name());
        assertNotNull(others);
        Task reassigned = dbHelper.getTaskById(taskId);
        assertNotNull(reassigned);
        assertEquals(Category.OTHERS.name(), reassigned.getCategoryCode());
        assertEquals(others.getId(), reassigned.getCategoryId());
        assertEquals(Category.OTHERS, reassigned.getCategory());
    }

    @Test
    public void relationalTagsCrud_insertUpdateRenameMergeAndCascadeDelete() {
        Task t1 = new Task(-1, "Task One", Category.WORK, "2026-12-20", 9, 1, false);
        t1.setTags(Arrays.asList("work", "urgent"));
        long t1Id = dbHelper.insertTask(t1);

        Task t2 = new Task(-1, "Task Two", Category.HEALTH, "2026-12-20", 11, 1, false);
        t2.setTags(Arrays.asList("WORK", "home"));
        long t2Id = dbHelper.insertTask(t2);

        Map<String, TagItem> tagMap = toTagMap(dbHelper.getAllTags());
        assertEquals(3, tagMap.size());
        assertEquals(2, tagMap.get("work").getTaskCount());
        assertEquals(1, tagMap.get("urgent").getTaskCount());
        assertEquals(1, tagMap.get("home").getTaskCount());

        // Update t1 tags: remove "urgent", add "study"
        t1.setTags(Arrays.asList("work", "study"));
        assertEquals(1, dbHelper.updateTask(t1));

        tagMap = toTagMap(dbHelper.getAllTags());
        assertEquals(4, tagMap.size());
        assertEquals(2, tagMap.get("work").getTaskCount());
        assertEquals(0, tagMap.get("urgent").getTaskCount());
        assertEquals(1, tagMap.get("study").getTaskCount());
        assertEquals(Arrays.asList("study", "work"), dbHelper.getTaskById(t1Id).getTags());

        // Rename "study" -> "research" updates across tasks
        long studyId = tagMap.get("study").getId();
        assertTrue(dbHelper.renameTag(studyId, "research"));
        tagMap = toTagMap(dbHelper.getAllTags());
        assertNull(tagMap.get("study"));
        assertNotNull(tagMap.get("research"));
        assertEquals(1, tagMap.get("research").getTaskCount());
        assertEquals(Arrays.asList("research", "work"), dbHelper.getTaskById(t1Id).getTags());

        // Rename "home" -> "work" merges cleanly into existing "work" tag without duplicates
        long homeId = tagMap.get("home").getId();
        assertTrue(dbHelper.renameTag(homeId, "work"));
        tagMap = toTagMap(dbHelper.getAllTags());
        assertNull(tagMap.get("home"));
        assertEquals(2, tagMap.get("work").getTaskCount());
        assertEquals(Collections.singletonList("work"), dbHelper.getTaskById(t2Id).getTags());

        // Delete "work" cascades removal from task_tags and refreshes tasks
        long workId = tagMap.get("work").getId();
        assertTrue(dbHelper.deleteTag(workId));
        tagMap = toTagMap(dbHelper.getAllTags());
        assertNull(tagMap.get("work"));
        assertEquals(Collections.singletonList("research"), dbHelper.getTaskById(t1Id).getTags());
        assertTrue(dbHelper.getTaskById(t2Id).getTags().isEmpty());
    }

    @Test
    public void getTasks_andGetOverdueTasks_filterByCustomCategoryCodeAndTagCaseInsensitively() {
        String today = "2026-12-20";
        CategoryItem finance = new CategoryItem(0, "CUSTOM_FINANCE", "Tài chính", "#009688", CategoryItem.ICON_FOLDER, false, 0);
        dbHelper.insertCategory(finance);

        Task todayFinanceBudget = new Task(-1, "Review Budget", Category.OTHERS, today, 9, 1, false);
        todayFinanceBudget.applyCategoryItem(finance);
        todayFinanceBudget.setTags(Arrays.asList("Budget", "monthly"));
        dbHelper.insertTask(todayFinanceBudget);

        Task todayFinanceOther = new Task(-1, "Pay Rent", Category.OTHERS, today, 10, 1, false);
        todayFinanceOther.applyCategoryItem(finance);
        todayFinanceOther.setTags(Collections.singletonList("bills"));
        dbHelper.insertTask(todayFinanceOther);

        Task todayWorkBudget = new Task(-1, "Team Budget", Category.WORK, today, 11, 1, false);
        todayWorkBudget.setTags(Collections.singletonList("budget"));
        dbHelper.insertTask(todayWorkBudget);

        Task overdueFinanceTax = new Task(-1, "File Tax", Category.OTHERS, "2026-12-18", -1, 1, false);
        overdueFinanceTax.applyCategoryItem(finance);
        overdueFinanceTax.setTags(Collections.singletonList("Tax"));
        dbHelper.insertTask(overdueFinanceTax);

        Task overdueWorkTax = new Task(-1, "Audit Tax Docs", Category.WORK, "2026-12-19", -1, 1, false);
        overdueWorkTax.setTags(Collections.singletonList("tax"));
        dbHelper.insertTask(overdueWorkTax);

        // getTasks by custom categoryCode
        List<Task> todayByCat = dbHelper.getTasks(today, "CUSTOM_FINANCE", null, null, null, false, DatabaseHelper.SortOrder.PRIORITY);
        assertEquals(2, todayByCat.size());

        // getTasks by tagFilter (case-insensitive, supports optional #)
        List<Task> todayByTag = dbHelper.getTasks(today, null, null, null, "#bUdGeT", false, DatabaseHelper.SortOrder.PRIORITY);
        assertEquals(2, todayByTag.size());

        // getTasks combining custom categoryCode + tagFilter
        List<Task> todayByBoth = dbHelper.getTasks(today, "CUSTOM_FINANCE", null, null, "BUDGET", false, DatabaseHelper.SortOrder.PRIORITY);
        assertEquals(1, todayByBoth.size());
        assertEquals("Review Budget", todayByBoth.get(0).getTitle());

        // getOverdueTasks by custom categoryCode
        List<Task> overdueByCat = dbHelper.getOverdueTasks(today, "CUSTOM_FINANCE", null, null, null);
        assertEquals(1, overdueByCat.size());
        assertEquals("File Tax", overdueByCat.get(0).getTitle());

        // getOverdueTasks by tagFilter (case-insensitive)
        List<Task> overdueByTag = dbHelper.getOverdueTasks(today, null, null, null, "TAX");
        assertEquals(2, overdueByTag.size());

        // getOverdueTasks combining custom categoryCode + tagFilter
        List<Task> overdueByBoth = dbHelper.getOverdueTasks(today, "CUSTOM_FINANCE", null, null, "tax");
        assertEquals(1, overdueByBoth.size());
        assertEquals("File Tax", overdueByBoth.get(0).getTitle());
    }

    @Test
    public void getStatsSummary_includesCustomCategoriesWithAccurateDoneAndTotalCounts() {
        String today = "2026-12-20";
        CategoryItem study = new CategoryItem(0, "CUSTOM_STUDY", "Học tập", "#3F51B5", CategoryItem.ICON_FOLDER, false, 0);
        dbHelper.insertCategory(study);

        Task studyDone = new Task(-1, "Finish Chapter 1", Category.OTHERS, today, 9, 1, true);
        studyDone.applyCategoryItem(study);
        dbHelper.insertTask(studyDone);

        Task studyPending = new Task(-1, "Finish Chapter 2", Category.OTHERS, today, 10, 1, false);
        studyPending.applyCategoryItem(study);
        dbHelper.insertTask(studyPending);

        Task studyArchived = new Task(-1, "Archived Notes", Category.OTHERS, today, -1, 1, true);
        studyArchived.applyCategoryItem(study);
        studyArchived.setArchived(true);
        dbHelper.insertTask(studyArchived);

        dbHelper.insertTask(new Task(-1, "Work Done", Category.WORK, today, 14, 1, true));

        DatabaseHelper.StatsSummary summary = dbHelper.getStatsSummary(today);
        assertEquals(3, summary.total);
        assertEquals(2, summary.completed);
        assertEquals(5, summary.categoryStats.size());

        Map<String, DatabaseHelper.CategoryStat> statByCode = new HashMap<>();
        for (DatabaseHelper.CategoryStat cs : summary.categoryStats) {
            statByCode.put(cs.code, cs);
        }

        DatabaseHelper.CategoryStat studyStat = statByCode.get("CUSTOM_STUDY");
        assertNotNull(studyStat);
        assertEquals("Học tập", studyStat.name);
        assertEquals("#3F51B5", studyStat.colorHex);
        assertEquals(1, studyStat.done);
        assertEquals(2, studyStat.total);

        DatabaseHelper.CategoryStat workStat = statByCode.get(Category.WORK.name());
        assertNotNull(workStat);
        assertEquals(1, workStat.done);
        assertEquals(1, workStat.total);
    }

    @Test
    public void backupManagerV2_roundTripAndV1BackwardCompatibility() throws JSONException {
        CategoryItem customCat = new CategoryItem(
                10L, "CUSTOM_TRAVEL", "Du lịch", "#00BCD4", CategoryItem.ICON_FOLDER, false, 4);
        TagItem customTag = new TagItem(5L, "flight", "#FF5722", 1);

        Task task = new Task(-1, "Book Tickets", Category.OTHERS, "2026-12-25", 10, 2, false);
        task.applyCategoryItem(customCat);
        task.setPriority(Priority.HIGH);
        task.setNotes("Check baggage allowance");
        task.setRepeatRule(RepeatRule.NONE);
        task.setTags(Arrays.asList("flight", "holiday"));
        task.setSubtasks(Collections.singletonList(new Subtask(-1, -1, "Compare prices", true)));

        String json = TaskBackupManager.serializeBackupToJson(
                Collections.singletonList(customCat),
                Collections.singletonList(customTag),
                Collections.singletonList(task));

        TaskBackupManager.BackupPayload payload = TaskBackupManager.parseBackupFromJson(json);
        assertEquals(1, payload.categories.size());
        assertEquals("CUSTOM_TRAVEL", payload.categories.get(0).getCode());
        assertEquals("Du lịch", payload.categories.get(0).getName());
        assertEquals("#00BCD4", payload.categories.get(0).getColorHex());

        assertEquals(1, payload.tags.size());
        assertEquals("flight", payload.tags.get(0).getName());
        assertEquals("#FF5722", payload.tags.get(0).getColorHex());

        assertEquals(1, payload.tasks.size());
        Task parsedTask = payload.tasks.get(0);
        assertEquals("Book Tickets", parsedTask.getTitle());
        assertEquals("CUSTOM_TRAVEL", parsedTask.getCategoryCode());
        assertEquals(Priority.HIGH, parsedTask.getPriority());
        assertEquals(Arrays.asList("flight", "holiday"), parsedTask.getTags());
        assertEquals(1, parsedTask.getSubtasks().size());
        assertTrue(parsedTask.getSubtasks().get(0).isCompleted());

        // Backward compatibility: v1 JSON without categories/tags arrays
        String v1Json = "{\"version\":1,\"exportedAt\":\"2026-12-01\",\"tasks\":["
                + "{\"title\":\"Legacy Task\",\"category\":\"WORK\",\"date\":\"2026-12-20\","
                + "\"startHour\":9,\"durationHours\":1,\"isCompleted\":false,"
                + "\"priority\":2,\"notes\":\"v1 note\",\"repeatRule\":\"DAILY\","
                + "\"tags\":[\"legacy\"],\"isArchived\":false,\"subtasks\":[]}"
                + "]}";
        TaskBackupManager.BackupPayload v1Payload = TaskBackupManager.parseBackupFromJson(v1Json);
        assertTrue(v1Payload.categories.isEmpty());
        assertTrue(v1Payload.tags.isEmpty());
        assertEquals(1, v1Payload.tasks.size());
        assertEquals("Legacy Task", v1Payload.tasks.get(0).getTitle());
        assertEquals("WORK", v1Payload.tasks.get(0).getCategoryCode());
        assertEquals(Category.WORK, v1Payload.tasks.get(0).getCategory());
        assertEquals(Collections.singletonList("legacy"), v1Payload.tasks.get(0).getTags());
    }

    @Test
    public void importBackupData_importsCustomCategoriesTagsAndTasksInMergeAndReplaceModes() {
        // Seed existing data before import
        CategoryItem existingCat = new CategoryItem(0, "CUSTOM_EXISTING", "Cũ", "#607D8B", CategoryItem.ICON_FOLDER, false, 0);
        dbHelper.insertCategory(existingCat);
        Task existingTask = new Task(-1, "Existing Task", Category.OTHERS, "2026-12-20", 8, 1, false);
        existingTask.applyCategoryItem(existingCat);
        existingTask.setTags(Collections.singletonList("existingTag"));
        dbHelper.insertTask(existingTask);

        // Prepare incoming backup data
        CategoryItem incomingCat = new CategoryItem(0, "CUSTOM_TRAVEL", "Du lịch", "#00BCD4", CategoryItem.ICON_FOLDER, false, 5);
        TagItem incomingTag = new TagItem(0, "flight", "#FF5722");
        Task incomingTask = new Task(-1, "Book Flight", Category.OTHERS, "2026-12-25", 10, 2, false);
        incomingTask.setCategoryCode("CUSTOM_TRAVEL");
        incomingTask.setTags(Arrays.asList("flight", "holiday"));

        // Merge mode: keeps existing + imports new custom category, tag, and task
        int merged = dbHelper.importBackupData(
                Collections.singletonList(incomingCat),
                Collections.singletonList(incomingTag),
                Collections.singletonList(incomingTask),
                false);
        assertEquals(1, merged);
        assertNotNull(dbHelper.getCategoryByCode("CUSTOM_EXISTING"));
        assertNotNull(dbHelper.getCategoryByCode("CUSTOM_TRAVEL"));
        assertEquals(2, dbHelper.getAllTasks().size());

        Map<String, TagItem> mergedTags = toTagMap(dbHelper.getAllTags());
        assertNotNull(mergedTags.get("existingtag"));
        assertNotNull(mergedTags.get("flight"));
        assertEquals("#FF5722", mergedTags.get("flight").getColorHex());
        assertEquals(1, mergedTags.get("flight").getTaskCount());

        // Re-importing in merge mode skips duplicate task
        int duplicateMerge = dbHelper.importBackupData(
                Collections.singletonList(incomingCat),
                Collections.singletonList(incomingTag),
                Collections.singletonList(incomingTask),
                false);
        assertEquals(0, duplicateMerge);
        assertEquals(2, dbHelper.getAllTasks().size());

        // Replace mode: wipes old custom category, old tags, and old tasks; preserves 4 defaults + imported data
        int replaced = dbHelper.importBackupData(
                Collections.singletonList(incomingCat),
                Collections.singletonList(incomingTag),
                Collections.singletonList(incomingTask),
                true);
        assertEquals(1, replaced);
        assertNull(dbHelper.getCategoryByCode("CUSTOM_EXISTING"));
        CategoryItem travelCat = dbHelper.getCategoryByCode("CUSTOM_TRAVEL");
        assertNotNull(travelCat);
        assertEquals(5, dbHelper.getAllCategories().size());

        List<Task> afterReplace = dbHelper.getAllTasks();
        assertEquals(1, afterReplace.size());
        assertEquals("Book Flight", afterReplace.get(0).getTitle());
        assertEquals("CUSTOM_TRAVEL", afterReplace.get(0).getCategoryCode());
        assertEquals(travelCat.getId(), afterReplace.get(0).getCategoryId());
        assertEquals("Du lịch", afterReplace.get(0).getCategoryName());

        Map<String, TagItem> replacedTags = toTagMap(dbHelper.getAllTags());
        assertNull(replacedTags.get("existingtag"));
        assertNotNull(replacedTags.get("flight"));
        assertNotNull(replacedTags.get("holiday"));
    }

    private static Map<String, TagItem> toTagMap(List<TagItem> tags) {
        Map<String, TagItem> map = new HashMap<>();
        for (TagItem t : tags) {
            map.put(t.getName().toLowerCase(java.util.Locale.ROOT), t);
        }
        return map;
    }
}
