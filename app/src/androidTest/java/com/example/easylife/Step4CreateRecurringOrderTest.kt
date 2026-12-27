package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.NotificationScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step4CreateRecurringOrderTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testStep4QuickChoiceRecurringOrderCreation() {
        runBlocking {
            val TAG = "STEP4-TEST"
            Log.i(TAG, "=== STEP 4 TEST: Quick Choice Recurring Order Creation ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.MAY, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create 12 monthly recurring order for Kindergeld (Income)
            val orderId = repository.createRecurringOrder(
                zweck = "Kindergeld",
                amount = 250.00,
                startDate = startDate,
                notiz = "Monatliches Kindergeld",
                intervalType = "Jeden Monat",
                count = 12
            )

            assertTrue(orderId > 0)

            // Verify AuftragEntity saved in database
            val auftrag = database.auftragDao().getById(orderId.toInt())
            assertNotNull(auftrag)
            assertEquals("12", auftrag?.anzahlAnWiederholungen)
            assertEquals("Jeden Monat", auftrag?.artAnWiederholungen)

            // Verify 12 transactions generated in atomic @Transaction with orderId.1 .. orderId.12 pattern
            val seriesTxList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(12, seriesTxList.size)

            for (i in 0 until 12) {
                val tx = seriesTxList[i]
                assertEquals("$orderId.${i + 1}", tx.auftragsId) // orderId.1, orderId.2, ...
                assertEquals("250,00", tx.betrag)
                assertEquals("Kindergeld", tx.zweck)
                assertEquals("Monatliches Kindergeld", tx.notiz)
                assertEquals(true, tx.orderVisibility)
                assertEquals(true, tx.contentVisibility)
                assertEquals("12", tx.anzahlAnWiederholungen)
                assertEquals("Jeden Monat", tx.artAnWiederholungen)
            }

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(seriesTxList.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: Quick Choice Recurring Order Creation Test")
        }
    }

    @Test
    fun testStep4CustomRuleSpeziellTageAndWochenCreation() {
        runBlocking {
            val TAG = "STEP4-TEST"
            Log.i(TAG, "=== STEP 4 TEST: Custom Rule Speziell Tage & Wochen ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.JUNE, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Test "Spezielle Tage" with exact literal "Mo , Mi , Fr"
            val orderIdTage = repository.createRecurringOrder(
                zweck = "Miete",
                amount = 30.00,
                startDate = startDate,
                notiz = "Spezielle Tage Test",
                intervalType = "Spezielle Tage",
                speziell = "Mo , Mi , Fr",
                count = 6
            )

            assertTrue(orderIdTage > 0)
            val auftragTage = database.auftragDao().getById(orderIdTage.toInt())
            assertNotNull(auftragTage)
            assertEquals("Spezielle Tage", auftragTage?.artAnWiederholungen)
            assertEquals("Mo , Mi , Fr", auftragTage?.speziell)

            val seriesTageList = database.transaktionDao().getActiveTransaktionenForOrder(orderIdTage.toString())
            assertEquals(6, seriesTageList.size)
            assertEquals("$orderIdTage.1", seriesTageList[0].auftragsId)

            // 2. Test "Spezielle Wochen" with exact literal "derselbe Tag in jeder zweiten Woche"
            val orderIdWochen = repository.createRecurringOrder(
                zweck = "Supermarkt",
                amount = 80.00,
                startDate = startDate,
                notiz = "Zweiwöchentlich Einkauf",
                intervalType = "Spezielle Wochen",
                speziell = "derselbe Tag in jeder zweiten Woche",
                count = 4
            )

            assertTrue(orderIdWochen > 0)
            val auftragWochen = database.auftragDao().getById(orderIdWochen.toInt())
            assertNotNull(auftragWochen)
            assertEquals("Spezielle Wochen", auftragWochen?.artAnWiederholungen)
            assertEquals("derselbe Tag in jeder zweiten Woche", auftragWochen?.speziell)

            val seriesWochenList = database.transaktionDao().getActiveTransaktionenForOrder(orderIdWochen.toString())
            assertEquals(4, seriesWochenList.size)
            assertEquals("$orderIdWochen.1", seriesWochenList[0].auftragsId)

            // 3. Test Notification Scheduler Trigger
            val appContext = InstrumentationRegistry.getInstrumentation().targetContext
            NotificationScheduler.scheduleRecurringOrderNotification(
                context = appContext,
                orderId = orderIdWochen,
                zweck = "Supermarkt",
                amountStr = "80,00",
                intervalType = "Spezielle Wochen"
            )

            // Cleanup
            repository.softDeleteOrderSeries(orderIdTage.toString())
            repository.permanentDeleteTransaction(seriesTageList.first().id, "$orderIdTage.1")
            repository.softDeleteOrderSeries(orderIdWochen.toString())
            repository.permanentDeleteTransaction(seriesWochenList.first().id, "$orderIdWochen.1")

            Log.i(TAG, "PASSED: Custom Rule Speziell Tage & Wochen Test")
        }
    }
}
