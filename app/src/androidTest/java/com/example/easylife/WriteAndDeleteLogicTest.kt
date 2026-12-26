package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.Date

@RunWith(AndroidJUnit4::class)
class WriteAndDeleteLogicTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testSingleTransactionLifecycle() {
        runBlocking {
            val TAG = "TEST-WRITE-OPS"
            Log.i(TAG, "=== TEST 1: Single Transaction Lifecycle ===")

            val testDate = Date()
            val initialActiveCount = database.transaktionDao().getActiveCount()
            val cutoffTicks = DateTimeUtils.getTodayEndTicks()
            val initialSaldo = repository.getSaldoValues(cutoffTicks)

            // 1. Create single expense (Supermarkt is :Ausgaben)
            val newTxId = repository.saveSingleTransaction(
                id = 0,
                zweck = "Supermarkt",
                amount = 45.50,
                date = testDate,
                notiz = "Supermarkt Test",
                saldoVisibility = true
            ).toInt()

            assertTrue(newTxId > 0)
            val createdTx = database.transaktionDao().getById(newTxId)
            assertNotNull(createdTx)
            assertEquals("-45,50", createdTx?.betrag)
            assertEquals("Supermarkt", createdTx?.zweck)
            assertEquals("Supermarkt Test", createdTx?.notiz)
            assertEquals(true, createdTx?.contentVisibility)
            assertEquals(false, createdTx?.orderVisibility)
            assertNull(createdTx?.auftragsId)

            // Verify saldo updated
            val updatedSaldo = repository.getSaldoValues(cutoffTicks)
            assertEquals((initialSaldo.mainSaldo ?: 0.0) - 45.50, updatedSaldo.mainSaldo ?: 0.0, 0.01)

            // 2. Edit single expense (change amount & zweck)
            repository.saveSingleTransaction(
                id = newTxId,
                oldZweck = "Supermarkt",
                zweck = "Miete",
                amount = 50.00,
                date = testDate,
                notiz = "Geänderte Notiz",
                saldoVisibility = true
            )

            val editedTx = database.transaktionDao().getById(newTxId)
            assertNotNull(editedTx)
            assertEquals("-50,00", editedTx?.betrag)
            assertEquals("Miete", editedTx?.zweck)
            assertEquals("Geänderte Notiz", editedTx?.notiz)

            // 3. Soft Delete single transaction
            repository.softDeleteTransaction(newTxId)
            val deletedTx = database.transaktionDao().getById(newTxId)
            assertNotNull(deletedTx)
            assertEquals(false, deletedTx?.contentVisibility)

            // Verify saldo reverted back after soft delete
            val finalSaldo = repository.getSaldoValues(cutoffTicks)
            assertEquals(initialSaldo.mainSaldo ?: 0.0, finalSaldo.mainSaldo ?: 0.0, 0.01)
            assertEquals(initialActiveCount, database.transaktionDao().getActiveCount())
            Log.i(TAG, "PASSED: Single Transaction Lifecycle Test")
        }
    }

    @Test
    fun testRecurringOrderLifecycleAndBulkGeneration() {
        runBlocking {
            val TAG = "TEST-WRITE-OPS"
            Log.i(TAG, "=== TEST 2: Recurring Order Lifecycle & Bulk Generation ===")

            val cal = Calendar.getInstance().apply {
                set(2025, Calendar.JANUARY, 1, 0, 0, 0)
            }
            val startDate = cal.time

            // Create 12 monthly recurring transactions of Kindergeld (Kindergeld is :Einnahmen)
            val orderId = repository.createRecurringOrder(
                zweck = "Kindergeld",
                amount = 100.00,
                startDate = startDate,
                notiz = "Monatliches Kindergeld",
                intervalType = "Jeden Monat",
                count = 12
            )

            assertTrue(orderId > 0)

            // Verify 12 transactions generated in DB with orderId.1 .. orderId.12
            val seriesTxList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(12, seriesTxList.size)

            for (i in 0 until 12) {
                val tx = seriesTxList[i]
                assertEquals("$orderId.${i + 1}", tx.auftragsId)
                assertEquals("100,00", tx.betrag)
                assertEquals("Kindergeld", tx.zweck)
                assertEquals(true, tx.orderVisibility)
                assertEquals(true, tx.contentVisibility)
                assertEquals("12", tx.anzahlAnWiederholungen)
                assertEquals("Jeden Monat", tx.artAnWiederholungen)
            }

            Log.i(TAG, "PASSED: Recurring Order Bulk Generation Test (12 items generated)")
        }
    }

    @Test
    fun testRecurringOrderSoftDeleteModes() {
        runBlocking {
            val TAG = "TEST-WRITE-OPS"
            Log.i(TAG, "=== TEST 3: Recurring Order Soft Delete Modes ===")

            val cal = Calendar.getInstance().apply { set(2025, Calendar.JANUARY, 1, 0, 0, 0) }
            val orderId = repository.createRecurringOrder(
                zweck = "Miete",
                amount = 10.00,
                startDate = cal.time,
                notiz = "Monatliches Abo",
                intervalType = "Jeden Monat",
                count = 12
            )

            var seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(12, seriesList.size)

            // 1. Soft delete single instance (#3)
            val singleInstance = seriesList[2]
            repository.softDeleteTransaction(singleInstance.id)

            seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(11, seriesList.size)
            assertFalse(seriesList.any { it.id == singleInstance.id })

            // 2. Soft delete series from date onwards (from item #6 onwards)
            val item6 = seriesList[4] // item 6 in original list
            repository.softDeleteOrderSeries(orderId.toString(), fromTicks = item6.datum)

            seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertTrue(seriesList.size < 11)
            assertTrue(seriesList.all { it.datum!! < item6.datum!! })

            // 3. Soft delete entire series
            repository.softDeleteOrderSeries(orderId.toString())
            seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(0, seriesList.size)

            Log.i(TAG, "PASSED: Recurring Order Soft Delete Modes Test")
        }
    }

    @Test
    fun testBriefumschlagSaldoSeparation() {
        runBlocking {
            val TAG = "TEST-WRITE-OPS"
            Log.i(TAG, "=== TEST 4: Briefumschlag Saldo Separation ===")

            val cutoffTicks = DateTimeUtils.getTodayEndTicks()
            val initialSaldo = repository.getSaldoValues(cutoffTicks)

            // Create transaction assigned to Briefumschlag using an Income Zweck ("Kindergeld")
            val txId = repository.saveSingleTransaction(
                id = 0,
                zweck = "Kindergeld",
                amount = 200.00,
                date = Date(),
                notiz = "Geld im Briefumschlag",
                saldoVisibility = false
            ).toInt()

            val afterSaldo = repository.getSaldoValues(cutoffTicks)

            // Main saldo must remain unchanged, letter saldo must increase by 200.00 €
            assertEquals(initialSaldo.mainSaldo ?: 0.0, afterSaldo.mainSaldo ?: 0.0, 0.01)
            assertEquals((initialSaldo.letterSaldo ?: 0.0) + 200.00, afterSaldo.letterSaldo ?: 0.0, 0.01)

            // Cleanup
            repository.softDeleteTransaction(txId)
            Log.i(TAG, "PASSED: Briefumschlag Saldo Separation Test")
        }
    }
}
