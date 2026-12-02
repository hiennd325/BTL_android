package com.hiennd325.btl_android;

import com.hiennd325.btl_android.util.DateUtils;

import org.junit.Test;

import java.util.Calendar;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class DateUtilsUnitTest {

    private Date createDate(int year, int month, int day) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(year, month, day, 0, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    @Test
    public void formatDbDate_formatsIsoDate() {
        Date date = createDate(2026, Calendar.DECEMBER, 26);
        assertEquals("2026-12-26", DateUtils.formatDbDate(date));

        Date singleDigit = createDate(2026, Calendar.JANUARY, 5);
        assertEquals("2026-01-05", DateUtils.formatDbDate(singleDigit));
    }

    @Test
    public void parseDbDate_validDate_returnsMatchingDate() {
        Date parsed = DateUtils.parseDbDate("2026-12-26");
        assertNotNull(parsed);
        assertEquals("2026-12-26", DateUtils.formatDbDate(parsed));

        Calendar cal = Calendar.getInstance();
        cal.setTime(parsed);
        assertEquals(2026, cal.get(Calendar.YEAR));
        assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH));
        assertEquals(26, cal.get(Calendar.DAY_OF_MONTH));
    }

    @Test
    public void parseDbDate_nullEmptyOrInvalid_returnsNull() {
        assertNull(DateUtils.parseDbDate(null));
        assertNull(DateUtils.parseDbDate(""));
        assertNull(DateUtils.parseDbDate("26/12/2026"));
        assertNull(DateUtils.parseDbDate("not-a-date"));
    }

    @Test
    public void formatHeaderDate_formatsDayAndShortMonth() {
        assertEquals("26 Dec", DateUtils.formatHeaderDate(createDate(2026, Calendar.DECEMBER, 26)));
        assertEquals("5 Jan", DateUtils.formatHeaderDate(createDate(2026, Calendar.JANUARY, 5)));
    }

    @Test
    public void formatDisplayDate_formatsFullDisplayDate() {
        // 2026-12-26 is a Saturday
        assertEquals("Sat, 26 Dec 2026", DateUtils.formatDisplayDate(createDate(2026, Calendar.DECEMBER, 26)));
        // 2026-01-05 is a Monday
        assertEquals("Mon, 5 Jan 2026", DateUtils.formatDisplayDate(createDate(2026, Calendar.JANUARY, 5)));
    }

    @Test
    public void formatDayName_formatsShortWeekday() {
        assertEquals("Sat", DateUtils.formatDayName(createDate(2026, Calendar.DECEMBER, 26)));
        assertEquals("Mon", DateUtils.formatDayName(createDate(2026, Calendar.JANUARY, 5)));
    }

    @Test
    public void formatDayNumber_formatsUnpaddedDayOfMonth() {
        assertEquals("26", DateUtils.formatDayNumber(createDate(2026, Calendar.DECEMBER, 26)));
        assertEquals("5", DateUtils.formatDayNumber(createDate(2026, Calendar.JANUARY, 5)));
    }
}
