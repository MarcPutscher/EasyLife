package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step3TrashcanTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testStep3SoftDeleteSaldoExclusionTrashcanBundlingReviveAndOrphanCleanup() {
        runBlocking {
            val TAG = "STEP3-TEST"
            Log.i(TAG, "=== STEP 3 TEST: Soft-Delete, Trashcan Bundling, Revive & Orphan Cleanup ===")

            val cutoffTicks = DateTimeUtils.getTodayEndTicks()
            val initialActiveCount = database.transaktionDao().getActiveCount()
            val initialSaldo = repository.getSaldoValues(cutoffTicks)

            val cal = Calendar.getInstance().apply { set(2026, Calendar.APRIL, 1, 10, 0, 0) }
            val testDate = cal.time

            // 1. Create single transaction (Supermarkt = 100 € Expense)
            val tx1Id = repository.saveSingleTransaction(
                id = 0,
                zweck = "Supermarkt",
                amount = 100.00,
                date = testDate,
                notiz = "Trashcan Test Single"
            ).toInt()

            assertTrue(tx1Id > 0)
            assertEquals(initialActiveCount + 1, database.transaktionDao().getActiveCount())
            val saldoWithTx1 = repository.getSaldoValues(cutoffTicks)
            assertEquals((initialSaldo.mainSaldo ?: 0.0) - 100.00, saldoWithTx1.mainSaldo ?: 0.0, 0.01)

            // 2. Soft-delete tx1 -> verify immediately excluded from active list and saldo
            repository.softDeleteTransaction(tx1Id)
            val softDeletedTx1 = database.transaktionDao().getById(tx1Id)
            assertNotNull(softDeletedTx1)
            assertEquals(false, softDeletedTx1?.contentVisibility)
            assertEquals(initialActiveCount, database.transaktionDao().getActiveCount())

            val saldoAfterSoftDelete = repository.getSaldoValues(cutoffTicks)
            assertEquals(initialSaldo.mainSaldo ?: 0.0, saldoAfterSoftDelete.mainSaldo ?: 0.0, 0.01)

            // 3. Create a recurring order series (Miete = 3 monthly payments of 500 €)
            val orderId = repository.createRecurringOrder(
                zweck = "Miete",
                amount = 500.00,
                startDate = testDate,
                notiz = "Trashcan Series Test",
                intervalType = "Jeden Monat",
                count = 3
            )
            assertTrue(orderId > 0)

            val seriesListBefore = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, seriesListBefore.size)

            // Soft-delete the entire order series
            repository.softDeleteOrderSeries(orderId.toString())
            val seriesListAfterSoftDelete = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(0, seriesListAfterSoftDelete.size)

            // 4. Verify Trashcan Bundling & Deduplication logic
            val trashcanBundled = repository.getTrashcanBundledItems()
            val singleItem = trashcanBundled.singleItems.find { it.transaktion.id == tx1Id }
            val seriesBundledItem = trashcanBundled.seriesItems.find { it.transaktion.auftragsId?.startsWith("$orderId.") == true }

            assertNotNull(singleItem) // Single item in single section
            assertNotNull(seriesBundledItem) // Exactly 1 bundled representative entry for order series
            assertEquals(1, trashcanBundled.seriesItems.count { it.transaktion.auftragsId?.startsWith("$orderId.") == true })

            // 5. Test Revive (Wiederherstellen)
            // Revive single item
            repository.reviveTransaction(tx1Id, null)
            val revivedTx1 = database.transaktionDao().getById(tx1Id)
            assertEquals(true, revivedTx1?.contentVisibility)

            // Revive series items
            repository.reviveTransaction(seriesListBefore.first().id, "$orderId.1")
            val revivedSeriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, revivedSeriesList.size)

            // 6. Test Permanent Delete & Orphan Cleanup ("Verwaiste Auftrag-Bereinigung")
            // Soft-delete series again
            repository.softDeleteOrderSeries(orderId.toString())

            // Permanently delete series
            repository.permanentDeleteTransaction(seriesListBefore.first().id, "$orderId.1")

            val remainingSeriesTx = database.transaktionDao().getAllTransaktionen().filter { it.auftragsId?.startsWith("$orderId.") == true }
            assertEquals(0, remainingSeriesTx.size)

            // Verify orphaned Auftrag row with orderId was cleaned up from database
            val orphanedAuftrag = database.auftragDao().getById(orderId.toInt())
            assertNull(orphanedAuftrag)

            // Cleanup single tx1
            repository.permanentDeleteTransaction(tx1Id, null)
            Log.i(TAG, "PASSED: Step 3 Trashcan Test (Soft-Delete, Bundling, Revive, Orphan Cleanup)")
        }
    }

    @Test
    fun testMainListSoftDeleteDirectlyAppearsAtTopInTrashcan() {
        runBlocking {
            val TAG = "STEP3-TEST"
            Log.i(TAG, "=== STEP 3 TEST: Main List Soft-Delete Directly Appears At Top In Trashcan ===")

            val cal = Calendar.getInstance().apply { set(2023, Calendar.JANUARY, 15, 12, 0, 0) } // older date (2023)
            val oldDate = cal.time

            // 1. Create a transaction in main list
            val newTxId = repository.saveSingleTransaction(
                id = 0,
                zweck = "TestSoftDeleteFlow",
                amount = 123.45,
                date = oldDate,
                notiz = "Freshly deleted from main list"
            ).toInt()

            assertTrue(newTxId > 0)

            // 2. Soft-delete in main list
            repository.softDeleteTransaction(newTxId)

            // 3. Immediately query Trashcan items -> must appear at the top (index 0) of singleItems!
            val trashcanItems = repository.getTrashcanBundledItems()
            assertNotNull(trashcanItems.singleItems)
            assertTrue(trashcanItems.singleItems.isNotEmpty())

            val topTrashcanItem = trashcanItems.singleItems.first()
            assertEquals(newTxId, topTrashcanItem.transaktion.id)
            assertEquals("TestSoftDeleteFlow", topTrashcanItem.transaktion.zweck)

            // Cleanup
            repository.permanentDeleteTransaction(newTxId, null)
            Log.i(TAG, "PASSED: Main List Soft-Delete Directly Appears At Top In Trashcan Test")
        }
    }
}
