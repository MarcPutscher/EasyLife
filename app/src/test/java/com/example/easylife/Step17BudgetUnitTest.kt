package com.example.easylife

import com.example.easylife.data.dao.ZweckAggregateRow
import com.example.easylife.data.entity.BudgetEntity
import com.example.easylife.data.util.BudgetConverter
import com.example.easylife.data.util.BudgetEvaluator
import com.example.easylife.data.util.BudgetHealth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Step17BudgetUnitTest {

    @Test
    fun budgetConverter_plusSerializationAndLeerSentinelMatchLegacy() {
        assertEquals("Miete+Strom+Internet", BudgetConverter.serializeReasons(listOf("Miete", "Strom", "Internet")))
        assertEquals("leer", BudgetConverter.serializeReasons(emptyList()))
        assertEquals(listOf("Miete", "Strom"), BudgetConverter.deserializeReasons("Miete+Strom"))
        assertTrue(BudgetConverter.deserializeReasons("leer").isEmpty())
        assertTrue(BudgetConverter.deserializeReasons(null).isEmpty())
    }

    @Test
    fun budgetEvaluator_calculatesMonthWithExclusionsAndCategoryBudgetsWithHealthStatus() {
        val budgets = listOf(
            BudgetEntity(id = 1, name = "Monat", goal = 500.0, nameOfEnabledReasons = "Miete+Versicherung"),
            BudgetEntity(id = 2, name = "Supermarkt", goal = 200.0),
            BudgetEntity(id = 3, name = "Freizeit", goal = 100.0)
        )
        val expenses = listOf(
            ZweckAggregateRow("Miete", 1, 800.0),         // ausgeschlossen vom Monats-Budget
            ZweckAggregateRow("Supermarkt", 4, 170.0),    // 85% von 200 -> WARNING
            ZweckAggregateRow("Freizeit", 2, 125.0),      // 125% von 100 -> EXCEEDED
            ZweckAggregateRow("Tanken", 1, 60.0)
        )

        val evaluated = BudgetEvaluator.evaluateAll(budgets, expenses)
        assertEquals(3, evaluated.size)

        // Monat: 170 + 125 + 60 = 355 (ohne Miete 800) -> 71% -> OK
        val month = evaluated[0]
        assertEquals(355.0, month.spent, 0.001)
        assertEquals(145.0, month.remaining, 0.001)
        assertEquals(71, month.percentInt)
        assertEquals(BudgetHealth.OK, month.health)

        // Supermarkt: 170 / 200 = 85% -> WARNING
        val supermarkt = evaluated[1]
        assertEquals(170.0, supermarkt.spent, 0.001)
        assertEquals(30.0, supermarkt.remaining, 0.001)
        assertEquals(BudgetHealth.WARNING, supermarkt.health)

        // Freizeit: 125 / 100 = 125% -> EXCEEDED
        val freizeit = evaluated[2]
        assertEquals(125.0, freizeit.spent, 0.001)
        assertEquals(-25.0, freizeit.remaining, 0.001)
        assertEquals(BudgetHealth.EXCEEDED, freizeit.health)
    }
}
