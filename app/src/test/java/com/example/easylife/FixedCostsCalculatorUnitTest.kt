package com.example.easylife

import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.ContractInterval
import com.example.easylife.data.util.ContractReminderMetadata
import com.example.easylife.data.util.ContractReminderPrefs
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.FixedCostsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FixedCostsCalculatorUnitTest {

    private fun ticksFor(year: Int, monthZeroBased: Int, day: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return DateTimeUtils.dateToTicks(cal.time)
    }

    private fun millisFor(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun calculatesMonthlyYearlyEquivalentsAndFreeUntilMonthEnd() {
        // Stichtag: 10. Mai 2026 (22 Tage inkl. 10. Mai bis 31. Mai)
        val nowMs = millisFor(2026, Calendar.MAY, 10)

        val txs = listOf(
            // 1. Miete (Monatlich 750 €, bereits am 01.05. abgebucht, nächster Termin 01.06.)
            TransaktionEntity(
                id = 1, zweck = "Miete", notiz = "Vonovia", betrag = "-750,00",
                datum = ticksFor(2026, Calendar.MAY, 1), auftragsId = "100.1",
                artAnWiederholungen = "Jeden Monat"
            ),
            TransaktionEntity(
                id = 2, zweck = "Miete", notiz = "Vonovia", betrag = "-750,00",
                datum = ticksFor(2026, Calendar.JUNE, 1), auftragsId = "100.2",
                artAnWiederholungen = "Jeden Monat"
            ),
            // 2. Internet (Monatlich 40 €, noch offen am 15.05.!)
            TransaktionEntity(
                id = 3, zweck = "Internet", notiz = "Telekom", betrag = "-40,00",
                datum = ticksFor(2026, Calendar.MAY, 15), auftragsId = "101.1",
                artAnWiederholungen = "Jeden Monat"
            ),
            // 3. Kfz-Versicherung (Jährlich 360 € -> 30 €/Monat, nächster Termin 01.01.2027)
            TransaktionEntity(
                id = 4, zweck = "Versicherung", notiz = "HUK24 Kfz", betrag = "-360,00",
                datum = ticksFor(2026, Calendar.JANUARY, 1), auftragsId = "102.1",
                artAnWiederholungen = "Jedes Jahr"
            ),
            TransaktionEntity(
                id = 5, zweck = "Versicherung", notiz = "HUK24 Kfz", betrag = "-360,00",
                datum = ticksFor(2027, Calendar.JANUARY, 1), auftragsId = "102.2",
                artAnWiederholungen = "Jedes Jahr"
            ),
            // 4. Gehalt (Einnahme monatlich 2500 €, noch offen am 28.05.)
            TransaktionEntity(
                id = 6, zweck = "Gehalt", notiz = "Arbeitgeber", betrag = "2500,00",
                datum = ticksFor(2026, Calendar.MAY, 28), auftragsId = "200.1",
                artAnWiederholungen = "Jeden Monat"
            )
        )

        val summary = FixedCostsCalculator.calculate(
            recurringTransactions = txs,
            currentMainSaldo = 1000.00,
            nowMillis = nowMs
        )

        assertEquals(4, summary.contracts.size)
        // Monatliche Fixkosten-Ausgaben: 750 + 40 + 30 = 820,00 €
        assertEquals(820.00, summary.monthlyFixedExpenses, 0.01)
        assertEquals(9840.00, summary.yearlyFixedExpenses, 0.01)
        assertEquals(2500.00, summary.monthlyFixedIncome, 0.01)
        // Noch offen diesen Monat: 40 € Telekom Ausgabe, 2500 € Gehalt Einnahme
        assertEquals(40.00, summary.remainingExpensesThisMonth, 0.01)
        assertEquals(2500.00, summary.remainingIncomeThisMonth, 0.01)
        // Frei verfügbar bis Monatsende: 1000 - 40 + 2500 = 3460 € über 22 Tage
        assertEquals(3460.00, summary.freeUntilMonthEnd, 0.01)
        assertEquals(22, summary.daysLeftInMonth)
        assertEquals(157.27, summary.dailyFreeBudget, 0.02)

        val huk = summary.contracts.first { it.orderPrefix == "102" }
        assertEquals(ContractInterval.YEARLY, huk.interval)
        assertEquals(30.00, huk.monthlyEquivalentAbs, 0.01)
        assertEquals("01.01.2027", huk.nextDueDateFormatted)
    }

    @Test
    fun detectsIntervalFallbackFromTimestampsAndSerializesReminders() {
        val quarterlyMs = listOf(
            millisFor(2026, Calendar.JANUARY, 15),
            millisFor(2026, Calendar.APRIL, 15),
            millisFor(2026, Calendar.JULY, 15)
        )
        assertEquals(ContractInterval.QUARTERLY, FixedCostsCalculator.detectInterval(null, quarterlyMs))

        val reminders = mapOf(
            "102" to ContractReminderMetadata("102", "30.11.2026", "Kündigungsfrist 1 Monat"),
            "101" to ContractReminderMetadata("101", "15.08.2026", "Tarif vergleichen")
        )
        val raw = ContractReminderPrefs.serialize(reminders)
        val restored = ContractReminderPrefs.deserialize(raw)
        assertEquals(reminders, restored)
        assertTrue(restored.containsKey("102"))
    }
}
