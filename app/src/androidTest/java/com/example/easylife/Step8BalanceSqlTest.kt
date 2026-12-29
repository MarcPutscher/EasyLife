package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step8BalanceSqlTest {

    private lateinit var database: EasyLifeDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = EasyLifeDatabase.getDatabase(context)
    }

    @Test
    fun sqlBalanceAggregation_computesExactRestKontoRestBarRestBriefumschlagAndGesamtRestgeld() {
        runBlocking {
            val testYear = 2098
            val cal = Calendar.getInstance().apply {
                clear()
                set(testYear, Calendar.MAY, 15, 12, 0, 0)
            }
            val ticks = DateTimeUtils.dateToTicks(cal.time)
            val displayDate = DateTimeUtils.formatDatumanzeige(cal.time)

            val insertedIds = mutableListOf<Int>()
            try {
                val txList = listOf(
                    // Konto Einnahmen: +1.500,00
                    TransaktionEntity(zweck = "Step8Gehalt", betrag = "1.500,00", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = true, saldoVisibility = true),
                    // Konto Ausgaben: -450,50
                    TransaktionEntity(zweck = "Step8Miete", betrag = "-450,50", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = true, saldoVisibility = true),
                    // Bar Einnahmen: +80,00
                    TransaktionEntity(zweck = "Step8BarEin", betrag = "80,00", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = true, saldoVisibility = true),
                    // Bar Ausgaben: -30,00
                    TransaktionEntity(zweck = "Step8BarAus", betrag = "-30,00", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = true, saldoVisibility = true),
                    // Briefumschlag Einnahmen: +200,00
                    TransaktionEntity(zweck = "Step8BriefEin", betrag = "200,00", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = true, saldoVisibility = false),
                    // Briefumschlag Ausgaben: -50,00
                    TransaktionEntity(zweck = "Step8BriefAus", betrag = "-50,00", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = true, saldoVisibility = false),
                    // Ignoriert per Balance_Visibility = false (darf NICHT einfließen)
                    TransaktionEntity(zweck = "Step8Miete", betrag = "-999,00", datum = ticks, datumanzeige = displayDate, contentVisibility = true, balanceVisibility = false, saldoVisibility = true),
                    // Im Papierkorb (Content_Visibility = false -> darf NICHT einfließen)
                    TransaktionEntity(zweck = "Step8Miete", betrag = "-888,00", datum = ticks, datumanzeige = displayDate, contentVisibility = false, balanceVisibility = true, saldoVisibility = true)
                )

                for (tx in txList) {
                    insertedIds.add(database.transaktionDao().insert(tx).toInt())
                }

                val profile = Balanceprofile(
                    id = 99,
                    outcomeAccount = listOf("Step8Miete:Ausgaben"),
                    incomeAccount = listOf("Step8Gehalt:Einnahmen"),
                    outcomeCash = listOf("Step8BarAus:Ausgaben"),
                    incomeCash = listOf("Step8BarEin:Einnahmen"),
                    letterOutcome = listOf("Step8BriefAus:Ausgaben"),
                    letterIncome = listOf("Step8BriefEin:Einnahmen")
                )

                val (startTicks, endTicks) = DateTimeUtils.periodBoundsTicks(testYear, Calendar.MAY)
                val aggregates = database.transaktionDao().getBalanceAggregatesInRange(startTicks, endTicks)
                val result = BalanceCalculator.calculate(profile, aggregates)

                // Rest Konto = 1500.00 - 450.50 = 1049.50
                assertEquals(1049.50, result.restKonto, 0.001)
                // Rest Bar = 80.00 - 30.00 = 50.00
                assertEquals(50.00, result.restBar, 0.001)
                // Rest Briefumschlag = 200.00 - 50.00 = 150.00
                assertEquals(150.00, result.restBriefumschlag, 0.001)
                // Gesamt-Restgeld = 1049.50 + 50.00 = 1099.50 (OHNE Briefumschlag)
                assertEquals(1099.50, result.gesamtRestgeld, 0.001)
                assertEquals(6, result.totalTransactionCount)
            } finally {
                for (id in insertedIds) {
                    database.transaktionDao().deleteById(id)
                }
            }
        }
    }
}
