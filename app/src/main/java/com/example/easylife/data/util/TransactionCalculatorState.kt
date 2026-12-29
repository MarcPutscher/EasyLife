package com.example.easylife.data.util

import com.example.easylife.data.entity.TransaktionEntity
import kotlin.math.abs
import kotlin.math.roundToLong

data class CalculatorUiState(
    val isEnabled: Boolean = false,
    val items: List<TransaktionEntity> = emptyList(),
    val totalSum: Double = 0.0
) {
    fun contains(txId: Int): Boolean = items.any { it.id == txId }
}

/**
 * 1:1 Port der Taschenrechner-Logik aus Home_PageModel.cs & CalculateListe_Popup.xaml.cs:
 * - Add: fügt Transaktion hinzu, sofern ID noch nicht in der Liste ist
 * - Remove (Substraction): entfernt Transaktion anhand der ID
 * - RemoveLast: entfernt zuletzt hinzugefügte Transaktion
 * - Clear: leert die Rechenliste
 * - Summe: vorzeichenbehaftete Summe aller Beträge auf 2 Nachkommastellen gerundet
 */
object TransactionCalculator {

    private fun computeSum(items: List<TransaktionEntity>): Double {
        if (items.isEmpty()) return 0.0
        var sum = 0.0
        for (tx in items) {
            sum += SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: 0.0
        }
        val rounded = (sum * 100.0).roundToLong() / 100.0
        return if (abs(rounded) < 0.0001) 0.0 else rounded
    }

    fun add(state: CalculatorUiState, tx: TransaktionEntity): CalculatorUiState {
        if (state.items.any { it.id == tx.id }) return state
        val updated = state.items + tx
        return state.copy(items = updated, totalSum = computeSum(updated))
    }

    fun remove(state: CalculatorUiState, txId: Int): CalculatorUiState {
        if (state.items.none { it.id == txId }) return state
        val updated = state.items.filterNot { it.id == txId }
        return state.copy(items = updated, totalSum = computeSum(updated))
    }

    fun removeLast(state: CalculatorUiState): CalculatorUiState {
        if (state.items.isEmpty()) return state
        val updated = state.items.dropLast(1)
        return state.copy(items = updated, totalSum = computeSum(updated))
    }

    fun clear(state: CalculatorUiState): CalculatorUiState {
        return state.copy(items = emptyList(), totalSum = 0.0)
    }
}
