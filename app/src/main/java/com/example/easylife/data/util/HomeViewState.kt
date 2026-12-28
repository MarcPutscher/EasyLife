package com.example.easylife.data.util

import java.util.Calendar
import java.util.Date

enum class GroupingMode(val label: String) {
    BY_DATE("Datum"),
    BY_ZWECK("Zweck")
}

sealed class HomeViewPeriod {
    data object All : HomeViewPeriod()
    data class Year(val year: Int) : HomeViewPeriod()
    data class Month(val year: Int, val monthZeroBased: Int) : HomeViewPeriod()

    fun displayLabel(): String = when (this) {
        All -> "Alle Zeiträume"
        is Year -> "Jahr $year"
        is Month -> "${DateTimeUtils.GERMAN_MONTH_NAMES[monthZeroBased]} $year"
    }

    fun toBoundsTicks(): Pair<Long?, Long?> = when (this) {
        All -> Pair(null, null)
        is Year -> DateTimeUtils.periodBoundsTicks(year, null)
        is Month -> DateTimeUtils.periodBoundsTicks(year, monthZeroBased)
    }

    fun shift(delta: Int): HomeViewPeriod = when (this) {
        All -> All
        is Year -> Year(year + delta)
        is Month -> {
            val cal = Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthZeroBased)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, delta)
            }
            Month(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        }
    }

    companion object {
        fun currentMonth(now: Date = Date()): Month {
            val cal = Calendar.getInstance().apply { time = now }
            return Month(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        }

        fun currentYear(now: Date = Date()): Year {
            val cal = Calendar.getInstance().apply { time = now }
            return Year(cal.get(Calendar.YEAR))
        }
    }
}
