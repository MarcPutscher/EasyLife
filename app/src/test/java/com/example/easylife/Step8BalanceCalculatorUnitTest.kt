package com.example.easylife

import com.example.easylife.data.dao.ZweckAggregateRow
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Step8BalanceCalculatorUnitTest {

    @Test
    fun calculatesRestKontoRestBarRestBriefumschlagAndExcludesBriefumschlagFromGesamtRestgeld() {
        val profile = Balanceprofile(
            id = 1,
            outcomeAccount = listOf("Miete:Ausgaben", "Strom:Ausgaben"),
            incomeAccount = listOf("Gehalt:Einnahmen"),
            outcomeCash = listOf("Bäcker:Ausgaben"),
            incomeCash = listOf("Flohmarkt:Einnahmen"),
            letterOutcome = listOf("Urlaub:Ausgaben"),
            letterIncome = listOf("UrlaubSparen:Einnahmen"),
            ignore = listOf("Umbuchung:Ausgaben")
        )

        val aggregates = listOf(
            ZweckAggregateRow("Miete", 1, -800.00),
            ZweckAggregateRow("Strom", 1, -120.50),
            ZweckAggregateRow("Gehalt", 1, 2500.00),
            ZweckAggregateRow("Bäcker", 3, -45.25),
            ZweckAggregateRow("Flohmarkt", 1, 100.00),
            ZweckAggregateRow("Urlaub", 1, -300.00),
            ZweckAggregateRow("UrlaubSparen", 2, 500.00),
            ZweckAggregateRow("Umbuchung", 2, -999.00) // muss ignoriert werden
        )

        val result = BalanceCalculator.calculate(profile, aggregates)

        // Konto: 2500.00 - 920.50 = 1579.50
        assertEquals(-920.50, result.outcomeAccount.total, 0.001)
        assertEquals(2500.00, result.incomeAccount.total, 0.001)
        assertEquals(1579.50, result.restKonto, 0.001)

        // Bar: 100.00 - 45.25 = 54.75
        assertEquals(-45.25, result.outcomeCash.total, 0.001)
        assertEquals(100.00, result.incomeCash.total, 0.001)
        assertEquals(54.75, result.restBar, 0.001)

        // Briefumschlag: 500.00 - 300.00 = 200.00
        assertEquals(-300.00, result.letterOutcome.total, 0.001)
        assertEquals(500.00, result.letterIncome.total, 0.001)
        assertEquals(200.00, result.restBriefumschlag, 0.001)

        // Gesamt-Restgeld = Rest Konto + Rest Bar = 1579.50 + 54.75 = 1634.25 (OHNE Briefumschlag & OHNE Ignore)
        assertEquals(1634.25, result.gesamtRestgeld, 0.001)
        assertEquals(10, result.totalTransactionCount)
        assertFalse(result.isEmpty)
    }

    @Test
    fun emptyAggregates_producesEmptyResult() {
        val profile = Balanceprofile(
            id = 1,
            outcomeAccount = listOf("Miete:Ausgaben")
        )
        val result = BalanceCalculator.calculate(profile, emptyList())
        assertTrue(result.isEmpty)
        assertEquals(0.0, result.gesamtRestgeld, 0.001)
    }

    @Test
    fun periodBoundsTicks_coversFullLeapFebruaryAndFullYear() {
        val (febStart, febEnd) = DateTimeUtils.periodBoundsTicks(2024, Calendar.FEBRUARY)
        val febStartCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(febStart) }
        val febEndCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(febEnd) }

        assertEquals(2024, febStartCal.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, febStartCal.get(Calendar.MONTH))
        assertEquals(1, febStartCal.get(Calendar.DAY_OF_MONTH))

        assertEquals(2024, febEndCal.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, febEndCal.get(Calendar.MONTH))
        assertEquals(29, febEndCal.get(Calendar.DAY_OF_MONTH))

        val (yearStart, yearEnd) = DateTimeUtils.periodBoundsTicks(2026, null)
        val yStartCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(yearStart) }
        val yEndCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(yearEnd) }

        assertEquals(Calendar.JANUARY, yStartCal.get(Calendar.MONTH))
        assertEquals(1, yStartCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.DECEMBER, yEndCal.get(Calendar.MONTH))
        assertEquals(31, yEndCal.get(Calendar.DAY_OF_MONTH))
    }
}
