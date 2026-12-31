package com.example.easylife.data.util

import com.example.easylife.data.entity.TransaktionEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class InsightsPeriodMode(val label: String) {
    CURRENT_MONTH("Aktueller Monat"),
    LAST_MONTH("Letzter Monat"),
    LAST_6_MONTHS("Letzte 6 Monate"),
    CURRENT_YEAR("Dieses Jahr")
}

data class TopMerchantInsight(
    val key: String,
    val displayName: String,
    val iconKey: String,
    val totalSpent: Double,
    val visitCount: Int,
    val averageSpent: Double,
    val sharePercent: Float,
    val transactions: List<TransaktionEntity>
)

data class CategoryTrendInsight(
    val zweckName: String,
    val currentAmount: Double,
    val baselineMonthlyAvg: Double,
    val deltaAmount: Double,
    val deltaPercent: Double,
    val isHigher: Boolean,
    val transactions: List<TransaktionEntity>
)

data class WeekdaySpendingBar(
    val calendarDayOfWeek: Int,
    val shortLabel: String,
    val totalSpent: Double,
    val count: Int
)

data class TrendTimelineBar(
    val key: String,
    val shortLabel: String,
    val fullLabel: String,
    val amount: Double,
    val count: Int,
    val isForecast: Boolean
)

data class CategoryTimelineForecast(
    val zweckName: String,
    val subtitle: String,
    val unitLabel: String,
    val bars: List<TrendTimelineBar>,
    val slopePerStep: Double,
    val averageHistorical: Double,
    val nextForecastAmount: Double,
    val isRising: Boolean,
    val isFalling: Boolean,
    val trendDirectionLabel: String
)

data class SpendingInsightsResult(
    val totalExpenses: Double,
    val transactionCount: Int,
    val topMerchants: List<TopMerchantInsight>,
    val categoryTrends: List<CategoryTrendInsight>,
    val weekdayDistribution: List<WeekdaySpendingBar>,
    val availableExpenseZwecke: List<String> = emptyList()
)

/**
 * Reine, JVM-testbare Auswertungs-Engine für Top-Händler, 6-Monats-Trends & Wochentagsverteilung.
 * Nutzt die 320+ offline Marken-Erkennungsregeln von [TransactionIconResolver].
 */
object SpendingInsightsCalculator {

    private val germanWeekdayOrder = listOf(
        Calendar.MONDAY to "Mo",
        Calendar.TUESDAY to "Di",
        Calendar.WEDNESDAY to "Mi",
        Calendar.THURSDAY to "Do",
        Calendar.FRIDAY to "Fr",
        Calendar.SATURDAY to "Sa",
        Calendar.SUNDAY to "So"
    )

    fun periodRangeTicks(mode: InsightsPeriodMode, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        return when (mode) {
            InsightsPeriodMode.CURRENT_MONTH -> DateTimeUtils.periodBoundsTicks(year, month)
            InsightsPeriodMode.LAST_MONTH -> {
                val prev = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                DateTimeUtils.periodBoundsTicks(prev.get(Calendar.YEAR), prev.get(Calendar.MONTH))
            }
            InsightsPeriodMode.LAST_6_MONTHS -> {
                val startCal = (cal.clone() as Calendar).apply {
                    add(Calendar.MONTH, -5)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val endBounds = DateTimeUtils.periodBoundsTicks(year, month)
                DateTimeUtils.dateToTicks(startCal.time) to endBounds.second
            }
            InsightsPeriodMode.CURRENT_YEAR -> DateTimeUtils.periodBoundsTicks(year, null)
        }
    }

    /**
     * Liefert das Zeitfenster der 6 vorangegangenen vollen Kalendermonate als Vergleichs-Baseline.
     */
    fun baselineSixMonthsTicks(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MONTH, -6)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return DateTimeUtils.dateToTicks(startCal.time) to DateTimeUtils.dateToTicks(endCal.time)
    }

    fun calculate(
        periodTransactions: List<TransaktionEntity>,
        baselineSixMonthTransactions: List<TransaktionEntity>,
        brandDisplayNameLookup: (TransactionIconType) -> String? = { defaultBrandLabel(it) },
        periodMonthDivisor: Double = 1.0
    ): SpendingInsightsResult {
        val expenses = periodTransactions.mapNotNull { tx ->
            val amt = SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: return@mapNotNull null
            if (amt < -0.005) tx to abs(amt) else null
        }

        val totalExpenses = round2(expenses.sumOf { it.second })

        // 1. Top-Händler (über erkannte Marke oder sauberen Zweck/Notiz-Namen)
        data class MerchantBucket(
            val key: String,
            val displayName: String,
            val iconKey: String,
            var total: Double = 0.0,
            val txs: MutableList<TransaktionEntity> = mutableListOf()
        )

        val merchantBuckets = LinkedHashMap<String, MerchantBucket>()
        for ((tx, absAmt) in expenses) {
            val cleanZweck = tx.zweck?.substringBefore(':')?.trim().orEmpty().ifBlank { "Sonstiges" }
            val resolvedType = TransactionIconResolver.resolve(
                zweck = tx.zweck,
                notiz = tx.notiz,
                isExpense = true
            )
            val (bucketKey, displayName, iconKey) = if (resolvedType.isBrand) {
                Triple(
                    resolvedType.key,
                    brandDisplayNameLookup(resolvedType) ?: defaultBrandLabel(resolvedType),
                    resolvedType.key
                )
            } else {
                Triple(
                    "zweck_${cleanZweck.lowercase(Locale.GERMAN)}",
                    cleanZweck,
                    resolvedType.key
                )
            }
            val bucket = merchantBuckets.getOrPut(bucketKey) {
                MerchantBucket(bucketKey, displayName, iconKey)
            }
            bucket.total += absAmt
            bucket.txs.add(tx)
        }

        val topMerchants = merchantBuckets.values
            .sortedByDescending { it.total }
            .take(10)
            .map { b ->
                val sum = round2(b.total)
                val avg = round2(sum / b.txs.size.coerceAtLeast(1))
                val share = if (totalExpenses > 0.0) ((sum / totalExpenses) * 100.0).toFloat() else 0f
                TopMerchantInsight(
                    key = b.key,
                    displayName = b.displayName,
                    iconKey = b.iconKey,
                    totalSpent = sum,
                    visitCount = b.txs.size,
                    averageSpent = avg,
                    sharePercent = share,
                    transactions = b.txs.sortedByDescending { it.datum ?: 0L }
                )
            }

        // 2. Kategorie-Trends gegen den eigenen 6-Monats-Schnitt
        val currentByZweck = LinkedHashMap<String, Pair<Double, MutableList<TransaktionEntity>>>()
        for ((tx, absAmt) in expenses) {
            val z = tx.zweck?.substringBefore(':')?.trim().orEmpty().ifBlank { "Sonstiges" }
            val entry = currentByZweck.getOrPut(z) { 0.0 to mutableListOf() }
            entry.second.add(tx)
            currentByZweck[z] = (entry.first + absAmt) to entry.second
        }

        val baselineByZweckAndMonth = HashMap<String, MutableMap<String, Double>>()
        val distinctBaselineMonths = HashSet<String>()
        val calTmp = Calendar.getInstance()
        for (tx in baselineSixMonthTransactions) {
            val amt = SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: continue
            if (amt >= -0.005) continue
            val ticks = tx.datum ?: continue
            if (ticks <= 0L) continue
            calTmp.time = DateTimeUtils.ticksToDate(ticks)
            val ym = "${calTmp.get(Calendar.YEAR)}-${calTmp.get(Calendar.MONTH)}"
            distinctBaselineMonths.add(ym)
            val z = tx.zweck?.substringBefore(':')?.trim().orEmpty().ifBlank { "Sonstiges" }
            val mMap = baselineByZweckAndMonth.getOrPut(z) { HashMap() }
            mMap[ym] = (mMap[ym] ?: 0.0) + abs(amt)
        }
        val activeBaselineMonthCount = distinctBaselineMonths.size.coerceAtLeast(1)

        val safeDivisor = periodMonthDivisor.coerceAtLeast(1.0)
        val trends = mutableListOf<CategoryTrendInsight>()
        for ((zweck, pair) in currentByZweck) {
            val currentMonthly = round2(pair.first / safeDivisor)
            val baseSum = baselineByZweckAndMonth[zweck]?.values?.sum() ?: 0.0
            if (baseSum < 1.0) continue
            val baselineAvg = round2(baseSum / activeBaselineMonthCount.toDouble())
            if (baselineAvg < 1.0) continue
            val delta = round2(currentMonthly - baselineAvg)
            val deltaPct = round2((delta / baselineAvg) * 100.0)
            if (abs(deltaPct) >= 2.0 || abs(delta) >= 5.0) {
                trends.add(
                    CategoryTrendInsight(
                        zweckName = zweck,
                        currentAmount = currentMonthly,
                        baselineMonthlyAvg = baselineAvg,
                        deltaAmount = delta,
                        deltaPercent = deltaPct,
                        isHigher = delta > 0.0,
                        transactions = pair.second.sortedByDescending { it.datum ?: 0L }
                    )
                )
            }
        }
        val sortedTrends = trends
            .sortedByDescending { abs(it.deltaAmount) }
            .take(12)

        val availableExpenseZwecke = currentByZweck.entries
            .sortedByDescending { it.value.first }
            .map { it.key }

        // 3. Wochentags-Verteilung (Mo - So)
        val weekdayTotals = HashMap<Int, Double>()
        val weekdayCounts = HashMap<Int, Int>()
        for ((tx, absAmt) in expenses) {
            val ticks = tx.datum ?: continue
            if (ticks <= 0L) continue
            calTmp.time = DateTimeUtils.ticksToDate(ticks)
            val dow = calTmp.get(Calendar.DAY_OF_WEEK)
            weekdayTotals[dow] = (weekdayTotals[dow] ?: 0.0) + absAmt
            weekdayCounts[dow] = (weekdayCounts[dow] ?: 0) + 1
        }

        val weekdayBars = germanWeekdayOrder.map { (dow, short) ->
            WeekdaySpendingBar(
                calendarDayOfWeek = dow,
                shortLabel = short,
                totalSpent = round2(weekdayTotals[dow] ?: 0.0),
                count = weekdayCounts[dow] ?: 0
            )
        }

        return SpendingInsightsResult(
            totalExpenses = totalExpenses,
            transactionCount = expenses.size,
            topMerchants = topMerchants,
            categoryTrends = sortedTrends,
            weekdayDistribution = weekdayBars,
            availableExpenseZwecke = availableExpenseZwecke
        )
    }

    private val germanMonthShort = arrayOf(
        "Jan", "Feb", "Mär", "Apr", "Mai", "Jun",
        "Jul", "Aug", "Sep", "Okt", "Nov", "Dez"
    )

    /**
     * Erstellt ein Balkendiagramm mit dem zeitlichen Verlauf für einen gewählten Zweck
     * (oder alle Ausgaben bei `selectedZweck == null`) inklusive grauer Zukunfts-Prognosebalken
     * auf Basis linearer Trend-Regression über die historischen Werte.
     */
    fun buildCategoryTimelineForecast(
        periodMode: InsightsPeriodMode,
        periodTransactions: List<TransaktionEntity>,
        baselineSixMonthTransactions: List<TransaktionEntity>,
        selectedZweck: String?,
        preferMonthlyInSingleMonth: Boolean = false,
        forecastSteps: Int = 2,
        nowMillis: Long = System.currentTimeMillis()
    ): CategoryTimelineForecast {
        val displayZweck = selectedZweck?.takeIf { it.isNotBlank() } ?: "Alle Ausgaben"

        fun matchesZweck(tx: TransaktionEntity): Boolean {
            if (selectedZweck.isNullOrBlank()) return true
            val z = tx.zweck?.substringBefore(':')?.trim().orEmpty().ifBlank { "Sonstiges" }
            return z.equals(selectedZweck, ignoreCase = true)
        }

        // Alle relevanten Ausgaben dedupliziert über ID (für nahtlosen Mehrmonats-Verlauf)
        val combinedExpenses = (baselineSixMonthTransactions + periodTransactions)
            .distinctBy { if (it.id != 0) "id_${it.id}" else "${it.datum}_${it.betrag}_${it.zweck}_${it.notiz}" }
            .mapNotNull { tx ->
                if (!matchesZweck(tx)) return@mapNotNull null
                val amt = SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: return@mapNotNull null
                if (amt < -0.005) tx to abs(amt) else null
            }

        val periodExpenses = periodTransactions.mapNotNull { tx ->
            if (!matchesZweck(tx)) return@mapNotNull null
            val amt = SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: return@mapNotNull null
            if (amt < -0.005) tx to abs(amt) else null
        }

        val useWeekly = (periodMode == InsightsPeriodMode.CURRENT_MONTH || periodMode == InsightsPeriodMode.LAST_MONTH) &&
            !preferMonthlyInSingleMonth

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val historicalBars = mutableListOf<TrendTimelineBar>()
        val futureLabels = mutableListOf<Pair<String, String>>()
        val unitLabel: String
        val subtitle: String

        if (useWeekly) {
            unitLabel = "Woche"
            val targetCal = (cal.clone() as Calendar).apply {
                if (periodMode == InsightsPeriodMode.LAST_MONTH) add(Calendar.MONTH, -1)
            }
            val monthName = germanMonthShort[targetCal.get(Calendar.MONTH)]
            val year = targetCal.get(Calendar.YEAR)
            subtitle = "Wochenverlauf ($monthName $year) + $forecastSteps Wochen Prognose"

            val weekSums = DoubleArray(4)
            val weekCounts = IntArray(4)
            val tmp = Calendar.getInstance()
            for ((tx, absAmt) in periodExpenses) {
                val ticks = tx.datum ?: continue
                if (ticks <= 0L) continue
                tmp.time = DateTimeUtils.ticksToDate(ticks)
                val day = tmp.get(Calendar.DAY_OF_MONTH)
                val bucket = when {
                    day <= 7 -> 0
                    day <= 14 -> 1
                    day <= 21 -> 2
                    else -> 3
                }
                weekSums[bucket] += absAmt
                weekCounts[bucket] += 1
            }
            val weekTitles = listOf("1.–7.", "8.–14.", "15.–21.", "22.–Ende")
            for (i in 0 until 4) {
                historicalBars += TrendTimelineBar(
                    key = "w_${i + 1}",
                    shortLabel = "W${i + 1}",
                    fullLabel = "Woche ${i + 1} (${weekTitles[i]} $monthName)",
                    amount = round2(weekSums[i]),
                    count = weekCounts[i],
                    isForecast = false
                )
            }
            for (k in 1..forecastSteps.coerceAtLeast(1)) {
                futureLabels += "+W$k" to "Prognose +$k. Woche"
            }
        } else {
            unitLabel = "Mon."
            val monthSlots = mutableListOf<Pair<Int, Int>>() // (year, monthZeroBased)
            when (periodMode) {
                InsightsPeriodMode.CURRENT_MONTH -> {
                    for (offset in -5..0) {
                        val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
                        monthSlots += c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
                    }
                    subtitle = "6-Monats-Verlauf + $forecastSteps Monate Prognose"
                }
                InsightsPeriodMode.LAST_MONTH -> {
                    for (offset in -6..-1) {
                        val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
                        monthSlots += c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
                    }
                    subtitle = "6-Monats-Verlauf + $forecastSteps Monate Prognose"
                }
                InsightsPeriodMode.LAST_6_MONTHS -> {
                    for (offset in -5..0) {
                        val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
                        monthSlots += c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
                    }
                    subtitle = "Letzte 6 Monate + $forecastSteps Monate Prognose"
                }
                InsightsPeriodMode.CURRENT_YEAR -> {
                    val currentYear = cal.get(Calendar.YEAR)
                    val currentMonth = cal.get(Calendar.MONTH)
                    val startMonth = (currentMonth - 5).coerceAtLeast(0)
                    for (m in startMonth..currentMonth) {
                        monthSlots += currentYear to m
                    }
                    subtitle = "Jahresverlauf $currentYear + $forecastSteps Monate Prognose"
                }
            }

            val monthSums = HashMap<Pair<Int, Int>, Double>()
            val monthCounts = HashMap<Pair<Int, Int>, Int>()
            val tmp = Calendar.getInstance()
            for ((tx, absAmt) in combinedExpenses) {
                val ticks = tx.datum ?: continue
                if (ticks <= 0L) continue
                tmp.time = DateTimeUtils.ticksToDate(ticks)
                val key = tmp.get(Calendar.YEAR) to tmp.get(Calendar.MONTH)
                monthSums[key] = (monthSums[key] ?: 0.0) + absAmt
                monthCounts[key] = (monthCounts[key] ?: 0) + 1
            }

            for ((y, m) in monthSlots) {
                val short = germanMonthShort[m]
                historicalBars += TrendTimelineBar(
                    key = "m_${y}_$m",
                    shortLabel = short,
                    fullLabel = "$short $y",
                    amount = round2(monthSums[y to m] ?: 0.0),
                    count = monthCounts[y to m] ?: 0,
                    isForecast = false
                )
            }

            val lastSlot = monthSlots.lastOrNull() ?: (cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH))
            val futureCal = Calendar.getInstance().apply {
                set(lastSlot.first, lastSlot.second, 1, 12, 0, 0)
            }
            for (k in 1..forecastSteps.coerceAtLeast(1)) {
                futureCal.add(Calendar.MONTH, 1)
                val fm = germanMonthShort[futureCal.get(Calendar.MONTH)]
                val fy = futureCal.get(Calendar.YEAR)
                futureLabels += "$fm*" to "$fm $fy (Prognose)"
            }
        }

        // Lineare Regression auf die aktiven historischen Punkte (führende Null-Balken ausklammern)
        val firstNonZeroIdx = historicalBars.indexOfFirst { it.amount > 0.0 }
        val activeValues = if (firstNonZeroIdx >= 0) {
            historicalBars.subList(firstNonZeroIdx, historicalBars.size).map { it.amount }
        } else {
            emptyList()
        }

        val avgHistorical = if (activeValues.isNotEmpty()) {
            round2(activeValues.average())
        } else {
            0.0
        }

        var rawSlope = 0.0
        var lastFitted = avgHistorical
        if (activeValues.size >= 2) {
            val n = activeValues.size
            val meanX = (n - 1) / 2.0
            val meanY = activeValues.average()
            var num = 0.0
            var den = 0.0
            for (i in 0 until n) {
                val dx = i - meanX
                num += dx * (activeValues[i] - meanY)
                den += dx * dx
            }
            rawSlope = if (den > 0.0) num / den else 0.0
            val intercept = meanY - rawSlope * meanX
            lastFitted = (intercept + rawSlope * (n - 1)).coerceAtLeast(0.0)
        } else if (activeValues.size == 1) {
            lastFitted = activeValues[0]
        }

        // Sanfte Dämpfung extremer Steigungen (±35 % vom Schnitt pro Schritt), damit Ausreißer nicht eskalieren
        val maxStepDelta = (avgHistorical * 0.35).coerceAtLeast(5.0)
        val dampedSlope = round2(rawSlope.coerceIn(-maxStepDelta, maxStepDelta))

        val forecastBars = futureLabels.mapIndexed { idx, (short, full) ->
            val step = idx + 1
            val predicted = round2((lastFitted + dampedSlope * step).coerceAtLeast(0.0))
            TrendTimelineBar(
                key = "fc_$step",
                shortLabel = short,
                fullLabel = full,
                amount = predicted,
                count = 0,
                isForecast = true
            )
        }

        val threshold = (avgHistorical * 0.04).coerceAtLeast(2.0)
        val isRising = dampedSlope > threshold
        val isFalling = dampedSlope < -threshold
        val trendLabel = when {
            activeValues.isEmpty() -> "Noch zu wenig Daten für Prognose"
            isRising -> "Steigender Trend (+${FixedCostsCalculator.formatEuro(dampedSlope)}/$unitLabel)"
            isFalling -> "Fallender Trend (${FixedCostsCalculator.formatEuro(dampedSlope)}/$unitLabel)"
            else -> "Stabiler Verlauf (Ø ${FixedCostsCalculator.formatEuro(avgHistorical)}/$unitLabel)"
        }

        return CategoryTimelineForecast(
            zweckName = displayZweck,
            subtitle = subtitle,
            unitLabel = unitLabel,
            bars = historicalBars + forecastBars,
            slopePerStep = dampedSlope,
            averageHistorical = avgHistorical,
            nextForecastAmount = forecastBars.firstOrNull()?.amount ?: 0.0,
            isRising = isRising,
            isFalling = isFalling,
            trendDirectionLabel = trendLabel
        )
    }

    private fun defaultBrandLabel(type: TransactionIconType): String {
        return type.key
            .removePrefix("brand_")
            .split('_')
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.GERMAN) else it.toString() }
            }
    }

    private fun round2(v: Double): Double =
        BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).toDouble()
}
