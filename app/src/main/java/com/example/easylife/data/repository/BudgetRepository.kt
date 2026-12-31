package com.example.easylife.data.repository

import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.BudgetEntity
import com.example.easylife.data.util.AutomationSettingsState
import com.example.easylife.data.util.BudgetAlertEvaluator
import com.example.easylife.data.util.BudgetConverter
import com.example.easylife.data.util.BudgetEvaluator
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.EvaluatedBudget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

sealed class BudgetSaveResult {
    data class Success(val id: Long) : BudgetSaveResult()
    data object DuplicateName : BudgetSaveResult()
    data object InvalidInput : BudgetSaveResult()
}

class BudgetRepository(private val database: EasyLifeDatabase) {

    private val budgetDao = database.budgetDao()
    private val transaktionDao = database.transaktionDao()

    suspend fun getEvaluatedBudgetsForMonth(year: Int, monthZeroBased: Int): List<EvaluatedBudget> =
        withContext(Dispatchers.IO) {
            val budgets = budgetDao.getAll()
            val (startTicks, endTicks) = DateTimeUtils.periodBoundsTicks(year, monthZeroBased)
            val expenses = transaktionDao.getMonthlyBudgetExpensesInRange(startTicks, endTicks)

            // Optionaler Restbudget-Übertrag (Rollover) aus dem Vormonat, ohne das Basis-Ziel in der DB zu verändern
            val rolloverEnabled = AutomationSettingsState.config.value.budgetRolloverEnabled
            val effectiveBudgets = if (rolloverEnabled && budgets.isNotEmpty()) {
                val prevCal = Calendar.getInstance().apply {
                    set(year, monthZeroBased, 1, 0, 0, 0)
                    add(Calendar.MONTH, -1)
                }
                val (prevStart, prevEnd) = DateTimeUtils.periodBoundsTicks(
                    prevCal.get(Calendar.YEAR),
                    prevCal.get(Calendar.MONTH)
                )
                val prevExpenses = transaktionDao.getMonthlyBudgetExpensesInRange(prevStart, prevEnd)
                val prevEvaluated = BudgetEvaluator.evaluateAll(budgets, prevExpenses)
                    .associateBy { it.entity.id }
                budgets.map { b ->
                    val prev = prevEvaluated[b.id]
                    val baseGoal = b.goal ?: 0.0
                    if (prev != null && baseGoal > 0.0) {
                        val roll = BudgetAlertEvaluator.calculateRollover(
                            budgetName = prev.name,
                            baseGoal = baseGoal,
                            previousMonthGoal = prev.goal,
                            previousMonthSpent = prev.spent,
                            rolloverEnabled = true
                        )
                        b.copy(goal = roll.effectiveGoal)
                    } else {
                        b
                    }
                }
            } else {
                budgets
            }

            val evaluated = BudgetEvaluator.evaluateAll(effectiveBudgets, expenses)

            // Aktualisiere nur die Current-Spalte in der DB (Basis-Ziel bleibt unverändert!)
            for (item in evaluated) {
                val original = budgets.find { it.id == item.entity.id }
                if (original != null && item.entity.current != original.current) {
                    budgetDao.update(original.copy(current = item.entity.current))
                }
            }
            evaluated
        }

    suspend fun createBudget(
        name: String,
        goal: Double,
        excludedReasonsForMonth: List<String> = emptyList()
    ): BudgetSaveResult = withContext(Dispatchers.IO) {
        val cleanName = name.substringBefore(':').trim()
        if (cleanName.isBlank() || goal <= 0.0) return@withContext BudgetSaveResult.InvalidInput

        val existing = budgetDao.findByName(cleanName)
        if (existing != null) return@withContext BudgetSaveResult.DuplicateName

        val serialized = if (cleanName.equals(BudgetConverter.MONTH_BUDGET_NAME, ignoreCase = true)) {
            BudgetConverter.serializeReasons(excludedReasonsForMonth)
        } else {
            null
        }

        val id = budgetDao.insert(
            BudgetEntity(
                id = 0,
                name = cleanName,
                goal = goal,
                current = 0.0,
                nameOfEnabledReasons = serialized
            )
        )
        BudgetSaveResult.Success(id)
    }

    suspend fun updateBudget(
        existing: BudgetEntity,
        newGoal: Double,
        excludedReasonsForMonth: List<String> = emptyList()
    ): Boolean = withContext(Dispatchers.IO) {
        if (newGoal <= 0.0) return@withContext false
        val isMonth = existing.name.equals(BudgetConverter.MONTH_BUDGET_NAME, ignoreCase = true)
        val serialized = if (isMonth) {
            BudgetConverter.serializeReasons(excludedReasonsForMonth)
        } else {
            existing.nameOfEnabledReasons
        }
        budgetDao.update(
            existing.copy(
                goal = newGoal,
                nameOfEnabledReasons = serialized
            )
        )
        true
    }

    suspend fun deleteBudget(id: Int) = withContext(Dispatchers.IO) {
        budgetDao.deleteById(id)
    }
}
