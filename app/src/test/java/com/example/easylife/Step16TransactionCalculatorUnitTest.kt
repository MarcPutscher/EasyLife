package com.example.easylife

import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.CalculatorUiState
import com.example.easylife.data.util.TransactionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Step16TransactionCalculatorUnitTest {

    @Test
    fun calculatorAddDeduplicatesRemovesAndComputesExactGermanSum() {
        val tx1 = TransaktionEntity(id = 10, zweck = "Gehalt", betrag = "2.500,00")
        val tx2 = TransaktionEntity(id = 11, zweck = "Miete", betrag = "-850,50")
        val tx3 = TransaktionEntity(id = 12, zweck = "Supermarkt", betrag = "-49,50")

        var state = CalculatorUiState(isEnabled = true)
        state = TransactionCalculator.add(state, tx1)
        // Duplicate add of same ID must be ignored (1:1 Home_PageModel.Calculator_Addition_Methode)
        state = TransactionCalculator.add(state, tx1)
        assertEquals(1, state.items.size)
        assertEquals(2500.0, state.totalSum, 0.001)

        state = TransactionCalculator.add(state, tx2)
        state = TransactionCalculator.add(state, tx3)
        assertEquals(3, state.items.size)
        assertTrue(state.contains(11))
        assertEquals(1600.0, state.totalSum, 0.001)

        // Remove specific entry
        state = TransactionCalculator.remove(state, 11)
        assertFalse(state.contains(11))
        assertEquals(2, state.items.size)
        assertEquals(2450.50, state.totalSum, 0.001)

        // Remove last
        state = TransactionCalculator.removeLast(state)
        assertEquals(1, state.items.size)
        assertEquals(2500.0, state.totalSum, 0.001)

        // Clear
        state = TransactionCalculator.clear(state)
        assertTrue(state.items.isEmpty())
        assertEquals(0.0, state.totalSum, 0.001)
    }
}
