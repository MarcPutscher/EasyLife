package com.example.easylife.data.util

import android.util.Log
import com.example.easylife.data.dao.EasyLifeDatabase
import java.math.BigDecimal

object DatabaseDataChecker {

    private const val TAG = "DATA-CHECK"

    suspend fun runCheck(database: EasyLifeDatabase) {
        try {
            Log.i(TAG, "========== START DATABASE INTEGRITY CHECK ==========")

            // 1. Counts
            val totalTrans = database.transaktionDao().getTotalCount()
            val activeTrans = database.transaktionDao().getActiveCount()
            val zweckCount = database.zweckDao().getCount()
            val categoryCount = database.categoryDao().getCount()
            val helperBalanceCount = database.helperBalanceDao().getCount()

            Log.i(TAG, "1. COUNTS:")
            Log.i(TAG, "   • Transaktionen Gesamt: $totalTrans (davon aktiv: $activeTrans)")
            Log.i(TAG, "   • Kategorien (Zweck): $zweckCount, Category-Tabelle: $categoryCount")
            Log.i(TAG, "   • Konten (HelperBalanceprofile): $helperBalanceCount")

            // 2. Financial Totals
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
                    Log.e(TAG, "   [!] Fehler beim Parsen von Betrag: $betragStr", e)
                }
            }

            Log.i(TAG, "2. FINANZEN (mit BigDecimal zur Vermeidung von Precision-Loss):")
            Log.i(TAG, "   • Gesamtsumme Einnahmen: $totalEinnahmen €")
            Log.i(TAG, "   • Gesamtsumme Ausgaben: $totalAusgaben €")
            Log.i(TAG, "   • Gesamtsumme Netto: $totalNetto €")

            // 3. Linked Transactions & Relation Check
            val linkedTrans = database.transaktionDao().getTransaktionenWithAuftrag()
            val resolvedCount = linkedTrans.count { it.auftragEntity != null }

            Log.i(TAG, "3. VERKNÜPFUNGEN:")
            Log.i(TAG, "   • Transaktionen mit Auftrags_id: ${linkedTrans.size}")
            Log.i(TAG, "   • Über Room @Relation aufgelöst: $resolvedCount / ${linkedTrans.size} (${if (linkedTrans.isNotEmpty()) resolvedCount * 100 / linkedTrans.size else 0}%)")

            // 4. Date Range
            val oldest = database.transaktionDao().getOldestTransaktion()
            val newest = database.transaktionDao().getNewestTransaktion()

            Log.i(TAG, "4. DATUMS-STICHPROBE (C#-DateTime-Ticks & Datumanzeige):")
            Log.i(TAG, "   • Ältester Eintrag: ID=${oldest?.id}, Ticks=${oldest?.datum}, Text='${oldest?.datumanzeige}', Zweck='${oldest?.zweck}', Betrag='${oldest?.betrag}' €")
            Log.i(TAG, "   • Neuester Eintrag: ID=${newest?.id}, Ticks=${newest?.datum}, Text='${newest?.datumanzeige}', Zweck='${newest?.zweck}', Betrag='${newest?.betrag}' €")

            Log.i(TAG, "========== DATABASE INTEGRITY CHECK ERFOLGREICH ==========")
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei der Datenbank-Prüfung", e)
        }
    }
}
