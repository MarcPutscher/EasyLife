package com.example.easylife

import com.example.easylife.data.util.ArchivedReceipt
import com.example.easylife.data.util.ReceiptArchiveFilter
import com.example.easylife.data.util.ReceiptArchiveStorage
import com.example.easylife.data.util.WarrantyStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ReceiptArchiveUnitTest {

    private fun dateMillis(year: Int, monthOneBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, monthOneBased - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun warrantyStatus_andSerializationRoundTrip_workReliably() {
        val now = dateMillis(2026, 6, 15)

        val activeWarranty = ArchivedReceipt(
            id = "rec01",
            transaktionId = 42,
            title = "MediaMarkt Kopfhörer",
            zweckName = "Technik",
            amountText = "149,99 €",
            purchaseDateMillis = dateMillis(2025, 10, 1),
            warrantyMonths = 24,
            fileName = "receipt_42_rec01.webp",
            note = "SN|123-ABC\nOriginalkarton im Keller"
        )
        val expiringSoon = ArchivedReceipt(
            id = "rec02",
            transaktionId = null,
            title = "IKEA Schreibtischlampe",
            zweckName = "Haushalt",
            amountText = "39,99 €",
            purchaseDateMillis = dateMillis(2024, 7, 10),
            warrantyMonths = 24,
            fileName = "receipt_free_rec02.webp"
        )
        val expired = ArchivedReceipt(
            id = "rec03",
            transaktionId = 99,
            title = "Toaster",
            zweckName = "Küche",
            amountText = "24,99 €",
            purchaseDateMillis = dateMillis(2023, 1, 10),
            warrantyMonths = 24,
            fileName = "receipt_99_rec03.webp"
        )
        val noWarranty = ArchivedReceipt(
            id = "rec04",
            transaktionId = null,
            title = "REWE Einkauf",
            zweckName = "Einkauf",
            amountText = "42,10 €",
            purchaseDateMillis = dateMillis(2026, 6, 10),
            warrantyMonths = 0,
            fileName = "receipt_free_rec04.webp"
        )

        assertEquals(WarrantyStatus.ACTIVE, ReceiptArchiveStorage.evaluateWarrantyStatus(activeWarranty, now))
        assertEquals(WarrantyStatus.EXPIRING_SOON, ReceiptArchiveStorage.evaluateWarrantyStatus(expiringSoon, now))
        assertEquals(WarrantyStatus.EXPIRED, ReceiptArchiveStorage.evaluateWarrantyStatus(expired, now))
        assertEquals(WarrantyStatus.NONE, ReceiptArchiveStorage.evaluateWarrantyStatus(noWarranty, now))
        assertNull(ReceiptArchiveStorage.calculateWarrantyExpiryMillis(noWarranty.purchaseDateMillis, 0))
        assertNotNull(ReceiptArchiveStorage.calculateWarrantyExpiryMillis(activeWarranty.purchaseDateMillis, 24))

        val all = listOf(activeWarranty, expiringSoon, expired, noWarranty)

        // Filter tests
        val withWarranty = ReceiptArchiveStorage.filterAndSortReceipts(all, "", ReceiptArchiveFilter.WITH_WARRANTY, now)
        assertEquals(listOf("rec02", "rec01"), withWarranty.map { it.id })

        val onlyExpiring = ReceiptArchiveStorage.filterAndSortReceipts(all, "", ReceiptArchiveFilter.EXPIRING_SOON, now)
        assertEquals(listOf("rec02"), onlyExpiring.map { it.id })

        val searchHits = ReceiptArchiveStorage.filterAndSortReceipts(all, "mediamarkt", ReceiptArchiveFilter.ALL, now)
        assertEquals(listOf("rec01"), searchHits.map { it.id })

        // Pure JVM serialization round-trip (including pipe & newline characters in notes!)
        val serialized = ReceiptArchiveStorage.serializeReceipts(all)
        val restored = ReceiptArchiveStorage.deserializeReceipts(serialized)
        assertEquals(all.size, restored.size)
        assertEquals(activeWarranty.note, restored[0].note)
        assertEquals(activeWarranty.transaktionId, restored[0].transaktionId)
        assertEquals(expiringSoon.transaktionId, restored[1].transaktionId)
    }
}
