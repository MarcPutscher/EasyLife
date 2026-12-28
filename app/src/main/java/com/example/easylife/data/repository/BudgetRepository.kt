package com.example.easylife.data.repository

import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.BudgetEntity
import com.example.easylife.data.util.BudgetConverter
import com.example.easylife.data.util.BudgetEvaluator
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.EvaluatedBudget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
            val evaluated = BudgetEvaluator.evaluateAll(budgets, expenses)

            // Aktualisiere Current-Spalte in DB wie in Home_PageModel.Budget_Methode
            for (item in evaluated) {
                if (item.entity.current != budgets.find { it.id == item.entity.id }?.current) {
                    budgetDao.update(item.entity)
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
