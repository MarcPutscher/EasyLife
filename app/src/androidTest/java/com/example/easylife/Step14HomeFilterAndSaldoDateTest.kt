package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step14HomeFilterAndSaldoDateTest {

    private lateinit var database: EasyLifeDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = EasyLifeDatabase.getDatabase(context)
    }

    @Test
    fun customSaldoCutoffDate_excludesLaterTransactionsAndIncludesEarlierOnes() {
        runBlocking {
            val cal1 = Calendar.getInstance().apply { clear(); set(2096, Calendar.JANUARY, 10, 12, 0, 0) }
            val cal2 = Calendar.getInstance().apply { clear(); set(2096, Calendar.FEBRUARY, 20, 12, 0, 0) }
            val calCutoff = Calendar.getInstance().apply { clear(); set(2096, Calendar.JANUARY, 15, 0, 0, 0) }
            val calAfterBoth = Calendar.getInstance().apply { clear(); set(2096, Calendar.FEBRUARY, 28, 0, 0, 0) }

            val baseAtCutoff = database.transaktionDao().getSaldoValues(DateTimeUtils.dateEndOfDayTicks(calCutoff.time))
            val baseAfterBoth = database.transaktionDao().getSaldoValues(DateTimeUtils.dateEndOfDayTicks(calAfterBoth.time))

            val ids = mutableListOf<Int>()
            try {
                ids.add(
                    database.transaktionDao().insert(
                        TransaktionEntity(
                            zweck = "Step14TxJan",
                            betrag = "100,00",
                            datum = DateTimeUtils.dateToTicks(cal1.time),
                            datumanzeige = DateTimeUtils.formatDatumanzeige(cal1.time),
                            contentVisibility = true,
                            saldoVisibility = true,
                            balanceVisibility = true
                        )
                    ).toInt()
                )
                ids.add(
                    database.transaktionDao().insert(
                        TransaktionEntity(
                            zweck = "Step14TxFeb",
                            betrag = "250,00",
                            datum = DateTimeUtils.dateToTicks(cal2.time),
                            datumanzeige = DateTimeUtils.formatDatumanzeige(cal2.time),
                            contentVisibility = true,
                            saldoVisibility = false,
                            balanceVisibility = true
                        )
                    ).toInt()
                )

                val atCutoff = database.transaktionDao().getSaldoValues(DateTimeUtils.dateEndOfDayTicks(calCutoff.time))
                val afterBoth = database.transaktionDao().getSaldoValues(DateTimeUtils.dateEndOfDayTicks(calAfterBoth.time))

                assertEquals((baseAtCutoff.mainSaldo ?: 0.0) + 100.0, atCutoff.mainSaldo ?: 0.0, 0.001)
                assertEquals(baseAtCutoff.letterSaldo ?: 0.0, atCutoff.letterSaldo ?: 0.0, 0.001)

                assertEquals((baseAfterBoth.mainSaldo ?: 0.0) + 100.0, afterBoth.mainSaldo ?: 0.0, 0.001)
                assertEquals((baseAfterBoth.letterSaldo ?: 0.0) + 250.0, afterBoth.letterSaldo ?: 0.0, 0.001)
            } finally {
                ids.forEach { database.transaktionDao().deleteById(it) }
            }
        }
    }
}
