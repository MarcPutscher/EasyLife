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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step5EditRecurringOrderTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
        repository = TransaktionRepository(database)
    }

    @Test
    fun testStep5EditId1SingleItemInSeries() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: EditID = 1 (Single Item in Series) ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.JULY, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create series of 5 monthly transactions
            val orderId = repository.createRecurringOrder(
                zweck = "Miete",
                amount = 500.00,
                startDate = startDate,
                notiz = "Miete Original",
                intervalType = "Jeden Monat",
                count = 5
            )
            assertTrue(orderId > 0)

            val seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(5, seriesList.size)

            val item2 = seriesList[1] // 2nd transaction in series

            // 2. Edit single transaction item2 (EditID = 1) -> amount = 550.00, notiz = "Miete erhöht"
            val cal2 = Calendar.getInstance().apply { set(2026, Calendar.AUGUST, 2, 0, 0, 0) }
            val date2 = cal2.time

            repository.saveSingleTransaction(
                id = item2.id,
                oldZweck = "Miete",
                zweck = "Miete",
                amount = 550.00,
                date = date2,
                notiz = "Miete erhöht"
            )

            // 3. Verify ONLY item2 updated; others remain unchanged
            val updatedItem2 = database.transaktionDao().getById(item2.id)
            assertNotNull(updatedItem2)
            assertEquals("-550,00", updatedItem2?.betrag)
            assertEquals("Miete erhöht", updatedItem2?.notiz)
            assertEquals("Sonntag, 2.8.2026", updatedItem2?.datumanzeige)

            val unchangedItem1 = database.transaktionDao().getById(seriesList[0].id)
            assertEquals("-500,00", unchangedItem1?.betrag)
            assertEquals("Miete Original", unchangedItem1?.notiz)

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(seriesList.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: EditID = 1 Test")
        }
    }

    @Test
    fun testStep5EditId2EntireSeries() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: EditID = 2 (Entire Series) ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.AUGUST, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create series of 4 transactions
            val orderId = repository.createRecurringOrder(
                zweck = "Supermarkt",
                amount = 40.00,
                startDate = startDate,
                notiz = "Einkauf Alt",
                intervalType = "Jede Woche",
                count = 4
            )
            assertTrue(orderId > 0)

            // 2. Edit entire series (EditID = 2) -> change amount to 60.00, count to 6
            val cal2 = Calendar.getInstance().apply { set(2026, Calendar.AUGUST, 5, 0, 0, 0) }
            val newStartDate = cal2.time

            repository.editRecurringOrderEditId2(
                orderIdPrefix = orderId.toString(),
                newZweck = "Supermarkt",
                newAmount = 60.00,
                newStartDate = newStartDate,
                newNotiz = "Einkauf Neu",
                newIntervalType = "Jede Woche",
                newSpeziell = null,
                targetCount = 6,
                isBriefumschlag = false
            )

            // 3. Verify all active transactions in series updated to -60,00 € and count expanded to 6
            val seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(6, seriesList.size)
            for (tx in seriesList) {
                assertEquals("-60,00", tx.betrag)
                assertEquals("Einkauf Neu", tx.notiz)
                assertEquals("6", tx.anzahlAnWiederholungen)
            }

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(seriesList.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: EditID = 2 Test")
        }
    }

    @Test
    fun testStep5EditId3SeriesFromHereOnwards() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: EditID = 3 (Series From Here Onwards) ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create series of 5 transactions
            val orderId = repository.createRecurringOrder(
                zweck = "Kindergeld",
                amount = 250.00,
                startDate = startDate,
                notiz = "Kindergeld Alt",
                intervalType = "Jeden Monat",
                count = 5
            )
            assertTrue(orderId > 0)

            val seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(5, seriesList.size)
            val item3 = seriesList[2] // 3rd item

            // 2. Edit from item3 onwards (EditID = 3) -> change amount to 300.00 €
            val cal3 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 1, 0, 0, 0) }
            val date3 = cal3.time

            repository.editRecurringOrderEditId3(
                orderIdPrefix = orderId.toString(),
                fromTxId = item3.id,
                newZweck = "Kindergeld",
                newAmount = 300.00,
                newStartDate = date3,
                newNotiz = "Kindergeld Erhöht",
                newIntervalType = "Jeden Monat",
                newSpeziell = null,
                targetCount = 3,
                isBriefumschlag = false
            )

            // 3. Verify items #1 and #2 remain 250,00 €, items #3 onwards updated to 300,00 €
            val updatedItem1 = database.transaktionDao().getById(seriesList[0].id)
            val updatedItem3 = database.transaktionDao().getById(item3.id)

            assertEquals("250,00", updatedItem1?.betrag)
            assertEquals("250,00", database.transaktionDao().getById(seriesList[1].id)?.betrag)
            assertEquals("300,00", updatedItem3?.betrag)
            assertEquals("Kindergeld Erhöht", updatedItem3?.notiz)

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(seriesList.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: EditID = 3 Test")
        }
    }

    @Test
    fun testStep5TimespanePopupShiftByDays() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: Timespane Popup Shift By Days ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create series of 3 transactions
            val orderId = repository.createRecurringOrder(
                zweck = "Miete",
                amount = 500.00,
                startDate = startDate,
                notiz = "Shift Test",
                intervalType = "Jeden Monat",
                count = 3
            )
            assertTrue(orderId > 0)

            val seriesBefore = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, seriesBefore.size)
            val initialTicksItem1 = seriesBefore[0].datum ?: 0

            // 2. Shift series forward by 5 days
            repository.shiftOrderSeriesByDays(orderId.toString(), timespanDays = 5)

            val seriesAfterForward = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            val shiftedTicksItem1 = seriesAfterForward[0].datum ?: 0
            val expectedForwardTicks = initialTicksItem1 + (5 * 86_400_000L * DateTimeUtils.TICKS_PER_MILLISECOND)
            assertEquals(expectedForwardTicks, shiftedTicksItem1)
            assertEquals("Dienstag, 6.10.2026", seriesAfterForward[0].datumanzeige)

            // 3. Shift series backward by 5 days
            repository.shiftOrderSeriesByDays(orderId.toString(), timespanDays = -5)

            val seriesAfterBackward = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(initialTicksItem1, seriesAfterBackward[0].datum ?: 0)
            assertEquals("Donnerstag, 1.10.2026", seriesAfterBackward[0].datumanzeige)

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(seriesBefore.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: Timespane Popup Shift By Days Test")
        }
    }

    @Test
    fun testStep5ActionSheetOrderPrefixParsingWithDot() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: ActionSheet Order Prefix Parsing With Dot ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create a series of 4 recurring transactions (e.g. orderId = 12)
            val orderId = repository.createRecurringOrder(
                zweck = "Supermarkt",
                amount = 75.00,
                startDate = startDate,
                notiz = "AuftragsID Dot Test",
                intervalType = "Jede Woche",
                count = 4
            )
            assertTrue(orderId > 0)

            // 2. Fetch transaction #3 which has auftragsId = "$orderId.3"
            val seriesList = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(4, seriesList.size)
            val item3 = seriesList[2]
            assertEquals("$orderId.3", item3.auftragsId)

            // 3. Extract orderIdPrefix via substringBefore(".")
            val orderIdPrefix = item3.auftragsId?.substringBefore('.')
            assertEquals(orderId.toString(), orderIdPrefix)

            // 4. Query active transactions using orderIdPrefix -> must find all 4 linked transactions
            val linkedSeries = database.transaktionDao().getActiveTransaktionenForOrder(orderIdPrefix!!)
            assertEquals(4, linkedSeries.size)

            // 5. Verify isFirstOrOnly logic for item3 ("12.3"):
            // seriesFromHere should contain item3 and item4 (2 items out of 4)
            val seriesFromHere = linkedSeries.filter { (it.datum ?: 0) >= (item3.datum ?: 0) }
            assertEquals(2, seriesFromHere.size)
            val isFirstOrOnly = (linkedSeries.size == seriesFromHere.size)
            assertEquals(false, isFirstOrOnly) // Should be false for item #3 -> shows Option 3 (EditID = 3)!

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(seriesList.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: ActionSheet Order Prefix Parsing With Dot Test")
        }
    }

    @Test
    fun testStep5ContentOnlySeriesUpdatePreservesIndividualDates() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: Content-Only Series Update Preserves Individual Dates ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create a series of 3 recurring transactions for Miete (500 €)
            val orderId = repository.createRecurringOrder(
                zweck = "Miete",
                amount = 500.00,
                startDate = startDate,
                notiz = "Original Note",
                intervalType = "Jeden Monat",
                count = 3
            )
            assertTrue(orderId > 0)

            val series = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, series.size)

            val item2Original = series[1]
            val item2OriginalTicks = item2Original.datum ?: 0L

            // 2. Individually shift item2's date by 5 days
            val calShift = Calendar.getInstance().apply {
                time = DateTimeUtils.ticksToDate(item2OriginalTicks)
                add(Calendar.DAY_OF_MONTH, 5)
            }
            val shiftedDate = calShift.time
            val shiftedTicks = DateTimeUtils.dateToTicks(shiftedDate)

            repository.saveSingleTransaction(
                id = item2Original.id,
                oldZweck = "Miete",
                zweck = "Miete",
                amount = 500.00,
                date = shiftedDate,
                notiz = "Individuell Verschoben"
            )

            val item2Shifted = database.transaktionDao().getById(item2Original.id)
            assertEquals(shiftedTicks, item2Shifted?.datum)

            // 3. Perform a content-only update via editRecurringOrderEditId2 (changing Zweck to Kindergeld, Amount to 600.00, Notiz to Inhalt Geändert, leaving schedule unchanged!)
            repository.editRecurringOrderEditId2(
                orderIdPrefix = orderId.toString(),
                newZweck = "Kindergeld",
                newAmount = 600.00,
                newStartDate = startDate,
                newNotiz = "Inhalt Geändert",
                newIntervalType = "Jeden Monat",
                newSpeziell = null,
                targetCount = 3,
                isBriefumschlag = false
            )

            // 4. Verify all 3 transactions have updated Zweck, Betrag, and Notiz
            val updatedSeries = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, updatedSeries.size)

            for (tx in updatedSeries) {
                assertEquals("Kindergeld", tx.zweck)
                assertEquals("600,00", tx.betrag)
                assertEquals("Inhalt Geändert", tx.notiz)
            }

            // CRUCIAL VERIFICATION: Item2's individually shifted date (shiftedTicks) MUST BE PRESERVED 100% INTACT!
            val updatedItem2 = database.transaktionDao().getById(item2Original.id)
            assertEquals(shiftedTicks, updatedItem2?.datum)

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(series.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: Content-Only Series Update Preserves Individual Dates Test")
        }
    }

    @Test
    fun testStep5DirtyFieldTrackingPreservesIndividualAmountsWhenOnlyZweckIsEdited() {
        runBlocking {
            val TAG = "STEP5-TEST"
            Log.i(TAG, "=== STEP 5 TEST: Dirty Field Tracking Preserves Individual Amounts ===")

            val cal = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 1, 0, 0, 0) }
            val startDate = cal.time

            // 1. Create a series of 3 recurring transactions for Supermarkt (initial amount = 50 €)
            val orderId = repository.createRecurringOrder(
                zweck = "Supermarkt",
                amount = 50.00,
                startDate = startDate,
                notiz = "Initial Series",
                intervalType = "Jeden Monat",
                count = 3
            )
            assertTrue(orderId > 0)

            val series = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, series.size)

            // 2. Set individual custom amounts on items #1, #2, #3: -50.00 €, -75.00 €, -100.00 €
            repository.saveSingleTransaction(id = series[0].id, oldZweck = "Supermarkt", zweck = "Supermarkt", amount = 50.00, date = startDate, notiz = "Tx 1")
            repository.saveSingleTransaction(id = series[1].id, oldZweck = "Supermarkt", zweck = "Supermarkt", amount = 75.00, date = startDate, notiz = "Tx 2")
            repository.saveSingleTransaction(id = series[2].id, oldZweck = "Supermarkt", zweck = "Supermarkt", amount = 100.00, date = startDate, notiz = "Tx 3")

            val tx1Before = database.transaktionDao().getById(series[0].id)
            val tx2Before = database.transaktionDao().getById(series[1].id)
            val tx3Before = database.transaktionDao().getById(series[2].id)

            assertEquals("-50,00", tx1Before?.betrag)
            assertEquals("-75,00", tx2Before?.betrag)
            assertEquals("-100,00", tx3Before?.betrag)

            // 3. Perform a series edit via editRecurringOrderEditId2 changing ONLY Zweck to "Miete" (amountChanged = false, notizChanged = false)
            repository.editRecurringOrderEditId2(
                orderIdPrefix = orderId.toString(),
                newZweck = "Miete",
                newAmount = 50.00, // passed clicked item's amount, but amountChanged = false!
                newStartDate = startDate,
                newNotiz = "Initial Series",
                newIntervalType = "Jeden Monat",
                newSpeziell = null,
                targetCount = 3,
                isBriefumschlag = false,
                zweckChanged = true,
                amountChanged = false, // DIRTY FIELD TRACKING: Amount was NOT changed!
                notizChanged = false,
                briefumschlagChanged = false
            )

            // 4. Verify all 3 transactions have updated Zweck ("Miete"), but PRESERVED their individual amounts (-50,00 €, -75,00 €, -100,00 €)!
            val tx1After = database.transaktionDao().getById(series[0].id)
            val tx2After = database.transaktionDao().getById(series[1].id)
            val tx3After = database.transaktionDao().getById(series[2].id)

            assertEquals("Miete", tx1After?.zweck)
            assertEquals("Miete", tx2After?.zweck)
            assertEquals("Miete", tx3After?.zweck)

            assertEquals("-50,00", tx1After?.betrag)
            assertEquals("-75,00", tx2After?.betrag)
            assertEquals("-100,00", tx3After?.betrag)

            // Cleanup
            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(series.first().id, "$orderId.1")
            Log.i(TAG, "PASSED: Dirty Field Tracking Preserves Individual Amounts Test")
        }
    }

    @Test
    fun testStep5EditId3DirtyFieldTrackingPreservesEarlierAndIndividualAmounts() {
        runBlocking {
            val cal = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 1, 0, 0, 0) }
            val startDate = cal.time

            val orderId = repository.createRecurringOrder(
                zweck = "Supermarkt",
                amount = 50.00,
                startDate = startDate,
                notiz = "Original",
                intervalType = "Jeden Monat",
                count = 3
            )
            assertTrue(orderId > 0)

            val series = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
            assertEquals(3, series.size)

            repository.saveSingleTransaction(id = series[0].id, oldZweck = "Supermarkt", zweck = "Supermarkt", amount = 50.00, date = DateTimeUtils.ticksToDate(series[0].datum!!), notiz = "Tx 1")
            repository.saveSingleTransaction(id = series[1].id, oldZweck = "Supermarkt", zweck = "Supermarkt", amount = 75.00, date = DateTimeUtils.ticksToDate(series[1].datum!!), notiz = "Tx 2")
            repository.saveSingleTransaction(id = series[2].id, oldZweck = "Supermarkt", zweck = "Supermarkt", amount = 100.00, date = DateTimeUtils.ticksToDate(series[2].datum!!), notiz = "Tx 3")

            // EditID = 3 starting from item #2: only change Notiz, leave Zweck/Betrag/Date/Schedule untouched
            repository.editRecurringOrderEditId3(
                orderIdPrefix = orderId.toString(),
                fromTxId = series[1].id,
                newZweck = "Supermarkt",
                newAmount = 75.00,
                newStartDate = DateTimeUtils.ticksToDate(series[1].datum!!),
                newNotiz = "Ab Termin 2 neu",
                newIntervalType = "Jeden Monat",
                newSpeziell = null,
                targetCount = 2,
                isBriefumschlag = false,
                zweckChanged = false,
                amountChanged = false,
                notizChanged = true,
                briefumschlagChanged = false,
                dateChanged = false,
                scheduleChanged = false
            )

            val tx1After = database.transaktionDao().getById(series[0].id)
            val tx2After = database.transaktionDao().getById(series[1].id)
            val tx3After = database.transaktionDao().getById(series[2].id)

            // Item #1 untouched
            assertEquals("Tx 1", tx1After?.notiz)
            assertEquals("-50,00", tx1After?.betrag)

            // Items #2 and #3 have new note, preserved individual amounts
            assertEquals("Ab Termin 2 neu", tx2After?.notiz)
            assertEquals("Ab Termin 2 neu", tx3After?.notiz)
            assertEquals("-75,00", tx2After?.betrag)
            assertEquals("-100,00", tx3After?.betrag)

            repository.softDeleteOrderSeries(orderId.toString())
            repository.permanentDeleteTransaction(series.first().id, "$orderId.1")
        }
    }
}
