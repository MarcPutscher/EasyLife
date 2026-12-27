package com.example.easylife

import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.SeriesDirtyFieldUpdater
import com.example.easylife.data.util.SeriesEditDirtyFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Step5DirtyFieldTrackingTest {

    private fun sampleSeries(): List<TransaktionEntity> = listOf(
        TransaktionEntity(
            id = 1,
            zweck = "Supermarkt",
            betrag = "-50,00",
            datum = 639000000000000000L,
            notiz = "Notiz 1",
            auftragsId = "42.1",
            artAnWiederholungen = "Jeden Monat",
            anzahlAnWiederholungen = "3",
            saldoVisibility = true,
            saldoVisibilityString = "Ja",
            balanceVisibility = true,
            balanceVisibilityString = "Ja"
        ),
        TransaktionEntity(
            id = 2,
            zweck = "Supermarkt",
            betrag = "-75,50",
            datum = 639026784000000000L,
            notiz = "Notiz 2",
            auftragsId = "42.2",
            artAnWiederholungen = "Jeden Monat",
            anzahlAnWiederholungen = "3",
            saldoVisibility = false,
            saldoVisibilityString = "Nein",
            balanceVisibility = true,
            balanceVisibilityString = "Ja"
        ),
        TransaktionEntity(
            id = 3,
            zweck = "Supermarkt",
            betrag = "-1.200,00",
            datum = 639053568000000000L,
            notiz = "Notiz 3",
            auftragsId = "42.3",
            artAnWiederholungen = "Jeden Monat",
            anzahlAnWiederholungen = "3",
            saldoVisibility = true,
            saldoVisibilityString = "Ja",
            balanceVisibility = true,
            balanceVisibilityString = "Ja"
        )
    )

    @Test
    fun onlyZweckChanged_sameDirection_preservesIndividualAmountsAndNotes() {
        val flags = SeriesEditDirtyFlags(
            zweckChanged = true,
            amountChanged = false,
            notizChanged = false,
            briefumschlagChanged = false
        )

        val updated = sampleSeries().map { tx ->
            SeriesDirtyFieldUpdater.applyToExistingTransaction(
                tx = tx,
                cleanZweck = "Miete",
                isIncome = false,
                newAmount = 50.0,
                newNotiz = "Geänderte Notiz",
                isBriefumschlag = true,
                dirtyFlags = flags
            )
        }

        assertEquals(listOf("Miete", "Miete", "Miete"), updated.map { it.zweck })
        assertEquals(listOf("-50,00", "-75,50", "-1200,00"), updated.map { it.betrag })
        assertEquals(listOf("Notiz 1", "Notiz 2", "Notiz 3"), updated.map { it.notiz })
        assertEquals(listOf(true, false, true), updated.map { it.saldoVisibility })
    }

    @Test
    fun onlyZweckChanged_oppositeDirection_flipsSignWhilePreservingIndividualMagnitudes() {
        val flags = SeriesEditDirtyFlags(
            zweckChanged = true,
            amountChanged = false,
            notizChanged = false,
            briefumschlagChanged = false
        )

        val updated = sampleSeries().map { tx ->
            SeriesDirtyFieldUpdater.applyToExistingTransaction(
                tx = tx,
                cleanZweck = "Gehalt",
                isIncome = true,
                newAmount = 999.0,
                newNotiz = "Ignored",
                isBriefumschlag = false,
                dirtyFlags = flags
            )
        }

        assertEquals(listOf("Gehalt", "Gehalt", "Gehalt"), updated.map { it.zweck })
        assertEquals(listOf("50,00", "75,50", "1200,00"), updated.map { it.betrag })
        assertEquals(listOf("Notiz 1", "Notiz 2", "Notiz 3"), updated.map { it.notiz })
    }

    @Test
    fun onlyNotizChanged_preservesAmountsZweckAndSaldoVisibility() {
        val flags = SeriesEditDirtyFlags(
            zweckChanged = false,
            amountChanged = false,
            notizChanged = true,
            briefumschlagChanged = false
        )

        val updated = sampleSeries().map { tx ->
            SeriesDirtyFieldUpdater.applyToExistingTransaction(
                tx = tx,
                cleanZweck = "Ignoriert",
                isIncome = true,
                newAmount = 10.0,
                newNotiz = "Neue Seriennotiz",
                isBriefumschlag = true,
                dirtyFlags = flags
            )
        }

        assertEquals(listOf("Supermarkt", "Supermarkt", "Supermarkt"), updated.map { it.zweck })
        assertEquals(listOf("-50,00", "-75,50", "-1.200,00"), updated.map { it.betrag })
        assertEquals(listOf("Neue Seriennotiz", "Neue Seriennotiz", "Neue Seriennotiz"), updated.map { it.notiz })
        assertEquals(listOf(true, false, true), updated.map { it.saldoVisibility })
    }

    @Test
    fun onlyBriefumschlagChanged_updatesSaldoVisibilityAndStringWithoutTouchingAmounts() {
        val flags = SeriesEditDirtyFlags(
            zweckChanged = false,
            amountChanged = false,
            notizChanged = false,
            briefumschlagChanged = true
        )

        val updated = sampleSeries().map { tx ->
            SeriesDirtyFieldUpdater.applyToExistingTransaction(
                tx = tx,
                cleanZweck = "Ignoriert",
                isIncome = false,
                newAmount = 10.0,
                newNotiz = null,
                isBriefumschlag = true,
                dirtyFlags = flags
            )
        }

        assertEquals(listOf(false, false, false), updated.map { it.saldoVisibility })
        assertEquals(listOf("Nein", "Nein", "Nein"), updated.map { it.saldoVisibilityString })
        assertEquals(listOf("-50,00", "-75,50", "-1.200,00"), updated.map { it.betrag })
        assertEquals(listOf("Notiz 1", "Notiz 2", "Notiz 3"), updated.map { it.notiz })
    }

    @Test
    fun hasScheduleChanged_doesNotTriggerWhenClickingLaterItemWithoutChangingDate() {
        val series = sampleSeries()
        val firstTx = series[0]
        val secondTxTicks = series[1].datum!!

        val changed = SeriesDirtyFieldUpdater.hasScheduleChanged(
            firstTx = firstTx,
            currentSeriesSize = 3,
            newStartDateTicks = secondTxTicks,
            newIntervalType = "Jeden Monat",
            newSpeziell = null,
            targetCount = 3,
            reviveSwitch = false,
            dateChanged = false,
            scheduleChanged = false
        )
        assertFalse(changed)

        val changedWhenCountModified = SeriesDirtyFieldUpdater.hasScheduleChanged(
            firstTx = firstTx,
            currentSeriesSize = 3,
            newStartDateTicks = secondTxTicks,
            newIntervalType = "Jeden Monat",
            newSpeziell = null,
            targetCount = 5,
            reviveSwitch = false,
            dateChanged = false,
            scheduleChanged = true
        )
        assertTrue(changedWhenCountModified)
    }

    @Test
    fun parseGermanAmount_handlesThousandsAndDecimalSeparators() {
        assertEquals(1234.56, SeriesDirtyFieldUpdater.parseGermanAmount("1.234,56")!!, 0.0001)
        assertEquals(-50.0, SeriesDirtyFieldUpdater.parseGermanAmount("-50,00")!!, 0.0001)
        assertEquals(75.5, SeriesDirtyFieldUpdater.parseGermanAmount("75.5")!!, 0.0001)
        assertEquals(null, SeriesDirtyFieldUpdater.parseGermanAmount(""))
    }

    @Test
    fun zeroAmountItem_usesZweckDirectionWhenAmountChanged() {
        val zeroExpense = sampleSeries()[0].copy(betrag = "0,00")
        val flags = SeriesEditDirtyFlags(
            zweckChanged = false,
            amountChanged = true,
            notizChanged = false,
            briefumschlagChanged = false
        )

        val updated = SeriesDirtyFieldUpdater.applyToExistingTransaction(
            tx = zeroExpense,
            cleanZweck = "Supermarkt",
            isIncome = false,
            newAmount = 42.5,
            newNotiz = "Ignored",
            isBriefumschlag = false,
            dirtyFlags = flags
        )

        assertEquals("-42,50", updated.betrag)
    }
}
