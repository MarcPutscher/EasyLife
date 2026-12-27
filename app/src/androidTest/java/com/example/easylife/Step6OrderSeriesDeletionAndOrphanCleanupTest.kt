package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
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
class Step6OrderSeriesDeletionAndOrphanCleanupTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testStep6OrderSeriesDeletionAndOrphanCleanup() {
        runBlocking {
            val TAG = "STEP6-TEST"
            Log.i(TAG, "=== STEP 6 TEST: Order Series Deletion & Orphan Cleanup ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create a recurring order with 5 transactions ("99.1" .. "99.5")
            val orderId = repository.createRecurringOrder(
                zweck = "Supermarkt",
                amount = 45.00,
                startDate = startDate,
                notiz = "Order Series Deletion Test",
                intervalType = "Jede Woche",
                count = 5
            )
            assertTrue(orderId > 0)

            val activeSeriesBefore = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(5, activeSeriesBefore.size)

            // Verify auftragsId strings: "orderId.1", "orderId.2", ..., "orderId.5"
            for (i in 0 until 5) {
                assertEquals("$orderId.${i + 1}", activeSeriesBefore[i].auftragsId)
            }

            // Verify Auftrag row exists in database
            val auftragBefore = database.auftragDao().getById(orderId.toInt())
            assertNotNull(auftragBefore)

            // 2. Soft-delete "orderId.2" using "Alle mit dieser Auftrag-ID entfernen"
            val item2 = activeSeriesBefore[1] // "orderId.2"
            val orderPrefix = item2.auftragsId!!.substringBefore('.') // extracts orderId as string

            repository.softDeleteOrderSeries(orderPrefix)

            // Verify ALL 5 transactions ("orderId.1" - "orderId.5") are now soft-deleted (contentVisibility = false)
            val activeSeriesAfterSoftDelete = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(0, activeSeriesAfterSoftDelete.size)

            // Verify all 5 appear in Trashcan items
            val trashcanBundled = repository.getTrashcanBundledItems()
            val trashcanItem = trashcanBundled.seriesItems.find { it.transaktion.auftragsId?.startsWith("$orderId.") == true }
            assertNotNull(trashcanItem)

            // 3. Permanently delete the series in the Trashcan
            repository.permanentDeleteTransaction(trashcanItem!!.transaktion.id, trashcanItem.transaktion.auftragsId)

            // 4. Verify all 5 transactions AND the Auftrag(orderId) entry are COMPLETELY REMOVED from the DB
            val remainingTxList = database.transaktionDao().getAllTransaktionen().filter {
                it.auftragsId?.startsWith("$orderId.") == true || it.auftragsId == orderId.toString()
            }
            assertEquals(0, remainingTxList.size)

            val orphanedAuftrag = database.auftragDao().getById(orderId.toInt())
            assertNull(orphanedAuftrag)

            Log.i(TAG, "PASSED: Step 6 Order Series Deletion & Orphan Cleanup Test")
        }
    }

    @Test
    fun testStep6EditScreenDeletionOptionsWithDotAuftragsId() {
        runBlocking {
            val TAG = "STEP6-TEST"
            Log.i(TAG, "=== STEP 6 TEST: Edit Screen Deletion Options With Dot AuftragsId ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create a series of 5 transactions (e.g. orderId = 15)
            val orderId = repository.createRecurringOrder(
                zweck = "Kindergeld",
                amount = 250.00,
                startDate = startDate,
                notiz = "Edit Screen Deletion Test",
                intervalType = "Jeden Monat",
                count = 5
            )
            assertTrue(orderId > 0)

            val series = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(5, series.size)
            val item3 = series[2] // "orderId.3"

            // Extract orderPrefix from "orderId.3"
            val orderPrefix = item3.auftragsId!!.substringBefore('.')
            assertEquals(orderId.toString(), orderPrefix)

            // 2. Option 3: Delete series from item3 onwards (softDeleteOrderSeries with fromTicks = item3.datum)
            repository.softDeleteOrderSeries(orderPrefix, fromTicks = item3.datum)

            // Verify items #1 and #2 remain active (2 active), items #3, #4, #5 soft-deleted!
            val activeAfterPartial = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(2, activeAfterPartial.size)
            assertEquals(series[0].id, activeAfterPartial[0].id)
            assertEquals(series[1].id, activeAfterPartial[1].id)

            // 3. Option 2: Delete entire series via orderPrefix
            repository.softDeleteOrderSeries(orderPrefix)

            val activeAfterFull = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(0, activeAfterFull.size)

            // 4. Clean up permanently in trashcan
            repository.permanentDeleteTransaction(series[0].id, series[0].auftragsId)
            val orphanedAuftrag = database.auftragDao().getById(orderId.toInt())
            assertNull(orphanedAuftrag)

            Log.i(TAG, "PASSED: Edit Screen Deletion Options With Dot AuftragsId Test")
        }
    }
}
