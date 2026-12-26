package com.example.easylife

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.easylife.data.dao.EasyLifeDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class DatabaseDataCheckTest {

    private lateinit var database: EasyLifeDatabase

    @Before
    fun setUp() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        database = EasyLifeDatabase.getDatabase(appContext)
    }

    @Test
    fun verifyDatabaseIntegrity() {
        runBlocking {
            val TAG = "DATA-CHECK"

            // 1. Gesamtanzahl aller Transaktionen, Kategorien und Konten
            val totalTrans = database.transaktionDao().getTotalCount()
            val activeTrans = database.transaktionDao().getActiveCount()
            val zweckCount = database.zweckDao().getCount()
            val categoryCount = database.categoryDao().getCount()
            val helperBalanceCount = database.helperBalanceDao().getCount()

            Log.i(TAG, "=== 1. COUNTS ===")
            Log.i(TAG, "Gesamtanzahl Transaktionen: $totalTrans (Aktiv: $activeTrans)")
            Log.i(TAG, "Kategorien (Zweck): $zweckCount, Category: $categoryCount")
            Log.i(TAG, "Konten (HelperBalanceprofile): $helperBalanceCount")

            assertEquals(8040, totalTrans)
            assertEquals(2558, activeTrans)
            assertEquals(58, zweckCount)
            assertEquals(1, categoryCount)
            assertEquals(2, helperBalanceCount)

            // 2. Gesamtsumme aller Einnahmen und Ausgaben (exakt mit BigDecimal)
            val allTrans = database.transaktionDao().getAllTransaktionen()
            var totalEinnahmen = BigDecimal.ZERO
            var totalAusgaben = BigDecimal.ZERO
            var totalNetto = BigDecimal.ZERO

            for (trans in allTrans) {
                val betragStr = trans.betrag?.replace(',', '.')?.trim() ?: continue
                try {
                    val amount = BigDecimal(betragStr)
                    totalNetto = totalNetto.add(amount)
                    if (amount > BigDecimal.ZERO) {
                        totalEinnahmen = totalEinnahmen.add(amount)
                    } else {
                        totalAusgaben = totalAusgaben.add(amount)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Fehler beim Parsen von Betrag: $betragStr", e)
                }
            }

            Log.i(TAG, "=== 2. FINANCIAL TOTALS ===")
            Log.i(TAG, "Gesamtsumme Einnahmen: $totalEinnahmen €")
            Log.i(TAG, "Gesamtsumme Ausgaben: $totalAusgaben €")
            Log.i(TAG, "Gesamtsumme Netto: $totalNetto €")

            assertEquals(BigDecimal("49782.04"), totalEinnahmen)
            assertEquals(BigDecimal("-1560145.95"), totalAusgaben)
            assertEquals(BigDecimal("-1510363.91"), totalNetto)

            // 3. Anzahl verknüpfter Transaktionen
            val linkedTrans = database.transaktionDao().getTransaktionenWithAuftrag()
            val validLinkedCount = linkedTrans.count { !it.transaktion.auftragsId.isNullOrEmpty() }

            Log.i(TAG, "=== 3. LINKED TRANSACTIONS ===")
            Log.i(TAG, "Verknüpfte Transaktionen (mit Auftrags_id): $validLinkedCount")

            assertEquals(7011, validLinkedCount)

            // 4. Stichprobe des ältesten und neuesten Datums (C#-DateTime-Ticks)
            val oldest = database.transaktionDao().getOldestTransaktion()
            val newest = database.transaktionDao().getNewestTransaktion()

            Log.i(TAG, "=== 4. DATE RANGE ===")
            assertNotNull(oldest)
            assertNotNull(newest)
            Log.i(TAG, "Ältester Eintrag: ID=${oldest?.id}, Datum=${oldest?.datum} ('${oldest?.datumanzeige}'), Zweck='${oldest?.zweck}', Betrag='${oldest?.betrag}'")
            Log.i(TAG, "Neuester Eintrag: ID=${newest?.id}, Datum=${newest?.datum} ('${newest?.datumanzeige}'), Zweck='${newest?.zweck}', Betrag='${newest?.betrag}'")

            assertEquals(638343936000000000L, oldest?.datum)
            assertEquals("Mittwoch, 1.11.2023", oldest?.datumanzeige)
            assertEquals(710266752000000000L, newest?.datum)
            assertEquals("Mittwoch, 1.10.2251", newest?.datumanzeige)
            assertTrue(oldest!!.datum!! < newest!!.datum!!)
        }
    }
}
