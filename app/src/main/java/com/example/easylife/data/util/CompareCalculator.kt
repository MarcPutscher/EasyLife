package com.example.easylife.data.util

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

data class ComparePeriod(
    val year: Int,
    val monthZeroBased: Int? // null = gesamtes Jahr
) {
    val label: String
        get() = if (monthZeroBased != null) {
            "${DateTimeUtils.GERMAN_MONTH_NAMES[monthZeroBased]} $year"
        } else {
            "Jahr $year"
        }

    val shortLabel: String
        get() = if (monthZeroBased != null) {
            "${DateTimeUtils.GERMAN_MONTH_NAMES[monthZeroBased].take(3)} $year"
        } else {
            "$year"
        }
}

data class CompareZweckDiffItem(
    val zweckName: String,
    val valueA: Double,
    val valueB: Double,
    val signedDiff: Double,
    val sharePercentA: Float = 0f,
    val sharePercentB: Float = 0f
)

data class CompareMetricRow(
    val title: String,
    val valueA: Double,
    val valueB: Double,
    val signedDiff: Double,
    val absDiff: Double,
    val barFractionA: Float,
    val barFractionB: Float,
    val isSummaryRow: Boolean = false,
    val bucket: BalanceBucket? = null,
    val zweckDetails: List<CompareZweckDiffItem> = emptyList()
)

data class MonthlyTrendPoint(
    val monthZeroBased: Int,
    val monthShort: String,
    val incomeTotal: Double,
    val expenseAbsTotal: Double,
    val restgeld: Double
)

data class CompareResult(
    val periodA: ComparePeriod,
    val periodB: ComparePeriod,
    val isSwitched: Boolean,
    val rows: List<CompareMetricRow>
)

/**
 * 1:1 Port der Vergleichslogik aus Compare_PageModel.cs:
 * Vergleicht alle 10 Kennzahlen (6 Eimer + Rest Konto + Rest Bar + Rest Briefumschlag + Gesamt-Restgeld)
 * inkl. umschaltbarer Differenzrichtung (isSwitched: A-B vs B-A) und Zweck-Detailvergleich mit Anteilen.
 */
object CompareCalculator {

    fun normalizeZweckName(raw: String?): String {
        return raw?.substringBefore(':')?.trim().orEmpty()
    }

    fun matchesZweck(txZweck: String?, targetZweck: String): Boolean {
        val left = normalizeZweckName(txZweck)
        val right = normalizeZweckName(targetZweck)
        return left.isNotEmpty() && left.equals(right, ignoreCase = true)
    }

    fun resolveNormalizedZweckeForRow(profile: Balanceprofile, row: CompareMetricRow): Set<String> {
        val rawReasons = row.bucket?.let { bucket ->
            profile.reasonsForBucket(bucket)
        } ?: when (row.title) {
            "Rest Konto" -> profile.reasonsForBucket(BalanceBucket.OUTCOME_ACCOUNT) +
                profile.reasonsForBucket(BalanceBucket.INCOME_ACCOUNT)
            "Rest Bar" -> profile.reasonsForBucket(BalanceBucket.OUTCOME_CASH) +
                profile.reasonsForBucket(BalanceBucket.INCOME_CASH)
            "Rest Briefumschlag" -> profile.reasonsForBucket(BalanceBucket.LETTER_OUTCOME) +
                profile.reasonsForBucket(BalanceBucket.LETTER_INCOME)
            else -> profile.reasonsForBucket(BalanceBucket.OUTCOME_ACCOUNT) +
                profile.reasonsForBucket(BalanceBucket.INCOME_ACCOUNT) +
                profile.reasonsForBucket(BalanceBucket.OUTCOME_CASH) +
                profile.reasonsForBucket(BalanceBucket.INCOME_CASH)
        }
        return rawReasons
            .map { normalizeZweckName(it) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun round2(v: Double): Double {
        val r = (v * 100.0).roundToLong() / 100.0
        return if (abs(r) < 0.0001) 0.0 else r
    }

    fun compare(
        periodA: ComparePeriod,
        resultA: BalanceCalculationResult,
        periodB: ComparePeriod,
        resultB: BalanceCalculationResult,
        isSwitched: Boolean = false
    ): CompareResult {
        fun buildDetails(
            itemsA: List<BalanceZweckItem>,
            itemsB: List<BalanceZweckItem>
        ): List<CompareZweckDiffItem> {
            val mapA = itemsA.groupBy { normalizeZweckName(it.zweckName) }
                .mapValues { (_, list) -> list.sumOf { it.sum } }
            val mapB = itemsB.groupBy { normalizeZweckName(it.zweckName) }
                .mapValues { (_, list) -> list.sumOf { it.sum } }
            val allNames = (mapA.keys + mapB.keys).filter { it.isNotEmpty() }.sorted()
            val totalAbsA = allNames.sumOf { abs(mapA[it] ?: 0.0) }
            val totalAbsB = allNames.sumOf { abs(mapB[it] ?: 0.0) }

            return allNames.map { name ->
                val zA = round2(mapA[name] ?: 0.0)
                val zB = round2(mapB[name] ?: 0.0)
                val zDiff = round2(if (!isSwitched) (zA - zB) else (zB - zA))
                val pctA = if (totalAbsA > 0.0) ((abs(zA) / totalAbsA) * 100.0).toFloat() else 0f
                val pctB = if (totalAbsB > 0.0) ((abs(zB) / totalAbsB) * 100.0).toFloat() else 0f
                CompareZweckDiffItem(
                    zweckName = name,
                    valueA = zA,
                    valueB = zB,
                    signedDiff = zDiff,
                    sharePercentA = pctA,
                    sharePercentB = pctB
                )
            }
        }

        fun buildRow(
            title: String,
            valA: Double,
            valB: Double,
            isSummaryRow: Boolean = false,
            bucket: BalanceBucket? = null,
            itemsA: List<BalanceZweckItem> = emptyList(),
            itemsB: List<BalanceZweckItem> = emptyList()
        ): CompareMetricRow {
            val a = round2(valA)
            val b = round2(valB)
            val diff = round2(if (!isSwitched) (a - b) else (b - a))
            val maxAbs = max(abs(a), abs(b))
            val fracA = if (maxAbs > 0.0) (abs(a) / maxAbs).toFloat().coerceIn(0f, 1f) else 0f
            val fracB = if (maxAbs > 0.0) (abs(b) / maxAbs).toFloat().coerceIn(0f, 1f) else 0f

            return CompareMetricRow(
                title = title,
                valueA = a,
                valueB = b,
                signedDiff = diff,
                absDiff = round2(abs(diff)),
                barFractionA = fracA,
                barFractionB = fracB,
                isSummaryRow = isSummaryRow,
                bucket = bucket,
                zweckDetails = buildDetails(itemsA, itemsB)
            )
        }

        val rows = listOf(
            buildRow(
                title = "Ausgaben Konto",
                valA = resultA.outcomeAccount.total,
                valB = resultB.outcomeAccount.total,
                bucket = BalanceBucket.OUTCOME_ACCOUNT,
                itemsA = resultA.outcomeAccount.items,
                itemsB = resultB.outcomeAccount.items
            ),
            buildRow(
                title = "Einnahmen Konto",
                valA = resultA.incomeAccount.total,
                valB = resultB.incomeAccount.total,
                bucket = BalanceBucket.INCOME_ACCOUNT,
                itemsA = resultA.incomeAccount.items,
                itemsB = resultB.incomeAccount.items
            ),
            buildRow(
                title = "Rest Konto",
                valA = resultA.restKonto,
                valB = resultB.restKonto,
                isSummaryRow = true,
                itemsA = resultA.outcomeAccount.items + resultA.incomeAccount.items,
                itemsB = resultB.outcomeAccount.items + resultB.incomeAccount.items
            ),
            buildRow(
                title = "Barausgaben",
                valA = resultA.outcomeCash.total,
                valB = resultB.outcomeCash.total,
                bucket = BalanceBucket.OUTCOME_CASH,
                itemsA = resultA.outcomeCash.items,
                itemsB = resultB.outcomeCash.items
            ),
            buildRow(
                title = "Bareinnahmen",
                valA = resultA.incomeCash.total,
                valB = resultB.incomeCash.total,
                bucket = BalanceBucket.INCOME_CASH,
                itemsA = resultA.incomeCash.items,
                itemsB = resultB.incomeCash.items
            ),
            buildRow(
                title = "Rest Bar",
                valA = resultA.restBar,
                valB = resultB.restBar,
                isSummaryRow = true,
                itemsA = resultA.outcomeCash.items + resultA.incomeCash.items,
                itemsB = resultB.outcomeCash.items + resultB.incomeCash.items
            ),
            buildRow(
                title = "Ausgaben Briefumschlag",
                valA = resultA.letterOutcome.total,
                valB = resultB.letterOutcome.total,
                bucket = BalanceBucket.LETTER_OUTCOME,
                itemsA = resultA.letterOutcome.items,
                itemsB = resultB.letterOutcome.items
            ),
            buildRow(
                title = "Einnahmen Briefumschlag",
                valA = resultA.letterIncome.total,
                valB = resultB.letterIncome.total,
                bucket = BalanceBucket.LETTER_INCOME,
                itemsA = resultA.letterIncome.items,
                itemsB = resultB.letterIncome.items
            ),
            buildRow(
                title = "Rest Briefumschlag",
                valA = resultA.restBriefumschlag,
                valB = resultB.restBriefumschlag,
                isSummaryRow = true,
                itemsA = resultA.letterOutcome.items + resultA.letterIncome.items,
                itemsB = resultB.letterOutcome.items + resultB.letterIncome.items
            ),
            buildRow(
                title = "Restgeld (Gesamt)",
                valA = resultA.gesamtRestgeld,
                valB = resultB.gesamtRestgeld,
                isSummaryRow = true,
                itemsA = resultA.outcomeAccount.items + resultA.incomeAccount.items +
                    resultA.outcomeCash.items + resultA.incomeCash.items,
                itemsB = resultB.outcomeAccount.items + resultB.incomeAccount.items +
                    resultB.outcomeCash.items + resultB.incomeCash.items
            )
        )

        return CompareResult(
            periodA = periodA,
            periodB = periodB,
            isSwitched = isSwitched,
            rows = rows
        )
    }

    fun toMonthlyTrendPoint(monthZeroBased: Int, calc: BalanceCalculationResult): MonthlyTrendPoint {
        val income = round2(calc.incomeAccount.total + calc.incomeCash.total)
        val expenseAbs = round2(abs(calc.outcomeAccount.total + calc.outcomeCash.total))
        return MonthlyTrendPoint(
            monthZeroBased = monthZeroBased,
            monthShort = DateTimeUtils.GERMAN_MONTH_NAMES[monthZeroBased].take(3),
            incomeTotal = income,
            expenseAbsTotal = expenseAbs,
            restgeld = round2(calc.gesamtRestgeld)
        )
    }
}
