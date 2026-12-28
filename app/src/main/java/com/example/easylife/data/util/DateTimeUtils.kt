package com.example.easylife.data.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeUtils {

    // .NET DateTime Ticks (1 tick = 100 ns) offset to Unix Epoch (1970-01-01)
    const val TICKS_AT_EPOCH = 621_355_968_000_000_000L
    const val TICKS_PER_MILLISECOND = 10_000L

    private val datumanzeigeFormatter = SimpleDateFormat("EEEE, d.M.yyyy", Locale.GERMAN)
    private val displayFormatter = SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN)

    fun getTodayEndTicks(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val epochMs = calendar.timeInMillis
        return epochMsToTicks(epochMs)
    }

    fun ticksToEpochMs(ticks: Long): Long {
        return (ticks - TICKS_AT_EPOCH) / TICKS_PER_MILLISECOND
    }

    fun epochMsToTicks(epochMs: Long): Long {
        return TICKS_AT_EPOCH + (epochMs * TICKS_PER_MILLISECOND)
    }

    fun dateToTicks(date: Date): Long {
        val calendar = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return epochMsToTicks(calendar.timeInMillis)
    }

    fun dateEndOfDayTicks(date: Date): Long {
        val calendar = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return epochMsToTicks(calendar.timeInMillis)
    }

    fun isSameCalendarDay(a: Date, b: Date): Boolean {
        val calA = Calendar.getInstance().apply { time = a }
        val calB = Calendar.getInstance().apply { time = b }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun ticksToDate(ticks: Long): Date {
        return Date(ticksToEpochMs(ticks))
    }

    fun formatDatumanzeige(date: Date): String {
        return datumanzeigeFormatter.format(date)
    }

    fun ticksToFormattedString(ticks: Long?): String {
        if (ticks == null || ticks <= 0) return ""
        val epochMs = ticksToEpochMs(ticks)
        return displayFormatter.format(Date(epochMs))
    }

    fun generateRecurringDates(
        startDate: Date,
        intervalType: String,
        speziell: String?,
        count: Int
    ): List<Date> {
        val dates = mutableListOf<Date>()
        val startCal = Calendar.getInstance().apply {
            time = startDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val totalCount = if (count <= 0) 1 else count

        when (intervalType.lowercase(Locale.GERMAN)) {
            "jeden tag", "täglich" -> {
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.DAY_OF_YEAR, i)
                    dates.add(cal.time)
                }
            }
            "jede woche", "wöchentlich" -> {
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.WEEK_OF_YEAR, i)
                    dates.add(cal.time)
                }
            }
            "jeden monat", "monatlich" -> {
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.MONTH, i)
                    dates.add(cal.time)
                }
            }
            "jedes jahr", "jährlich" -> {
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.YEAR, i)
                    dates.add(cal.time)
                }
            }
            "spezielle tage" -> {
                val selectedDays = parseDaysFromSpeziell(speziell)
                if (selectedDays.isEmpty()) {
                    dates.add(startCal.time)
                } else {
                    val startDow = startCal.get(Calendar.DAY_OF_WEEK)
                    val anchorDates = mutableListOf<Calendar>()
                    for (targetDow in selectedDays) {
                        var diff = targetDow - startDow
                        if (diff < 0) diff += 7
                        val anchor = startCal.clone() as Calendar
                        anchor.add(Calendar.DAY_OF_YEAR, diff)
                        anchorDates.add(anchor)
                    }
                    anchorDates.sortBy { it.timeInMillis }

                    val cycles = (totalCount + anchorDates.size - 1) / anchorDates.size
                    for (w in 0 until cycles) {
                        for (anchor in anchorDates) {
                            if (dates.size < totalCount) {
                                val cal = anchor.clone() as Calendar
                                cal.add(Calendar.WEEK_OF_YEAR, w)
                                dates.add(cal.time)
                            }
                        }
                    }
                }
            }
            "spezielle wochen" -> {
                val stepWeeks = when (speziell) {
                    "derselbe Tag in jeder zweiten Woche" -> 2
                    "derselbe Tag in jeder dritten Woche" -> 3
                    "derselbe Tag in jeder vierten Woche" -> 4
                    else -> 1
                }
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.WEEK_OF_YEAR, i * stepWeeks)
                    dates.add(cal.time)
                }
            }
            "spezielle monate" -> {
                val selectedMonths = parseMonthsFromSpeziell(speziell)
                if (selectedMonths.isEmpty()) {
                    dates.add(startCal.time)
                } else {
                    val startMonth = startCal.get(Calendar.MONTH)
                    val anchorDates = mutableListOf<Calendar>()
                    for (targetMonth in selectedMonths) {
                        var diff = targetMonth - startMonth
                        if (diff < 0) diff += 12
                        val anchor = startCal.clone() as Calendar
                        anchor.add(Calendar.MONTH, diff)
                        anchorDates.add(anchor)
                    }
                    anchorDates.sortBy { it.timeInMillis }

                    val cycles = (totalCount + anchorDates.size - 1) / anchorDates.size
                    for (w in 0 until cycles) {
                        for (anchor in anchorDates) {
                            if (dates.size < totalCount) {
                                val cal = anchor.clone() as Calendar
                                cal.add(Calendar.YEAR, w)
                                dates.add(cal.time)
                            }
                        }
                    }
                }
            }
            "spezielle jahre" -> {
                val stepYears = when (speziell) {
                    "derselbe Tag in jedem zweitem Jahr" -> 2
                    "derselbe Tag in jedem drittem Jahr" -> 3
                    "derselbe Tag in jedem viertem Jahr" -> 4
                    "derselbe Tag in jedem fünftem Jahr" -> 5
                    else -> 1
                }
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.YEAR, i * stepYears)
                    dates.add(cal.time)
                }
            }
            else -> {
                for (i in 0 until totalCount) {
                    val cal = startCal.clone() as Calendar
                    cal.add(Calendar.MONTH, i)
                    dates.add(cal.time)
                }
            }
        }

        return dates
    }

    fun generateRecurringDatesUntilEndDate(
        startDate: Date,
        endDate: Date,
        intervalType: String,
        speziell: String?
    ): List<Date> {
        val dates = mutableListOf<Date>()
        val startCal = Calendar.getInstance().apply {
            time = startDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            time = endDate
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        var currentCal = startCal.clone() as Calendar

        val (stepUnit, stepValue) = when (intervalType.lowercase(Locale.GERMAN)) {
            "jeden tag", "täglich" -> Pair(Calendar.DAY_OF_YEAR, 1)
            "jede woche", "wöchentlich" -> Pair(Calendar.WEEK_OF_YEAR, 1)
            "jeden monat", "monatlich" -> Pair(Calendar.MONTH, 1)
            "jedes jahr", "jährlich" -> Pair(Calendar.YEAR, 1)
            "spezielle wochen" -> {
                val weeks = when (speziell) {
                    "derselbe Tag in jeder zweiten Woche" -> 2
                    "derselbe Tag in jeder dritten Woche" -> 3
                    "derselbe Tag in jeder vierten Woche" -> 4
                    else -> 1
                }
                Pair(Calendar.WEEK_OF_YEAR, weeks)
            }
            "spezielle jahre" -> {
                val years = when (speziell) {
                    "derselbe Tag in jedem zweitem Jahr" -> 2
                    "derselbe Tag in jedem drittem Jahr" -> 3
                    "derselbe Tag in jedem viertem Jahr" -> 4
                    "derselbe Tag in jedem fünftem Jahr" -> 5
                    else -> 1
                }
                Pair(Calendar.YEAR, years)
            }
            else -> Pair(Calendar.MONTH, 1)
        }

        while (currentCal.timeInMillis <= endCal.timeInMillis) {
            dates.add(currentCal.time)
            val nextCal = currentCal.clone() as Calendar
            nextCal.add(stepUnit, stepValue)
            if (nextCal.timeInMillis <= currentCal.timeInMillis) break
            currentCal = nextCal
        }

        return if (dates.isEmpty()) listOf(startDate) else dates
    }

    private fun parseDaysFromSpeziell(speziell: String?): List<Int> {
        if (speziell.isNullOrBlank()) return emptyList()
        val tokens = speziell.split(" , ").map { it.trim() }
        val result = mutableListOf<Int>()
        tokens.forEach { token ->
            when (token) {
                "So" -> result.add(Calendar.SUNDAY)
                "Mo" -> result.add(Calendar.MONDAY)
                "Di" -> result.add(Calendar.TUESDAY)
                "Mi" -> result.add(Calendar.WEDNESDAY)
                "Do" -> result.add(Calendar.THURSDAY)
                "Fr" -> result.add(Calendar.FRIDAY)
                "Sa" -> result.add(Calendar.SATURDAY)
            }
        }
        return result
    }

    private fun parseMonthsFromSpeziell(speziell: String?): List<Int> {
        if (speziell.isNullOrBlank()) return emptyList()
        val tokens = speziell.split(" , ").map { it.trim() }
        val result = mutableListOf<Int>()
        tokens.forEach { token ->
            when (token) {
                "Jan" -> result.add(Calendar.JANUARY)
                "Feb" -> result.add(Calendar.FEBRUARY)
                "Mär", "Mrz", "Mar" -> result.add(Calendar.MARCH)
                "Apr" -> result.add(Calendar.APRIL)
                "Mai" -> result.add(Calendar.MAY)
                "Jun" -> result.add(Calendar.JUNE)
                "Jul" -> result.add(Calendar.JULY)
                "Aug" -> result.add(Calendar.AUGUST)
                "Sep" -> result.add(Calendar.SEPTEMBER)
                "Okt" -> result.add(Calendar.OCTOBER)
                "Nov" -> result.add(Calendar.NOVEMBER)
                "Dez" -> result.add(Calendar.DECEMBER)
            }
        }
        return result
    }

    /**
     * Berechnet (startTicks, endTicks) inklusiv für einen Monat (monthZeroBased = 0..11)
     * oder das gesamte Jahr (monthZeroBased = null).
     */
    fun periodBoundsTicks(year: Int, monthZeroBased: Int?): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased ?: Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased ?: Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return Pair(epochMsToTicks(startCal.timeInMillis), epochMsToTicks(endCal.timeInMillis))
    }

    val GERMAN_MONTH_NAMES = listOf(
        "Januar", "Februar", "März", "April", "Mai", "Juni",
        "Juli", "August", "September", "Oktober", "November", "Dezember"
    )
}
