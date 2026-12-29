package com.example.easylife

import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.GroupingMode
import com.example.easylife.data.util.HomeViewPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Step14HomeViewStateUnitTest {

    @Test
    fun homeViewPeriod_shiftWrapsAcrossYearBoundaries() {
        val dec2026 = HomeViewPeriod.Month(2026, Calendar.DECEMBER)
        val jan2027 = dec2026.shift(1) as HomeViewPeriod.Month
        assertEquals(2027, jan2027.year)
        assertEquals(Calendar.JANUARY, jan2027.monthZeroBased)
        assertEquals("Januar 2027", jan2027.displayLabel())

        val backToDec = jan2027.shift(-1) as HomeViewPeriod.Month
        assertEquals(2026, backToDec.year)
        assertEquals(Calendar.DECEMBER, backToDec.monthZeroBased)

        val y2026 = HomeViewPeriod.Year(2026)
        assertEquals(HomeViewPeriod.Year(2025), y2026.shift(-1))
        assertEquals(HomeViewPeriod.All, HomeViewPeriod.All.shift(1))
    }

    @Test
    fun homeViewPeriod_toBoundsTicks_returnsNullForAllAndValidRangeForMonth() {
        val (allStart, allEnd) = HomeViewPeriod.All.toBoundsTicks()
        assertNull(allStart)
        assertNull(allEnd)

        val (mStart, mEnd) = HomeViewPeriod.Month(2026, Calendar.MARCH).toBoundsTicks()
        assertTrue(mStart != null && mEnd != null && mEnd > mStart)
    }

    @Test
    fun dateEndOfDayTicks_isStrictlyAfterMidnightSameDay() {
        val cal = Calendar.getInstance().apply { clear(); set(2026, Calendar.JULY, 15, 10, 30, 0) }
        val start = DateTimeUtils.dateToTicks(cal.time)
        val end = DateTimeUtils.dateEndOfDayTicks(cal.time)
        assertTrue(end > start)

        val otherDay = Calendar.getInstance().apply { clear(); set(2026, Calendar.JULY, 16, 0, 0, 0) }
        assertTrue(DateTimeUtils.isSameCalendarDay(cal.time, DateTimeUtils.ticksToDate(end)))
        assertFalse(DateTimeUtils.isSameCalendarDay(cal.time, otherDay.time))
        assertEquals("Zweck", GroupingMode.BY_ZWECK.label)
    }
}
