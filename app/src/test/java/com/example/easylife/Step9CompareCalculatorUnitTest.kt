package com.example.easylife

import com.example.easylife.data.dao.ZweckAggregateRow
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.CompareCalculator
import com.example.easylife.data.util.ComparePeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Step9CompareCalculatorUnitTest {

    private val profile = Balanceprofile(
        id = 1,
        outcomeAccount = listOf("Miete:Ausgaben", "Supermarkt:Ausgaben"),
        incomeAccount = listOf("Gehalt:Einnahmen"),
        outcomeCash = listOf("Bäcker:Ausgaben"),
        incomeCash = listOf("BarEin:Einnahmen"),
        letterOutcome = listOf("Urlaub:Ausgaben"),
        letterIncome = listOf("Sparen:Einnahmen")
    )

    @Test
    fun compare_producesAllTenLegacyRowsAndRespectsSwitchDirection() {
        val calcA = BalanceCalculator.calculate(
            profile,
            listOf(
                ZweckAggregateRow("Miete", 1, -800.0),
                ZweckAggregateRow("Supermarkt", 2, -200.0),
                ZweckAggregateRow("Gehalt", 1, 2500.0),
                ZweckAggregateRow("Bäcker", 1, -20.0),
                ZweckAggregateRow("Sparen", 1, 300.0)
            )
        )
        val calcB = BalanceCalculator.calculate(
            profile,
            listOf(
                ZweckAggregateRow("Miete", 1, -800.0),
                ZweckAggregateRow("Supermarkt", 3, -350.0),
                ZweckAggregateRow("Gehalt", 1, 2200.0),
                ZweckAggregateRow("Bäcker", 2, -50.0),
                ZweckAggregateRow("Sparen", 1, 100.0)
            )
        )

        val pA = ComparePeriod(2026, Calendar.FEBRUARY)
        val pB = ComparePeriod(2026, Calendar.JANUARY)

        val normal = CompareCalculator.compare(pA, calcA, pB, calcB, isSwitched = false)
        assertEquals(10, normal.rows.size)

        // Ausgaben Konto: A = -1000, B = -1150 -> A - B = +150 (150 € weniger ausgegeben -> positiv)
        val outcomeAccountRow = normal.rows[0]
        assertEquals("Ausgaben Konto", outcomeAccountRow.title)
        assertEquals(-1000.0, outcomeAccountRow.valueA, 0.001)
        assertEquals(-1150.0, outcomeAccountRow.valueB, 0.001)
        assertEquals(150.0, outcomeAccountRow.signedDiff, 0.001)
        assertEquals(150.0, outcomeAccountRow.absDiff, 0.001)
        assertEquals(2, outcomeAccountRow.zweckDetails.size)
        val mieteDetail = outcomeAccountRow.zweckDetails.first { it.zweckName == "Miete" }
        val supermarktDetail = outcomeAccountRow.zweckDetails.first { it.zweckName == "Supermarkt" }
        assertEquals(80.0f, mieteDetail.sharePercentA, 0.1f)
        assertEquals(20.0f, supermarktDetail.sharePercentA, 0.1f)
        assertTrue(outcomeAccountRow.barFractionB > outcomeAccountRow.barFractionA)

        // Gesamt-Restgeld: A = (2500 - 1000) + (-20) = 1480; B = (2200 - 1150) + (-50) = 1000 -> Diff = +480
        val restgeldRow = normal.rows[9]
        assertEquals("Restgeld (Gesamt)", restgeldRow.title)
        assertEquals(1480.0, restgeldRow.valueA, 0.001)
        assertEquals(1000.0, restgeldRow.valueB, 0.001)
        assertEquals(480.0, restgeldRow.signedDiff, 0.001)

        // Switched direction: B - A = -480
        val switched = CompareCalculator.compare(pA, calcA, pB, calcB, isSwitched = true)
        assertEquals(-480.0, switched.rows[9].signedDiff, 0.001)
        assertEquals(480.0, switched.rows[9].absDiff, 0.001)
    }

    @Test
    fun toMonthlyTrendPoint_computesIncomeExpenseAbsAndRestgeld() {
        val calc = BalanceCalculator.calculate(
            profile,
            listOf(
                ZweckAggregateRow("Miete", 1, -700.0),
                ZweckAggregateRow("Bäcker", 1, -50.0),
                ZweckAggregateRow("Gehalt", 1, 2000.0),
                ZweckAggregateRow("BarEin", 1, 100.0)
            )
        )

        val point = CompareCalculator.toMonthlyTrendPoint(Calendar.MARCH, calc)
        assertEquals("Mär", point.monthShort)
        assertEquals(2100.0, point.incomeTotal, 0.001)
        assertEquals(750.0, point.expenseAbsTotal, 0.001)
        assertEquals(1350.0, point.restgeld, 0.001)
    }

    @Test
    fun resolveNormalizedZweckeAndMatchesZweck_stripsLegacyTypeSuffixes() {
        val suffixedProfile = Balanceprofile(
            id = 1,
            outcomeAccount = listOf("Miete:Ausgaben", "Einkaufen:Ausgaben"),
            incomeAccount = listOf("Gehalt:Einnahmen"),
            outcomeCash = listOf("Bäcker:Ausgaben")
        )
        val calcA = BalanceCalculator.calculate(
            suffixedProfile,
            listOf(ZweckAggregateRow("Einkaufen", 2, -120.0))
        )
        val calcB = BalanceCalculator.calculate(suffixedProfile, emptyList())
        val comp = CompareCalculator.compare(
            ComparePeriod(2026, Calendar.DECEMBER),
            calcA,
            ComparePeriod(2026, Calendar.NOVEMBER),
            calcB
        )
        val outcomeAccountRow = comp.rows.first { it.title == "Ausgaben Konto" }
        val resolved = CompareCalculator.resolveNormalizedZweckeForRow(suffixedProfile, outcomeAccountRow)
        assertEquals(setOf("Miete", "Einkaufen"), resolved)

        org.junit.Assert.assertTrue(CompareCalculator.matchesZweck("Einkaufen", "Einkaufen:Ausgaben"))
        org.junit.Assert.assertTrue(CompareCalculator.matchesZweck("Einkaufen:Ausgaben", "Einkaufen"))
        org.junit.Assert.assertTrue(CompareCalculator.matchesZweck(" Einkaufen ", "einkaufen"))
        org.junit.Assert.assertFalse(CompareCalculator.matchesZweck("Miete", "Einkaufen"))
    }
}
