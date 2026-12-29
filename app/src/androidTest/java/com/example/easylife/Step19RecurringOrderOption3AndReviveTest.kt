package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step19RecurringOrderOption3AndReviveTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = EasyLifeDatabase.getDatabase(context)
        repository = TransaktionRepository(database)
    }

    @Test
    fun editRecurringOrder_supportsOption3EndDate_reviveSwitch_andBalanceVisibilityDirtyFlag() {
        runBlocking {
            val startCal = Calendar.getInstance().apply { clear(); set(2094, Calendar.JANUARY, 1, 0, 0, 0) }
            val endCal = Calendar.getInstance().apply { clear(); set(2094, Calendar.APRIL, 1, 0, 0, 0) }
            val startDate = startCal.time
            val endDate = endCal.time

            var orderId = 0L
            try {
                // 1. Create Option 2 series with 3 monthly items
                orderId = repository.createRecurringOrder(
                    zweck = "Supermarkt",
                    amount = 60.0,
                    startDate = startDate,
                    notiz = "Step19Test",
                    intervalType = "Jeden Monat",
                    count = 3,
                    saldoVisibility = true,
                    balanceVisibility = true
                )
                assertTrue(orderId > 0)

                val initialSeries = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
                assertEquals(3, initialSeries.size)

                // Soft-delete middle item (#2) -> active count becomes 2
                repository.softDeleteTransaction(initialSeries[1].id)
                assertEquals(2, database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString()).size)

                // 2. Edit with Revive_Switch = true + Option 3 EndDate (Jan, Feb, Mar, Apr = 4 items) + balanceVisibility = false
                repository.editRecurringOrderEditId2(
                    orderIdPrefix = orderId.toString(),
                    newZweck = "Supermarkt",
                    newAmount = 60.0,
                    newStartDate = startDate,
                    newNotiz = "Step19Test",
                    newIntervalType = "Jeden Monat",
                    newSpeziell = null,
                    targetCount = 4,
                    isBriefumschlag = false,
                    zweckChanged = false,
                    amountChanged = false,
                    notizChanged = false,
                    briefumschlagChanged = false,
                    reviveSwitch = true,
                    dateChanged = false,
                    scheduleChanged = true,
                    balanceVisibility = false,
                    balanceVisibilityChanged = true,
                    endDate = endDate
                )

                val updated = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
                assertEquals(4, updated.size)
                assertTrue(updated.all { it.auftragsOption == 3 })
                assertTrue(updated.all { it.anzahlAnWiederholungen == DateTimeUtils.formatDatumanzeige(endDate) })
                assertTrue(updated.all { it.balanceVisibility == false && it.balanceVisibilityString == "Nein" })
            } finally {
                if (orderId > 0) {
                    val items = database.transaktionDao().getActiveTransaktionenForOrder(orderId.toString())
                    repository.softDeleteOrderSeries(orderId.toString())
                    if (items.isNotEmpty()) {
                        repository.permanentDeleteTransaction(items.first().id, "$orderId.1")
                    }
                }
            }
        }
    }
}
