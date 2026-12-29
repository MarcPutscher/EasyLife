package com.example.easylife.data.util

import com.example.easylife.data.entity.TransaktionEntity
import java.util.Locale
import kotlin.math.abs

data class SeriesEditDirtyFlags(
    val zweckChanged: Boolean = true,
    val amountChanged: Boolean = true,
    val notizChanged: Boolean = true,
    val briefumschlagChanged: Boolean = true,
    val balanceVisibilityChanged: Boolean = false,
    val dateChanged: Boolean = true,
    val scheduleChanged: Boolean = true
)

object SeriesDirtyFieldUpdater {

    fun parseGermanAmount(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace("€", "").replace(" ", "")
        val normalized = if (cleaned.contains(",")) {
            cleaned.replace(".", "").replace(',', '.')
        } else {
            cleaned
        }
        return normalized.toDoubleOrNull()
    }

    fun formatGermanAmount(amount: Double): String {
        val safeAmount = if (abs(amount) < 0.0001) 0.0 else amount
        return String.format(Locale.GERMANY, "%.2f", safeAmount)
    }

    fun applyToExistingTransaction(
        tx: TransaktionEntity,
        cleanZweck: String,
        isIncome: Boolean,
        newAmount: Double,
        newNotiz: String?,
        isBriefumschlag: Boolean,
        balanceVisibility: Boolean = true,
        dirtyFlags: SeriesEditDirtyFlags
    ): TransaktionEntity {
        var updatedZweck = tx.zweck
        var updatedBetrag = tx.betrag
        var updatedNotiz = tx.notiz
        var updatedSaldoVis = tx.saldoVisibility
        var updatedSaldoVisStr = tx.saldoVisibilityString
        var updatedBalanceVis = tx.balanceVisibility
        var updatedBalanceVisStr = tx.balanceVisibilityString

        val existingParsed = parseGermanAmount(tx.betrag)
        val existingIsIncome = if (existingParsed != null && abs(existingParsed) >= 0.0001) {
            existingParsed > 0.0
        } else {
            isIncome
        }

        if (dirtyFlags.zweckChanged) {
            updatedZweck = cleanZweck
            if (!dirtyFlags.amountChanged && existingParsed != null) {
                val absVal = abs(existingParsed)
                val signedVal = if (isIncome) absVal else -absVal
                updatedBetrag = formatGermanAmount(signedVal)
            }
        }

        if (dirtyFlags.amountChanged) {
            val effectiveIsIncome = if (dirtyFlags.zweckChanged) isIncome else existingIsIncome
            val signedAmount = if (effectiveIsIncome) abs(newAmount) else -abs(newAmount)
            updatedBetrag = formatGermanAmount(signedAmount)
        }

        if (dirtyFlags.notizChanged) {
            updatedNotiz = newNotiz
        }

        if (dirtyFlags.briefumschlagChanged) {
            val newSaldoVis = !isBriefumschlag
            updatedSaldoVis = newSaldoVis
            updatedSaldoVisStr = if (newSaldoVis) "Ja" else "Nein"
        }

        if (dirtyFlags.balanceVisibilityChanged) {
            updatedBalanceVis = balanceVisibility
            updatedBalanceVisStr = if (balanceVisibility) "Ja" else "Nein"
        }

        return tx.copy(
            zweck = updatedZweck,
            betrag = updatedBetrag,
            notiz = updatedNotiz,
            saldoVisibility = updatedSaldoVis,
            saldoVisibilityString = updatedSaldoVisStr,
            balanceVisibility = updatedBalanceVis,
            balanceVisibilityString = updatedBalanceVisStr
        )
    }

    fun hasScheduleChanged(
        firstTx: TransaktionEntity,
        currentSeriesSize: Int,
        newStartDateTicks: Long,
        newIntervalType: String,
        newSpeziell: String?,
        targetCount: Int,
        reviveSwitch: Boolean,
        dateChanged: Boolean,
        scheduleChanged: Boolean
    ): Boolean {
        if (reviveSwitch) return true
        val startDateChanged = dateChanged && ((firstTx.datum ?: 0L) != newStartDateTicks)
        val intervalChanged = scheduleChanged && (firstTx.artAnWiederholungen != newIntervalType)
        val speziellChanged = scheduleChanged && ((firstTx.speziell ?: "") != (newSpeziell ?: ""))
        val countChanged = scheduleChanged && (currentSeriesSize != targetCount)
        return startDateChanged || intervalChanged || speziellChanged || countChanged
    }
}
