package com.example.easylife

import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.SpendingInsightsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SpendingInsightsCalculatorUnitTest {

    private fun ticks(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(year, month, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return DateTimeUtils.dateToTicks(cal.time)
    }

    @Test
    fun ranksTopMerchantsComputesSixMonthTrendsAndWeekdays() {
        val periodTxs = listOf(
            // Kaufland: 2 Besuche = 120 €
            TransaktionEntity(id = 1, zweck = "Einkauf", notiz = "Kaufland Wocheneinkauf", betrag = "-70,00", datum = ticks(2026, Calendar.MAY, 4)), // Montag
            TransaktionEntity(id = 2, zweck = "Einkauf", notiz = "Kaufland Snacks", betrag = "-50,00", datum = ticks(2026, Calendar.MAY, 9)), // Samstag
            // REWE: 1 Besuch = 40 €
            TransaktionEntity(id = 3, zweck = "Einkauf", notiz = "REWE Markt", betrag = "-40,00", datum = ticks(2026, Calendar.MAY, 9)), // Samstag
            // Aral: 1 Besuch = 80 €
            TransaktionEntity(id = 4, zweck = "Tanken", notiz = "Aral Super E10", betrag = "-80,00", datum = ticks(2026, Calendar.MAY, 8)), // Freitag
            // Einnahme wird bei Ausgaben-Insights ignoriert
            TransaktionEntity(id = 5, zweck = "Gehalt", notiz = "Lohn", betrag = "2500,00", datum = ticks(2026, Calendar.MAY, 1))
        )

        // Baseline über 2 Vormonate: Einkauf Schnitt = 100 €/Monat (aktuell 160 € -> +60 %), Tanken Schnitt = 100 €/Monat (aktuell 80 € -> -20 %)
        val baselineTxs = listOf(
            TransaktionEntity(id = 10, zweck = "Einkauf", notiz = "Kaufland", betrag = "-100,00", datum = ticks(2026, Calendar.MARCH, 10)),
            TransaktionEntity(id = 11, zweck = "Einkauf", notiz = "REWE", betrag = "-100,00", datum = ticks(2026, Calendar.APRIL, 10)),
            TransaktionEntity(id = 12, zweck = "Tanken", notiz = "Aral", betrag = "-100,00", datum = ticks(2026, Calendar.MARCH, 12)),
            TransaktionEntity(id = 13, zweck = "Tanken", notiz = "Shell", betrag = "-100,00", datum = ticks(2026, Calendar.APRIL, 12))
        )

        val result = SpendingInsightsCalculator.calculate(
            periodTransactions = periodTxs,
            baselineSixMonthTransactions = baselineTxs
        )

        assertEquals(240.0, result.totalExpenses, 0.01)
        assertEquals(4, result.transactionCount)

        // Top-1 Händler: Kaufland (120 €, 2x, Ø 60 €, 50 %)
        assertEquals("brand_kaufland", result.topMerchants[0].iconKey)
        assertEquals(120.0, result.topMerchants[0].totalSpent, 0.01)
        assertEquals(2, result.topMerchants[0].visitCount)
        assertEquals(60.0, result.topMerchants[0].averageSpent, 0.01)
        assertEquals(50f, result.topMerchants[0].sharePercent, 0.1f)

        // Trends: Einkauf +60 %, Tanken -20 %
        val einkaufTrend = result.categoryTrends.first { it.zweckName == "Einkauf" }
        assertTrue(einkaufTrend.isHigher)
        assertEquals(60.0, einkaufTrend.deltaPercent, 0.1)

        val tankenTrend = result.categoryTrends.first { it.zweckName == "Tanken" }
        assertTrue(!tankenTrend.isHigher)
        assertEquals(-20.0, tankenTrend.deltaPercent, 0.1)

        // Wochentagsverteilung: Samstag hat 90 € (50 + 40)
        val saturday = result.weekdayDistribution.first { it.shortLabel == "Sa" }
        assertEquals(90.0, saturday.totalSpent, 0.01)
        assertEquals(2, saturday.count)
    }
}
