package com.example.easylife.data.repository

import android.content.Context
import android.net.Uri
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.room.withTransaction
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.dao.SaldoResult
import com.example.easylife.data.entity.AuftragEntity
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale

data class TrashcanBundledItems(
    val singleItems: List<TransaktionWithZweck>,
    val seriesItems: List<TransaktionWithZweck>
)

class TransaktionRepository(private val database: EasyLifeDatabase) {

    private val transaktionDao = database.transaktionDao()
    private val auftragDao = database.auftragDao()
    private val zweckDao = database.zweckDao()

    val activeTransaktionenWithZweckPager: Flow<PagingData<TransaktionWithZweck>> = Pager(
        config = PagingConfig(
            pageSize = 50,
            enablePlaceholders = false,
            prefetchDistance = 15
        ),
        pagingSourceFactory = { transaktionDao.pagingSourceAllActiveWithZweck() }
    ).flow

    fun getFilteredTransaktionenPager(searchQuery: String?, accountFilter: Int): Flow<PagingData<TransaktionWithZweck>> {
        return Pager(
            config = PagingConfig(
                pageSize = 50,
                enablePlaceholders = false,
                prefetchDistance = 15
            ),
            pagingSourceFactory = { transaktionDao.pagingSourceFiltered(searchQuery, accountFilter) }
        ).flow
    }

    suspend fun getSaldoValues(cutoffTicks: Long): SaldoResult {
        return withContext(Dispatchers.IO) {
            transaktionDao.getSaldoValues(cutoffTicks)
        }
    }

    suspend fun getAllZwecke(): List<ZweckEntity> = withContext(Dispatchers.IO) {
        zweckDao.getActiveZwecke()
    }

    suspend fun addZweck(name: String, isIncome: Boolean): Boolean = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || trimmed.contains(":")) return@withContext false

        val direction = if (isIncome) "Einnahmen" else "Ausgaben"
        val fullZweckString = "$trimmed:$direction"

        val existing = zweckDao.findZweckByName(trimmed)
        if (existing != null) {
            val existingName = existing.benutzerdefinierterZweck?.substringBefore(':') ?: ""
            if (existingName.equals(trimmed, ignoreCase = false)) {
                return@withContext false // Duplicate name
            }
        }

        val newEntity = ZweckEntity(
            benutzerdefinierterZweck = fullZweckString,
            reasonVisibility = true,
            benutzerdefinierterPrevalence = 0
        )
        zweckDao.insert(newEntity) > 0
    }

    suspend fun updateZweckCascading(
        zweckEntity: ZweckEntity,
        newName: String,
        isIncome: Boolean
    ): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val trimmed = newName.trim()
            require(trimmed.isNotBlank() && !trimmed.contains(":")) { "Zweck Name ungültig." }

            val oldFullString = zweckEntity.benutzerdefinierterZweck ?: ""
            val oldName = oldFullString.substringBefore(':')

            val direction = if (isIncome) "Einnahmen" else "Ausgaben"
            val newFullString = "$trimmed:$direction"

            val updatedEntity = zweckEntity.copy(benutzerdefinierterZweck = newFullString)
            zweckDao.update(updatedEntity)

            transaktionDao.updateZweckAndDirectionOnTransactions(oldName, trimmed, isIncome)
        }
    }

    suspend fun softDeleteZweckCascading(zweckEntity: ZweckEntity): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val fullString = zweckEntity.benutzerdefinierterZweck ?: return@withTransaction 0
            val zweckName = fullString.substringBefore(':')

            zweckDao.softDeleteZweck(zweckEntity.id)
            transaktionDao.softDeleteTransaktionenByZweck(zweckName)
        }
    }

    suspend fun getZweckUsageCount(zweckName: String): Int = withContext(Dispatchers.IO) {
        transaktionDao.countUsageOfZweck(zweckName.substringBefore(':'))
    }

    suspend fun findComplementaryTransaction(txId: Int): TransaktionWithZweck? = withContext(Dispatchers.IO) {
        val tx = transaktionDao.getById(txId) ?: return@withContext null
        val datum = tx.datum ?: return@withContext null
        val amountVal = tx.betrag?.replace(".", "")?.replace(',', '.')?.toDoubleOrNull() ?: return@withContext null
        val absAmount = Math.abs(amountVal)

        transaktionDao.findComplementaryTransaction(txId, datum, absAmount)
    }

    suspend fun saveSingleTransaction(
        id: Int = 0,
        oldZweck: String? = null,
        zweck: String,
        amount: Double,
        date: Date,
        notiz: String?,
        saldoVisibility: Boolean = true,
        balanceVisibility: Boolean = true,
        secondZweck: String? = null
    ): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            val cleanZweck = zweck.substringBefore(':').trim()
            require(cleanZweck.isNotBlank()) { "Es wurde kein Zweck ausgewählt." }
            require(amount > 0) { "Der Betrag muss größer als 0,00 € sein." }
            require(amount <= 9999999) { "Der maximale Betrag beträgt 9.999.999,00 €." }

            // Direction is derived 100% from Zweck definition
            val zweckEntity = zweckDao.findZweckByName(cleanZweck)
            val isIncome = zweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

            val signedAmount = if (isIncome) Math.abs(amount) else -Math.abs(amount)
            val betragStr = String.format(Locale.GERMANY, "%.2f", signedAmount)
            val ticks = DateTimeUtils.dateToTicks(date)
            val datumanzeige = DateTimeUtils.formatDatumanzeige(date)

            val existingTx = if (id > 0) transaktionDao.getById(id) else null

            val entity = TransaktionEntity(
                id = id,
                zweck = cleanZweck,
                betrag = betragStr,
                datum = ticks,
                datumanzeige = datumanzeige,
                notiz = notiz,
                auftragsId = existingTx?.auftragsId,
                auftragsOption = existingTx?.auftragsOption ?: 1,
                anzahlAnWiederholungen = existingTx?.anzahlAnWiederholungen,
                artAnWiederholungen = existingTx?.artAnWiederholungen,
                speziell = existingTx?.speziell,
                orderVisibility = existingTx?.orderVisibility ?: false,
                contentVisibility = true,
                saldoVisibility = saldoVisibility,
                balanceVisibility = balanceVisibility,
                pseudotext = null
            )

            val resultId = if (id > 0) {
                transaktionDao.update(entity)
                if (oldZweck != null && oldZweck != cleanZweck) {
                    zweckDao.decrementPrevalence(oldZweck)
                    zweckDao.incrementPrevalence(cleanZweck)
                }
                id.toLong()
            } else {
                val newId = transaktionDao.insert(entity)
                zweckDao.incrementPrevalence(cleanZweck)
                newId
            }

            // Komplementärbuchung ("Zweiter Zweck")
            if (!secondZweck.isNullOrBlank()) {
                val cleanSecondZweck = secondZweck.substringBefore(':').trim()
                val secondZweckEntity = zweckDao.findZweckByName(cleanSecondZweck)
                val secondIsIncome = secondZweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true)
                    ?: secondZweck.endsWith(":Einnahmen", ignoreCase = true)

                val secondSignedAmount = if (secondIsIncome) Math.abs(amount) else -Math.abs(amount)
                val secondBetragStr = String.format(Locale.GERMANY, "%.2f", secondSignedAmount)

                val secondEntity = TransaktionEntity(
                    id = 0,
                    zweck = cleanSecondZweck,
                    betrag = secondBetragStr,
                    datum = ticks,
                    datumanzeige = datumanzeige,
                    notiz = notiz,
                    contentVisibility = true,
                    saldoVisibility = saldoVisibility,
                    balanceVisibility = balanceVisibility,
                    orderVisibility = false,
                    auftragsOption = 1,
                    pseudotext = null
                )
                transaktionDao.insert(secondEntity)
                zweckDao.incrementPrevalence(cleanSecondZweck)
            }

            resultId
        }
    }

    suspend fun saveBothTransactions(
        primaryId: Int,
        oldZweck: String?,
        primaryZweck: String,
        amount: Double,
        date: Date,
        notiz: String?,
        saldoVisibility: Boolean,
        complementaryTxId: Int
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            saveSingleTransaction(
                id = primaryId,
                oldZweck = oldZweck,
                zweck = primaryZweck,
                amount = amount,
                date = date,
                notiz = notiz,
                saldoVisibility = saldoVisibility
            )

            val compTx = transaktionDao.getById(complementaryTxId)
            if (compTx != null) {
                saveSingleTransaction(
                    id = complementaryTxId,
                    oldZweck = compTx.zweck,
                    zweck = compTx.zweck ?: "Sonstiges",
                    amount = amount,
                    date = date,
                    notiz = notiz,
                    saldoVisibility = saldoVisibility
                )
            }
        }
    }

    suspend fun softDeleteBothTransactions(primaryId: Int, complementaryTxId: Int) = withContext(Dispatchers.IO) {
        database.withTransaction {
            transaktionDao.softDeleteById(primaryId)
            transaktionDao.softDeleteById(complementaryTxId)
        }
    }

    suspend fun createRecurringOrder(
        zweck: String,
        amount: Double,
        startDate: Date,
        notiz: String?,
        intervalType: String,
        speziell: String? = null,
        count: Int = 12,
        saldoVisibility: Boolean = true,
        balanceVisibility: Boolean = true
    ): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            val cleanZweck = zweck.substringBefore(':').trim()
            val zweckEntity = zweckDao.findZweckByName(cleanZweck)
            val isIncome = zweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

            val signedAmount = if (isIncome) Math.abs(amount) else -Math.abs(amount)
            val betragStr = String.format(Locale.GERMANY, "%.2f", signedAmount)

            // 1. Insert Auftrag
            val auftrag = AuftragEntity(
                option = 2,
                anzahlAnWiederholungen = count.toString(),
                artAnWiederholungen = intervalType,
                speziell = speziell
            )
            val orderId = auftragDao.insert(auftrag)

            // 2. Generate recurring dates
            val datesList = DateTimeUtils.generateRecurringDates(startDate, intervalType, speziell, count)

            // 3. Generate recurring transactions in bulk
            val transaktionenList = mutableListOf<TransaktionEntity>()
            for ((index, itemDate) in datesList.withIndex()) {
                val ticks = DateTimeUtils.dateToTicks(itemDate)
                val datumanzeige = DateTimeUtils.formatDatumanzeige(itemDate)

                transaktionenList.add(
                    TransaktionEntity(
                        id = 0,
                        zweck = cleanZweck,
                        betrag = betragStr,
                        datum = ticks,
                        datumanzeige = datumanzeige,
                        notiz = notiz,
                        auftragsId = "$orderId.${index + 1}",
                        auftragsOption = 2,
                        anzahlAnWiederholungen = count.toString(),
                        artAnWiederholungen = intervalType,
                        speziell = speziell,
                        orderVisibility = true,
                        contentVisibility = true,
                        saldoVisibility = saldoVisibility,
                        balanceVisibility = balanceVisibility,
                        pseudotext = null
                    )
                )
            }

            transaktionDao.insertAll(transaktionenList)
            zweckDao.incrementPrevalence(cleanZweck)
            orderId
        }
    }

    suspend fun softDeleteTransaction(id: Int) = withContext(Dispatchers.IO) {
        transaktionDao.softDeleteById(id)
    }

    suspend fun softDeleteOrderSeries(orderIdPrefix: String, fromTicks: Long? = null) = withContext(Dispatchers.IO) {
        if (fromTicks != null) {
            transaktionDao.softDeleteOrderSeriesFromDate(orderIdPrefix, fromTicks)
        } else {
            transaktionDao.softDeleteOrderSeries(orderIdPrefix)
        }
    }

    suspend fun getTrashcanBundledItems(): TrashcanBundledItems = withContext(Dispatchers.IO) {
        val disabledList = transaktionDao.getDisabledTransaktionenWithZweck()

        val singleItems = mutableListOf<TransaktionWithZweck>()
        val seriesItemsMap = mutableMapOf<String, TransaktionWithZweck>()

        for (item in disabledList) {
            val orderId = item.transaktion.auftragsId
            if (orderId.isNullOrBlank()) {
                singleItems.add(item)
            } else {
                val prefix = orderId.substringBefore('.')
                if (!seriesItemsMap.containsKey(prefix)) {
                    seriesItemsMap[prefix] = item
                }
            }
        }

        TrashcanBundledItems(
            singleItems = singleItems,
            seriesItems = seriesItemsMap.values.toList()
        )
    }

    suspend fun reviveTransaction(id: Int, orderId: String?) = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (!orderId.isNullOrBlank()) {
                val prefix = orderId.substringBefore('.')
                transaktionDao.reviveOrderSeries(prefix)
            } else {
                transaktionDao.reviveById(id)
            }
        }
    }

    suspend fun permanentDeleteTransaction(id: Int, orderId: String?) = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (!orderId.isNullOrBlank()) {
                val prefix = orderId.substringBefore('.')
                transaktionDao.permanentDeleteOrderSeries(prefix)
                auftragDao.cleanOrphanAuftraege()
            } else {
                transaktionDao.permanentDeleteById(id)
            }
        }
    }

    suspend fun emptyTrashcan() = withContext(Dispatchers.IO) {
        database.withTransaction {
            transaktionDao.emptyTrashcan()
            auftragDao.cleanOrphanAuftraege()
        }
    }

    suspend fun importExternalDatabase(context: Context, uri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            EasyLifeDatabase.importDatabaseFromUri(context, uri)
        }
    }
}
