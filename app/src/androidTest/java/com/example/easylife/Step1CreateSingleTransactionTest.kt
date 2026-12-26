package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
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
class Step1CreateSingleTransactionTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testStep1ValidSingleTransactionCreation() {
        runBlocking {
            val TAG = "STEP1-TEST"
            Log.i(TAG, "=== STEP 1 TEST: Valid Single Transaction Creation ===")

            val cal = Calendar.getInstance().apply {
                set(2026, Calendar.JANUARY, 5, 14, 30, 0)
            }
            val testDate = cal.time

            val initialActiveCount = database.transaktionDao().getActiveCount()

            // 1. Create single expense (Supermarkt is :Ausgaben by default)
            val newTxId = repository.saveSingleTransaction(
                id = 0,
                zweck = "Supermarkt",
                amount = 45.50,
                date = testDate,
                notiz = "Wocheneinkauf",
                saldoVisibility = true,
                balanceVisibility = true
            ).toInt()

            assertTrue(newTxId > 0)
            val createdTx = database.transaktionDao().getById(newTxId)
            assertNotNull(createdTx)

            // Verify all column values match BUSINESS_LOGIC_WRITE_OPS.md Section 1 1:1
            assertEquals("-45,50", createdTx?.betrag)
            assertEquals("Supermarkt", createdTx?.zweck)
            assertEquals("Wocheneinkauf", createdTx?.notiz)
            assertEquals("Montag, 5.1.2026", createdTx?.datumanzeige)
            assertEquals(true, createdTx?.contentVisibility)
            assertEquals(true, createdTx?.saldoVisibility)
            assertEquals(true, createdTx?.balanceVisibility)
            assertEquals(false, createdTx?.orderVisibility)
            assertNull(createdTx?.auftragsId)
            assertNull(createdTx?.pseudotext)

            assertEquals(initialActiveCount + 1, database.transaktionDao().getActiveCount())

            // Clean up test entry
            repository.softDeleteTransaction(newTxId)
            Log.i(TAG, "PASSED: Valid Single Transaction Creation")
        }
    }

    @Test
    fun testStep1ValidationRules() {
        runBlocking {
            val TAG = "STEP1-TEST"
            Log.i(TAG, "=== STEP 1 TEST: Validation Rules ===")

            // Test zero amount rejection
            var zeroAmountRejected = false
            try {
                repository.saveSingleTransaction(
                    id = 0,
                    zweck = "Miete",
                    amount = 0.0,
                    date = Date(),
                    notiz = null
                )
            } catch (_: IllegalArgumentException) {
                zeroAmountRejected = true
            }
            assertTrue(zeroAmountRejected)

            // Test amount > 9999999 rejection
            var hugeAmountRejected = false
            try {
                repository.saveSingleTransaction(
                    id = 0,
                    zweck = "Miete",
                    amount = 10000000.0,
                    date = Date(),
                    notiz = null
                )
            } catch (_: IllegalArgumentException) {
                hugeAmountRejected = true
            }
            assertTrue(hugeAmountRejected)

            // Test blank zweck rejection
            var blankZweckRejected = false
            try {
                repository.saveSingleTransaction(
                    id = 0,
                    zweck = "   ",
                    amount = 10.0,
                    date = Date(),
                    notiz = null
                )
            } catch (_: IllegalArgumentException) {
                blankZweckRejected = true
            }
            assertTrue(blankZweckRejected)

            Log.i(TAG, "PASSED: Validation Rules")
        }
    }

    @Test
    fun testStep1SecondZweckComplementaryTransaction() {
        runBlocking {
            val TAG = "STEP1-TEST"
            Log.i(TAG, "=== STEP 1 TEST: Second Zweck Complementary Transaction ===")

            val initialActiveCount = database.transaktionDao().getActiveCount()
            val cal = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 10, 0, 0, 0) }

            val primaryTxId = repository.saveSingleTransaction(
                id = 0,
                zweck = "UmbuchungKonto",
                amount = 150.00,
                date = cal.time,
                notiz = "Umbuchung auf Taschengeld",
                saldoVisibility = true,
                balanceVisibility = true,
                secondZweck = "Taschengeld:Einnahmen"
            ).toInt()

            // 2 active transactions created at once
            assertEquals(initialActiveCount + 2, database.transaktionDao().getActiveCount())

            val primaryTx = database.transaktionDao().getById(primaryTxId)
            assertNotNull(primaryTx)
            assertEquals("-150,00", primaryTx?.betrag)
            assertEquals("UmbuchungKonto", primaryTx?.zweck)
            assertEquals("Dienstag, 10.2.2026", primaryTx?.datumanzeige)

            // Clean up
            repository.softDeleteTransaction(primaryTxId)
            Log.i(TAG, "PASSED: Second Zweck Complementary Transaction")
        }
    }

    @Test
    fun testStep1AddAndDeleteZweck() {
        runBlocking {
            val TAG = "STEP1-TEST"
            Log.i(TAG, "=== STEP 1 TEST: Add & Soft Delete Zweck ===")

            // 1. Add new Zweck
            val added = repository.addZweck("TestKategorieNeu", isIncome = false)
            assertTrue(added)

            // Duplicate addition should be rejected
            val duplicateAdded = repository.addZweck("TestKategorieNeu", isIncome = false)
            assertFalse(duplicateAdded)

            // 2. Try soft-deleting un-used Zweck (should succeed)
            val zweckEntity = database.zweckDao().findZweckByName("TestKategorieNeu")
            assertNotNull(zweckEntity)

            val deleteCount = repository.softDeleteZweckCascading(zweckEntity!!)
            assertTrue(deleteCount >= 0)

            Log.i(TAG, "PASSED: Add & Soft Delete Zweck Test")
        }
    }

    @Test
    fun testStep1CascadingZweckUpdateAndDelete() {
        runBlocking {
            val TAG = "STEP1-TEST"
            Log.i(TAG, "=== STEP 1 TEST: Cascading Zweck Update & Delete ===")

            // 1. Add new Zweck as Ausgaben
            val added = repository.addZweck("TestKaskade", isIncome = false)
            assertTrue(added)

            val zweckEntity = database.zweckDao().findZweckByName("TestKaskade")
            assertNotNull(zweckEntity)

            // 2. Create transaction using this Zweck
            val txId = repository.saveSingleTransaction(
                id = 0,
                zweck = "TestKaskade",
                amount = 75.00,
                date = Date(),
                notiz = "Kaskade Test"
            ).toInt()

            val initialTx = database.transaktionDao().getById(txId)
            assertNotNull(initialTx)
            assertEquals("-75,00", initialTx?.betrag) // expense

            // 3. Update Zweck cascading: rename to "TestKaskadeNeu" AND change direction to Einnahmen
            val updateSuccess = repository.updateZweckCascading(zweckEntity!!, newName = "TestKaskadeNeu", isIncome = true)
            assertTrue(updateSuccess > 0)

            // Verify transaction updated automatically
            val updatedTx = database.transaktionDao().getById(txId)
            assertNotNull(updatedTx)
            assertEquals("TestKaskadeNeu", updatedTx?.zweck)
            assertEquals("75,00", updatedTx?.betrag) // Sign converted to positive for Einnahmen!

            // 4. Soft delete Zweck cascading
            val updatedZweckEntity = database.zweckDao().findZweckByName("TestKaskadeNeu")
            assertNotNull(updatedZweckEntity)

            val deletedCount = repository.softDeleteZweckCascading(updatedZweckEntity!!)
            assertTrue(deletedCount > 0)

            // Verify both Zweck and linked transaction soft-deleted
            val deletedTx = database.transaktionDao().getById(txId)
            assertEquals(false, deletedTx?.contentVisibility)

            Log.i(TAG, "PASSED: Cascading Zweck Update & Delete Test")
        }
    }
}
