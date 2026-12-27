package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.CompareCalculator
import com.example.easylife.data.util.ComparePeriod
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class Step9CompareSqlTest {

    private lateinit var database: EasyLifeDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = EasyLifeDatabase.getDatabase(context)
    }

    @Test
    fun sqlComparisonAcrossTwoMonths_computesExactDiffsAndYearlyTrend() {
        runBlocking {
            val testYear = 2097
            val janCal = Calendar.getInstance().apply { clear(); set(testYear, Calendar.JANUARY, 10, 12, 0, 0) }
            val febCal = Calendar.getInstance().apply { clear(); set(testYear, Calendar.FEBRUARY, 10, 12, 0, 0) }
            val janTicks = DateTimeUtils.dateToTicks(janCal.time)
            val febTicks = DateTimeUtils.dateToTicks(febCal.time)

            val insertedIds = mutableListOf<Int>()
            try {
                val txList = listOf(
                    TransaktionEntity(zweck = "Step9Gehalt", betrag = "2.000,00", datum = janTicks, contentVisibility = true, balanceVisibility = true),
                    TransaktionEntity(zweck = "Step9Miete", betrag = "-800,00", datum = janTicks, contentVisibility = true, balanceVisibility = true),
                    TransaktionEntity(zweck = "Step9Gehalt", betrag = "2.400,00", datum = febTicks, contentVisibility = true, balanceVisibility = true),
                    TransaktionEntity(zweck = "Step9Miete", betrag = "-850,00", datum = febTicks, contentVisibility = true, balanceVisibility = true)
                )
                for (tx in txList) {
                    insertedIds.add(database.transaktionDao().insert(tx).toInt())
                }

                val profile = Balanceprofile(
                    id = 97,
                    outcomeAccount = listOf("Step9Miete:Ausgaben"),
                    incomeAccount = listOf("Step9Gehalt:Einnahmen")
                )

                val (janStart, janEnd) = DateTimeUtils.periodBoundsTicks(testYear, Calendar.JANUARY)
                val (febStart, febEnd) = DateTimeUtils.periodBoundsTicks(testYear, Calendar.FEBRUARY)
                val (yearStart, yearEnd) = DateTimeUtils.periodBoundsTicks(testYear, null)

                val calcJan = BalanceCalculator.calculate(profile, database.transaktionDao().getBalanceAggregatesInRange(janStart, janEnd))
                val calcFeb = BalanceCalculator.calculate(profile, database.transaktionDao().getBalanceAggregatesInRange(febStart, febEnd))
                val calcYear = BalanceCalculator.calculate(profile, database.transaktionDao().getBalanceAggregatesInRange(yearStart, yearEnd))

                val compared = CompareCalculator.compare(
                    ComparePeriod(testYear, Calendar.FEBRUARY), calcFeb,
                    ComparePeriod(testYear, Calendar.JANUARY), calcJan
                )

                // Feb Restgeld = 1550, Jan Restgeld = 1200 -> Diff = +350
                assertEquals(1550.0, compared.rows[9].valueA, 0.001)
                assertEquals(1200.0, compared.rows[9].valueB, 0.001)
                assertEquals(350.0, compared.rows[9].signedDiff, 0.001)

                // Jahres-Restgeld = 1200 + 1550 = 2750
                assertEquals(2750.0, calcYear.gesamtRestgeld, 0.001)
            } finally {
                for (id in insertedIds) {
                    database.transaktionDao().deleteById(id)
                }
            }
        }
    }
}
