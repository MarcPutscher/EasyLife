package com.example.easylife

import com.example.easylife.data.util.QuickBookingTemplate
import com.example.easylife.data.util.QuickBookingTemplateState
import com.example.easylife.data.util.WidgetConfig
import com.example.easylife.data.util.WidgetSaldoMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBookingTemplateUnitTest {

    @Test
    fun templatesAndWidgetConfig_serializeAndBuildReviewQueueCorrectly() {
        val list = listOf(
            QuickBookingTemplate(
                id = "t1",
                label = "Bäcker|Morgens",
                zweck = "Einkauf",
                amountText = "3,50",
                notiz = "Brötchen & Kaffee",
                isExpense = true,
                isBriefumschlag = false
            ),
            QuickBookingTemplate(
                id = "t2",
                label = "Sparen",
                zweck = "Rücklage",
                amountText = "50,00",
                notiz = "Monats-Umschlag",
                isExpense = false,
                isBriefumschlag = true
            )
        )

        val serialized = QuickBookingTemplateState.serializeTemplates(list)
        val restored = QuickBookingTemplateState.deserializeTemplates(serialized)
        assertEquals(2, restored.size)
        assertEquals("Bäcker|Morgens", restored[0].label)
        assertTrue(restored[0].isExpense)
        assertFalse(restored[0].isBriefumschlag)
        assertFalse(restored[1].isExpense)
        assertTrue(restored[1].isBriefumschlag)

        val cfg = WidgetConfig(
            saldoMode = WidgetSaldoMode.TOTAL,
            preferredBudgetName = "Einkauf",
            discreteMode = true,
            showQuickBarOnHome = false
        )
        val cfgRestored = QuickBookingTemplateState.deserializeWidgetConfig(
            QuickBookingTemplateState.serializeWidgetConfig(cfg)
        )
        assertEquals(cfg, cfgRestored)

        // Discrete formatting vs normal formatting
        assertEquals("•••,•• €", QuickBookingTemplateState.formatAmountForWidget(1234.56, true))
        assertTrue(QuickBookingTemplateState.formatAmountForWidget(1234.56, false).contains("1.234,56"))

        // Queue entry conversion for 1-tap prefill
        val queue = QuickBookingTemplateState.toReviewQueue(list[0])
        assertTrue(queue.hasActiveEntry)
        assertEquals("Einkauf", queue.currentEntry?.zweckName)
        assertEquals("3,50", queue.currentEntry?.amountText)
        assertEquals("Brötchen & Kaffee", queue.currentEntry?.noteText)
    }
}
