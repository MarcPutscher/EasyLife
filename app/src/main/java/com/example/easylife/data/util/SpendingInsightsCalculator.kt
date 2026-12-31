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

data class SpendingInsightsResult(
    val totalExpenses: Double,
    val transactionCount: Int,
    val topMerchants: List<TopMerchantInsight>,
    val categoryTrends: List<CategoryTrendInsight>,
    val weekdayDistribution: List<WeekdaySpendingBar>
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
            if (baselineAvg < 5.0) continue
            val delta = round2(currentMonthly - baselineAvg)
            val deltaPct = round2((delta / baselineAvg) * 100.0)
            if (abs(deltaPct) >= 5.0) {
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
            .take(8)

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
            weekdayDistribution = weekdayBars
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
