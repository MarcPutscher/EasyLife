package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.repository.BudgetRepository
import com.example.easylife.data.repository.BudgetSaveResult
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step17BudgetSqlTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var budgetRepository: BudgetRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = EasyLifeDatabase.getDatabase(context)
        budgetRepository = BudgetRepository(database)
    }

    @Test
    fun budgetSqlAndCrud_evaluatesMonthlyHauptkontoExpensesOnlyAndRespectsExclusions() {
        runBlocking {
            val testYear = 2095
            val cal = Calendar.getInstance().apply { clear(); set(testYear, Calendar.APRIL, 12, 12, 0, 0) }
            val ticks = DateTimeUtils.dateToTicks(cal.time)

            val txIds = mutableListOf<Int>()
            val budgetIds = mutableListOf<Int>()
            try {
                // Hauptkonto Ausgaben: Supermarkt -120,50 & Miete -700,00
                txIds.add(database.transaktionDao().insert(TransaktionEntity(zweck = "Step17Supermarkt", betrag = "-120,50", datum = ticks, contentVisibility = true, saldoVisibility = true)).toInt())
                txIds.add(database.transaktionDao().insert(TransaktionEntity(zweck = "Step17Miete", betrag = "-700,00", datum = ticks, contentVisibility = true, saldoVisibility = true)).toInt())
                // Briefumschlag Ausgabe (darf NICHT ins Budget einfließen: Saldo_Visibility = false)
                txIds.add(database.transaktionDao().insert(TransaktionEntity(zweck = "Step17Supermarkt", betrag = "-50,00", datum = ticks, contentVisibility = true, saldoVisibility = false)).toInt())
                // Einnahme (darf NICHT ins Ausgaben-Budget einfließen)
                txIds.add(database.transaktionDao().insert(TransaktionEntity(zweck = "Step17Supermarkt", betrag = "90,00", datum = ticks, contentVisibility = true, saldoVisibility = true)).toInt())

                val bSuper = budgetRepository.createBudget("Step17Supermarkt", 200.0)
                assertTrue(bSuper is BudgetSaveResult.Success)
                budgetIds.add((bSuper as BudgetSaveResult.Success).id.toInt())

                // Duplikat-Prüfung
                val bDup = budgetRepository.createBudget("Step17Supermarkt", 300.0)
                assertTrue(bDup is BudgetSaveResult.DuplicateName)

                val evaluated = budgetRepository.getEvaluatedBudgetsForMonth(testYear, Calendar.APRIL)
                val superEval = evaluated.first { it.name == "Step17Supermarkt" }
                assertEquals(120.50, superEval.spent, 0.001)
                assertEquals(79.50, superEval.remaining, 0.001)

                // Update Goal
                assertTrue(budgetRepository.updateBudget(superEval.entity, 100.0))
                val afterUpdate = budgetRepository.getEvaluatedBudgetsForMonth(testYear, Calendar.APRIL)
                    .first { it.name == "Step17Supermarkt" }
                assertEquals(100.0, afterUpdate.goal, 0.001)
                assertEquals(-20.50, afterUpdate.remaining, 0.001)
            } finally {
                budgetIds.forEach { budgetRepository.deleteBudget(it) }
                txIds.forEach { database.transaktionDao().deleteById(it) }
            }
        }
    }
}
