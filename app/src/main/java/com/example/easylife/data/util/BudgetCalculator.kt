package com.example.easylife.data.util

import com.example.easylife.data.dao.ZweckAggregateRow
import com.example.easylife.data.entity.BudgetEntity
import kotlin.math.abs
import kotlin.math.roundToLong

enum class BudgetHealth {
    OK,       // < 80%
    WARNING,  // 80%..100%
    EXCEEDED  // > 100%
}

data class EvaluatedBudget(
    val entity: BudgetEntity,
    val name: String,
    val goal: Double,
    val spent: Double,
    val remaining: Double,
    val progressFraction: Float,
    val percentInt: Int,
    val excludedReasons: List<String>,
    val health: BudgetHealth
) {
    val isMonthBudget: Boolean get() = name.equals(BudgetConverter.MONTH_BUDGET_NAME, ignoreCase = true)
}

/**
 * 1:1 Port von Budget_Konverter (Services/Financial_Book/BudgetService.cs)
 * Serialisiert Gründe mit '+' als Trennzeichen ("Miete+Strom") bzw. "leer" wenn leer.
 */
object BudgetConverter {
    const val MONTH_BUDGET_NAME = "Monat"
    const val EMPTY_SENTINEL = "leer"

    fun serializeReasons(reasons: List<String>): String {
        val cleaned = reasons.map { it.trim() }.filter { it.isNotEmpty() && !it.equals(EMPTY_SENTINEL, ignoreCase = true) }.distinct()
        return if (cleaned.isEmpty()) EMPTY_SENTINEL else cleaned.joinToString("+")
    }

    fun deserializeReasons(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('+')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(EMPTY_SENTINEL, ignoreCase = true) }
            .distinct()
    }
}

object BudgetEvaluator {

    private fun round2(v: Double): Double {
        val r = (v * 100.0).roundToLong() / 100.0
        return if (abs(r) < 0.0001) 0.0 else r
    }

    /**
     * Wertet alle Budgets anhand der Monats-Ausgaben (Hauptkonto, Saldo_Visibility=1, Betrag < 0) aus:
     * - "Monat": Summe aller Ausgaben abzüglich der in Name_Of_Enabled_Reasons ausgeschlossenen Zwecke
     * - Zweck-Budget: Summe aller Ausgaben für exakt diesen Zweck
     */
    fun evaluateAll(
        budgets: List<BudgetEntity>,
        monthlyExpenseAggregates: List<ZweckAggregateRow>
    ): List<EvaluatedBudget> {
        val byZweck = monthlyExpenseAggregates.associateBy { it.zweck.substringBefore(':').trim() }

        return budgets.map { budget ->
            val name = budget.name?.trim() ?: ""
            val goal = round2(budget.goal ?: 0.0)
            val excluded = if (name.equals(BudgetConverter.MONTH_BUDGET_NAME, ignoreCase = true)) {
                BudgetConverter.deserializeReasons(budget.nameOfEnabledReasons)
            } else {
                emptyList()
            }

            val spent = if (name.equals(BudgetConverter.MONTH_BUDGET_NAME, ignoreCase = true)) {
                val excludedSet = excluded.map { it.lowercase() }.toSet()
                round2(
                    monthlyExpenseAggregates
                        .filter { it.zweck.substringBefore(':').trim().lowercase() !in excludedSet }
                        .sumOf { abs(it.totalAmount) }
                )
            } else {
                round2(abs(byZweck[name]?.totalAmount ?: 0.0))
            }

            val remaining = round2(goal - spent)
            val rawRatio = if (goal > 0.0) spent / goal else if (spent > 0.0) 1.0 else 0.0
            val health = when {
                goal > 0.0 && spent > goal -> BudgetHealth.EXCEEDED
                goal > 0.0 && rawRatio >= 0.80 -> BudgetHealth.WARNING
                else -> BudgetHealth.OK
            }

            EvaluatedBudget(
                entity = budget.copy(current = spent),
                name = name,
                goal = goal,
                spent = spent,
                remaining = remaining,
                progressFraction = rawRatio.toFloat().coerceIn(0f, 1f),
                percentInt = (rawRatio * 100.0).roundToLong().toInt().coerceAtLeast(0),
                excludedReasons = excluded,
                health = health
            )
        }
    }
}
