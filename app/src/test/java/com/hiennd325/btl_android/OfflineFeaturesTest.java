package com.hiennd325.btl_android;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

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
}
