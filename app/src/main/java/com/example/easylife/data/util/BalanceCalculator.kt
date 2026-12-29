package com.example.easylife.data.util

import com.example.easylife.data.dao.ZweckAggregateRow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class BalanceZweckItem(
    val zweckName: String,
    val count: Int,
    val sum: Double
)

data class BalanceBucketSummary(
    val bucket: BalanceBucket,
    val totalLabel: String,
    val items: List<BalanceZweckItem>,
    val total: Double
) {
    val isVisible: Boolean get() = items.isNotEmpty()
}

data class BalanceCalculationResult(
    val outcomeAccount: BalanceBucketSummary,
    val incomeAccount: BalanceBucketSummary,
    val outcomeCash: BalanceBucketSummary,
    val incomeCash: BalanceBucketSummary,
    val letterOutcome: BalanceBucketSummary,
    val letterIncome: BalanceBucketSummary,
    val restKonto: Double,
    val restBar: Double,
    val restBriefumschlag: Double,
    val gesamtRestgeld: Double,
    val totalTransactionCount: Int
) {
    val isEmpty: Boolean
        get() = !outcomeAccount.isVisible &&
            !incomeAccount.isVisible &&
            !outcomeCash.isVisible &&
            !incomeCash.isVisible &&
            !letterOutcome.isVisible &&
            !letterIncome.isVisible

    val showRestKonto: Boolean get() = outcomeAccount.isVisible || incomeAccount.isVisible
    val showRestBar: Boolean get() = outcomeCash.isVisible || incomeCash.isVisible
    val showRestBriefumschlag: Boolean get() = letterOutcome.isVisible || letterIncome.isVisible
}

/**
 * 1:1 Port der Bilanz-Berechnung aus Balance_PageModel.cs:
 * - Gruppiert SQL-Summen nach den 6 aktiven Eimern des Bilanzprofils (Ignore wird ignoriert).
 * - Rest Konto = Outcome_Account + Income_Account
 * - Rest Bar = Outcome_Cash + Income_Cash
 * - Rest Briefumschlag = Letter_Outcome + Letter_Income
 * - Gesamt-Restgeld = Rest Konto + Rest Bar (Briefumschlag explizit ausgeschlossen: if (g != 4 && g != 5))
 */
object BalanceCalculator {

    private fun round2(value: Double): Double {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (abs(rounded) < 0.0001) 0.0 else rounded
    }

    fun formatEuro(amount: Double): String {
        val safe = round2(amount)
        return String.format(Locale.GERMANY, "%.2f €", safe)
    }

    fun calculate(
        profile: Balanceprofile,
        aggregates: List<ZweckAggregateRow>
    ): BalanceCalculationResult {
        val byZweck = aggregates.associateBy { it.zweck.substringBefore(':').trim() }

        fun buildBucket(bucket: BalanceBucket, totalLabel: String): BalanceBucketSummary {
            val cleanReasons = profile.reasonsForBucket(bucket)
                .map { it.substringBefore(':').trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()

            val items = mutableListOf<BalanceZweckItem>()
            var sum = 0.0
            for (reason in cleanReasons) {
                val row = byZweck[reason]
                if (row != null && row.count > 0) {
                    val itemSum = round2(row.totalAmount)
                    items.add(BalanceZweckItem(zweckName = reason, count = row.count, sum = itemSum))
                    sum += row.totalAmount
                }
            }
            return BalanceBucketSummary(
                bucket = bucket,
                totalLabel = totalLabel,
                items = items,
                total = round2(sum)
            )
        }

        val outcomeAccount = buildBucket(BalanceBucket.OUTCOME_ACCOUNT, "Ausgaben Konto Gesamt")
        val incomeAccount = buildBucket(BalanceBucket.INCOME_ACCOUNT, "Einnahmen Konto Gesamt")
        val outcomeCash = buildBucket(BalanceBucket.OUTCOME_CASH, "Barausgaben Gesamt")
        val incomeCash = buildBucket(BalanceBucket.INCOME_CASH, "Bareinnahmen Gesamt")
        val letterOutcome = buildBucket(BalanceBucket.LETTER_OUTCOME, "Ausgaben Briefumschlag Gesamt")
        val letterIncome = buildBucket(BalanceBucket.LETTER_INCOME, "Einnahmen Briefumschlag Gesamt")

        val restKonto = round2(outcomeAccount.total + incomeAccount.total)
        val restBar = round2(outcomeCash.total + incomeCash.total)
        val restBriefumschlag = round2(letterOutcome.total + letterIncome.total)

        // Exakt wie Balance_PageModel.cs Zeile 602: Briefumschlag (g=4,5) zählt NICHT ins Gesamt-Restgeld!
        val gesamtRestgeld = round2(restKonto + restBar)

        val totalCount = listOf(
            outcomeAccount, incomeAccount, outcomeCash, incomeCash, letterOutcome, letterIncome
        ).sumOf { bucket -> bucket.items.sumOf { it.count } }

        return BalanceCalculationResult(
            outcomeAccount = outcomeAccount,
            incomeAccount = incomeAccount,
            outcomeCash = outcomeCash,
            incomeCash = incomeCash,
            letterOutcome = letterOutcome,
            letterIncome = letterIncome,
            restKonto = restKonto,
            restBar = restBar,
            restBriefumschlag = restBriefumschlag,
            gesamtRestgeld = gesamtRestgeld,
            totalTransactionCount = totalCount
        )
    }
}
