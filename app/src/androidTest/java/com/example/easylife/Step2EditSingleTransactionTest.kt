package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step2EditSingleTransactionTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testStep2EditSingleTransactionAllFieldsAndDirectionChange() {
        runBlocking {
            val TAG = "STEP2-TEST"
            Log.i(TAG, "=== STEP 2 TEST: Edit Single Transaction ===")

            val cal1 = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 1, 10, 0, 0) }
            val date1 = cal1.time

            // 1. Create initial transaction (Miete = Expense)
            val txId = repository.saveSingleTransaction(
                id = 0,
                zweck = "Miete",
                amount = 500.00,
                date = date1,
                notiz = "Miete Januar",
                saldoVisibility = true,
                balanceVisibility = true
            ).toInt()

            assertTrue(txId > 0)
            val initialTx = database.transaktionDao().getById(txId)
            assertNotNull(initialTx)
            assertEquals("-500,00", initialTx?.betrag)
            assertEquals("Miete", initialTx?.zweck)
            assertEquals("Miete Januar", initialTx?.notiz)
            assertEquals("Donnerstag, 1.1.2026", initialTx?.datumanzeige)
            assertEquals(true, initialTx?.saldoVisibility)

            // Capture zweck prevalence before edit
            val mieteEntityBefore = database.zweckDao().findZweckByName("Miete")
            val kindergeldEntityBefore = database.zweckDao().findZweckByName("Kindergeld")
            val mietePrevBefore = mieteEntityBefore?.benutzerdefinierterPrevalence ?: 0
            val kindergeldPrevBefore = kindergeldEntityBefore?.benutzerdefinierterPrevalence ?: 0

            // 2. Edit transaction: Amount = 550.00, Date = 02.01.2026, Notiz = "Erhöhte Miete"
            val cal2 = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 2, 10, 0, 0) }
            val date2 = cal2.time

            repository.saveSingleTransaction(
                id = txId,
                oldZweck = "Miete",
                zweck = "Miete",
                amount = 550.00,
                date = date2,
                notiz = "Erhöhte Miete",
                saldoVisibility = false // switched to Briefumschlag
            )

            val editedTx1 = database.transaktionDao().getById(txId)
            assertNotNull(editedTx1)
            assertEquals("-550,00", editedTx1?.betrag)
            assertEquals("Miete", editedTx1?.zweck)
            assertEquals("Erhöhte Miete", editedTx1?.notiz)
            assertEquals("Freitag, 2.1.2026", editedTx1?.datumanzeige)
            assertEquals(false, editedTx1?.saldoVisibility) // Briefumschlag

            // 3. Edit transaction: Switch Zweck from "Miete" (Expense) to "Kindergeld" (Income)
            repository.saveSingleTransaction(
                id = txId,
                oldZweck = "Miete",
                zweck = "Kindergeld",
                amount = 250.00,
                date = date2,
                notiz = "Kindergeld Gutschrift",
                saldoVisibility = true
            )

            val editedTx2 = database.transaktionDao().getById(txId)
            assertNotNull(editedTx2)
            assertEquals("250,00", editedTx2?.betrag) // Sign converted from - to + for Income!
            assertEquals("Kindergeld", editedTx2?.zweck)
            assertEquals("Kindergeld Gutschrift", editedTx2?.notiz)

            // 4. Verify Prevalence adjustments: Miete decremented by -1, Kindergeld incremented by +1
            val mieteEntityAfter = database.zweckDao().findZweckByName("Miete")
            val kindergeldEntityAfter = database.zweckDao().findZweckByName("Kindergeld")

            assertEquals(
                Math.max(0, mietePrevBefore - 1),
                mieteEntityAfter?.benutzerdefinierterPrevalence ?: 0
            )
            assertEquals(
                kindergeldPrevBefore + 1,
                kindergeldEntityAfter?.benutzerdefinierterPrevalence ?: 0
            )

            // Clean up test entry
            repository.softDeleteTransaction(txId)
            Log.i(TAG, "PASSED: Step 2 Edit Single Transaction Test")
        }
    }

    @Test
    fun testStep2EditWithSecondZweckAndValidationErrors() {
        runBlocking {
            val TAG = "STEP2-TEST"
            Log.i(TAG, "=== STEP 2 TEST: Edit with Second Zweck & Validation Errors ===")

            val initialActiveCount = database.transaktionDao().getActiveCount()
            val testDate = Calendar.getInstance().time

            // 1. Validation rule checks (amount <= 0, amount > 9999999, blank zweck)
            var zeroAmountError: String? = null
            try {
                repository.saveSingleTransaction(id = 0, zweck = "Miete", amount = 0.0, date = testDate, notiz = null)
            } catch (e: IllegalArgumentException) {
                zeroAmountError = e.message
            }
            assertEquals("Der Betrag muss größer als 0,00 € sein.", zeroAmountError)

            var hugeAmountError: String? = null
            try {
                repository.saveSingleTransaction(id = 0, zweck = "Miete", amount = 10000000.0, date = testDate, notiz = null)
            } catch (e: IllegalArgumentException) {
                hugeAmountError = e.message
            }
            assertEquals("Der maximale Betrag beträgt 9.999.999,00 €.", hugeAmountError)

            var blankZweckError: String? = null
            try {
                repository.saveSingleTransaction(id = 0, zweck = "   ", amount = 50.0, date = testDate, notiz = null)
            } catch (e: IllegalArgumentException) {
                blankZweckError = e.message
            }
            assertEquals("Es wurde kein Zweck ausgewählt.", blankZweckError)

            // 2. Create single transaction
            val txId = repository.saveSingleTransaction(
                id = 0,
                zweck = "Supermarkt",
                amount = 40.00,
                date = testDate,
                notiz = "Einkauf Test"
            ).toInt()

            assertEquals(initialActiveCount + 1, database.transaktionDao().getActiveCount())

            // 3. Edit transaction AND specify a Komplementärbuchung (secondZweck)
            repository.saveSingleTransaction(
                id = txId,
                oldZweck = "Supermarkt",
                zweck = "Supermarkt",
                amount = 40.00,
                date = testDate,
                notiz = "Einkauf Test mit Komplementärbuchung",
                secondZweck = "Kindergeld:Einnahmen"
            )

            // Verify a second transaction was inserted
            assertEquals(initialActiveCount + 2, database.transaktionDao().getActiveCount())

            // Cleanup
            repository.softDeleteTransaction(txId)
            Log.i(TAG, "PASSED: Edit with Second Zweck & Validation Errors Test")
        }
    }

    @Test
    fun testStep2ComplementaryTransactionEditBothVsSingleAndDeleteBothVsSingle() {
        runBlocking {
            val TAG = "STEP2-TEST"
            Log.i(TAG, "=== STEP 2 TEST: Complementary Edit Both/Single & Delete Both/Single ===")

            val cal1 = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 10, 12, 0, 0) }
            val date1 = cal1.time

            // 1. Create primary transaction with complementary transaction
            val primaryTxId = repository.saveSingleTransaction(
                id = 0,
                zweck = "Supermarkt",
                amount = 80.00,
                date = date1,
                notiz = "Umbuchung Test",
                secondZweck = "Kindergeld:Einnahmen"
            ).toInt()

            // Find complementary transaction
            val compTxWithZweck = repository.findComplementaryTransaction(primaryTxId)
            assertNotNull(compTxWithZweck)
            val compTxId = compTxWithZweck!!.transaktion.id

            val primaryTx = database.transaktionDao().getById(primaryTxId)
            val compTx = database.transaktionDao().getById(compTxId)
            assertNotNull(primaryTx)
            assertNotNull(compTx)
            assertEquals("-80,00", primaryTx?.betrag)
            assertEquals("80,00", compTx?.betrag)

            // 2. Test "Beide bearbeiten": Update amount to 100.00, date to 11.03.2026
            val cal2 = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 11, 12, 0, 0) }
            val date2 = cal2.time

            repository.saveBothTransactions(
                primaryId = primaryTxId,
                oldZweck = "Supermarkt",
                primaryZweck = "Supermarkt",
                amount = 100.00,
                date = date2,
                notiz = "Beide Aktualisiert",
                saldoVisibility = true,
                complementaryTxId = compTxId
            )

            val updatedPrimary = database.transaktionDao().getById(primaryTxId)
            val updatedComp = database.transaktionDao().getById(compTxId)
            assertEquals("-100,00", updatedPrimary?.betrag)
            assertEquals("100,00", updatedComp?.betrag)
            assertEquals("Mittwoch, 11.3.2026", updatedPrimary?.datumanzeige)
            assertEquals("Mittwoch, 11.3.2026", updatedComp?.datumanzeige)
            assertEquals("Beide Aktualisiert", updatedPrimary?.notiz)
            assertEquals("Beide Aktualisiert", updatedComp?.notiz)

            // 3. Test "Beide löschen": Soft delete both transactions in @Transaction
            repository.softDeleteBothTransactions(primaryTxId, compTxId)

            val deletedPrimary = database.transaktionDao().getById(primaryTxId)
            val deletedComp = database.transaktionDao().getById(compTxId)
            assertEquals(false, deletedPrimary?.contentVisibility)
            assertEquals(false, deletedComp?.contentVisibility)

            Log.i(TAG, "PASSED: Complementary Edit Both/Single & Delete Both/Single Test")
        }
    }
}
