package com.hiennd325.btl_android;

import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OfflineFeaturesTest {

    @Test
    public void priorityFromLevel_mapsAndDefaultsSafely() {
        assertEquals(Priority.NONE, Priority.fromLevel(0));
        assertEquals(Priority.LOW, Priority.fromLevel(1));
        assertEquals(Priority.MEDIUM, Priority.fromLevel(2));
        assertEquals(Priority.HIGH, Priority.fromLevel(3));
        assertEquals(Priority.NONE, Priority.fromLevel(99));
        assertEquals(Priority.NONE, Priority.fromLevel(-1));
    }

    @Test
    public void priorityFromString_mapsAndDefaultsSafely() {
        assertEquals(Priority.HIGH, Priority.fromString("high"));
        assertEquals(Priority.MEDIUM, Priority.fromString("  Medium "));
        assertEquals(Priority.LOW, Priority.fromString("LOW"));
        assertEquals(Priority.NONE, Priority.fromString(null));
        assertEquals(Priority.NONE, Priority.fromString("invalid"));
    }

    @Test
    public void repeatRuleFromString_mapsAndDefaultsSafely() {
        assertEquals(RepeatRule.DAILY, RepeatRule.fromString("daily"));
        assertEquals(RepeatRule.WEEKLY, RepeatRule.fromString("WEEKLY"));
        assertEquals(RepeatRule.MONTHLY, RepeatRule.fromString("Monthly"));
        assertEquals(RepeatRule.NONE, RepeatRule.fromString(null));
        assertEquals(RepeatRule.NONE, RepeatRule.fromString("INVALID"));
    }

    @Test
    public void repeatRuleFromString_usesLocaleRootUnderTurkishLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertEquals(RepeatRule.DAILY, RepeatRule.fromString("daily"));
            assertEquals(RepeatRule.WEEKLY, RepeatRule.fromString("weekly"));
            assertEquals(RepeatRule.MONTHLY, RepeatRule.fromString("monthly"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    public void getNextRepeatDate_calculatesNextOccurrence() {
        assertEquals("2026-12-03", DateUtils.getNextRepeatDate("2026-12-03", RepeatRule.NONE));
        assertEquals("2026-12-04", DateUtils.getNextRepeatDate("2026-12-03", RepeatRule.DAILY));
        assertEquals("2026-12-10", DateUtils.getNextRepeatDate("2026-12-03", RepeatRule.WEEKLY));
        assertEquals("2027-01-03", DateUtils.getNextRepeatDate("2026-12-03", RepeatRule.MONTHLY));
        assertEquals("2027-01-01", DateUtils.getNextRepeatDate("2026-12-31", RepeatRule.DAILY));
    }

    @Test
    public void taskDefaults_areSafe() {
        Task task = new Task();
        assertEquals(Priority.NONE, task.getPriority());
        assertEquals(RepeatRule.NONE, task.getRepeatRule());
        assertEquals("", task.getNotes());
        assertFalse(task.isArchived());
        task.setArchived(true);
        assertTrue(task.isArchived());

        task.setDurationHours(0);
        assertEquals(1, task.getDurationHours());
        task.setDurationHours(-5);
        assertEquals(1, task.getDurationHours());
        task.setSubtasks(null);
        assertNotNull(task.getSubtasks());
        assertTrue(task.getSubtasks().isEmpty());
    }

    @Test
    public void appPreferences_normalizeLeadMinutes_enforcesAllowedValues() {
        assertEquals(0, AppPreferences.normalizeLeadMinutes(0));
        assertEquals(5, AppPreferences.normalizeLeadMinutes(5));
        assertEquals(15, AppPreferences.normalizeLeadMinutes(15));
        assertEquals(30, AppPreferences.normalizeLeadMinutes(30));
        assertEquals(15, AppPreferences.normalizeLeadMinutes(-1));
        assertEquals(15, AppPreferences.normalizeLeadMinutes(12));
    }

    @Test
    public void reminderScheduler_rescheduleAndCancelNullGuards() {
        ReminderScheduler.rescheduleAllReminders(null);
        ReminderScheduler.cancelReminders(null, null);
        ReminderScheduler.scheduleReminder(null, null);
        Task task = new Task(1L, "Test", Category.WORK, "2026-12-03", 9, 1, false);
        ReminderScheduler.scheduleReminder(null, task);
    }

    @Test
    public void parseDbDate_rejectsNonCanonicalAndImpossibleDates() {
        assertNotNull(DateUtils.parseDbDate("2026-12-03"));
        assertNull(DateUtils.parseDbDate("2026-2-5"));
        assertNull(DateUtils.parseDbDate("2026-13-45"));
        assertNull(DateUtils.parseDbDate("2026-02-30"));
        assertNull(DateUtils.parseDbDate("2026-12-03xyz"));
        assertNull(DateUtils.parseDbDate(""));
        assertNull(DateUtils.parseDbDate(null));
    }

    @Test
    public void categoryFromString_trimsWhitespaceAndDefaultsSafely() {
        assertEquals(Category.WORK, Category.fromString("  work "));
        assertEquals(Category.MENTAL_HEALTH, Category.fromString(" Mental Health "));
        assertEquals(Category.OTHERS, Category.fromString(null));
    }

    @Test
    public void databaseHelper_parseTags_handlesNullEmptyWhitespaceAndCaseInsensitiveDedup() {
        assertTrue(DatabaseHelper.parseTags(null).isEmpty());
        assertTrue(DatabaseHelper.parseTags("   ").isEmpty());
        assertTrue(DatabaseHelper.parseTags(", , ").isEmpty());

        List<String> parsed = DatabaseHelper.parseTags(" work , , Study , WORK , study , urgent ");
        assertEquals(Arrays.asList("work", "Study", "urgent"), parsed);

        assertEquals(Arrays.asList("work", "urgent"),
                DatabaseHelper.parseTags(" #work , ##WORK , # , ##urgent "));
    }

    @Test
    public void databaseHelper_serializeTags_handlesNullEmptyWhitespaceAndCaseInsensitiveDedup() {
        assertEquals("", DatabaseHelper.serializeTags(null));
        assertEquals("", DatabaseHelper.serializeTags(Collections.emptyList()));
        assertEquals("", DatabaseHelper.serializeTags(Arrays.asList(null, "", "   ")));

        String serialized = DatabaseHelper.serializeTags(
                Arrays.asList(null, "  ", " Work ", "work", "Urgent", "URGENT", "home"));
        assertEquals("Work,Urgent,home", serialized);

        assertEquals("work,urgent",
                DatabaseHelper.serializeTags(Arrays.asList("#work", "##Work", "###", " #urgent ")));
    }

    @Test
    public void appPreferences_normalizeQuietMinutes_clampsToValidDayBounds() {
        assertEquals(0, AppPreferences.normalizeQuietMinutes(-1));
        assertEquals(0, AppPreferences.normalizeQuietMinutes(-500));
        assertEquals(0, AppPreferences.normalizeQuietMinutes(0));
        assertEquals(420, AppPreferences.normalizeQuietMinutes(420));
        assertEquals(1439, AppPreferences.normalizeQuietMinutes(1439));
        assertEquals(1439, AppPreferences.normalizeQuietMinutes(1440));
        assertEquals(1439, AppPreferences.normalizeQuietMinutes(5000));
    }

    @Test
    public void reminderScheduler_adjustForQuietHours_nullContextReturnsOriginalTimestamp() {
        long ts = 1764756000000L;
        assertEquals(ts, ReminderScheduler.adjustForQuietHours(null, ts));
    }

    // Note: TaskBackupManager.serializeTasksToJson/parseTasksFromJson is tested in
    // DatabaseHelperInstrumentedTest because org.json is stubbed on the JVM without
    // Robolectric or an org.json dependency in app/build.gradle.kts.
}
