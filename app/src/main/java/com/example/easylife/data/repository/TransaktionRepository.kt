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
import com.example.easylife.data.entity.ReceiptItemRuleEntity
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.SeriesDirtyFieldUpdater
import com.example.easylife.data.util.SeriesEditDirtyFlags
import com.example.easylife.data.util.SplitReceiptGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TrashcanBundledItems(
    val singleItems: List<TransaktionWithZweck>,
    val seriesItems: List<TransaktionWithZweck>
)

data class OrderFiveTuple(
    val orderIdPrefix: String,
    val option: Int?,
    val countStr: String?,
    val intervalType: String?,
    val speziell: String?
)

class TransaktionRepository(private val database: EasyLifeDatabase) {

    private val transaktionDao = database.transaktionDao()
    private val auftragDao = database.auftragDao()
    private val zweckDao = database.zweckDao()
    private val helperBalanceDao = database.helperBalanceDao()
    private val suggestionDao = database.suggestionDao()

    val activeTransaktionenWithZweckPager: Flow<PagingData<TransaktionWithZweck>> = Pager(
        config = PagingConfig(
            pageSize = 50,
            enablePlaceholders = false,
            prefetchDistance = 15
        ),
        pagingSourceFactory = { transaktionDao.pagingSourceAllActiveWithZweck() }
    ).flow

    fun getFilteredTransaktionenPager(
        searchQuery: String?,
        accountFilter: Int,
        startTicks: Long? = null,
        endTicks: Long? = null,
        sortByZweck: Boolean = false,
        filterConfig: com.example.easylife.data.util.SearchFilterConfig = com.example.easylife.data.util.SearchFilterConfig()
    ): Flow<PagingData<TransaktionWithZweck>> {
        val hasQuery = !searchQuery.isNullOrBlank()
        // Quersuche: wenn aktiv und ein Suchbegriff eingegeben ist, über alle Zeiträume suchen!
        val effectiveStart = if (hasQuery && filterConfig.quersuche) null else startTicks
        val effectiveEnd = if (hasQuery && filterConfig.quersuche) null else endTicks

        return Pager(
            config = PagingConfig(
                pageSize = 50,
                enablePlaceholders = false,
                prefetchDistance = 15
            ),
            pagingSourceFactory = {
                transaktionDao.pagingSourceFiltered(
                    searchQuery = searchQuery,
                    accountFilter = accountFilter,
                    startTicks = effectiveStart,
                    endTicks = effectiveEnd,
                    sortByZweck = sortByZweck,
                    searchZweck = filterConfig.effectiveSearchZweck(),
                    searchNotiz = filterConfig.effectiveSearchNotiz(),
                    searchBetrag = filterConfig.effectiveSearchBetrag(),
                    searchDatum = filterConfig.effectiveSearchDatum(),
                    searchTxId = filterConfig.effectiveSearchTransaktionId(),
                    searchAuftragsId = filterConfig.effectiveSearchAuftragsId()
                )
            }
        ).flow
    }

    fun observeSuggestions(): Flow<List<com.example.easylife.data.entity.SuggestionEntity>> {
        return suggestionDao.observeAll()
    }

    suspend fun addSuggestion(raw: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return@withContext false
        val existing = suggestionDao.findByValueIgnoreCase(trimmed)
        if (existing != null) return@withContext false
        suggestionDao.insert(com.example.easylife.data.entity.SuggestionEntity(suggestionValue = trimmed)) > 0
    }

    suspend fun deleteSuggestion(id: Int) = withContext(Dispatchers.IO) {
        suggestionDao.deleteById(id)
    }

    suspend fun getTransactionDateRange(): Pair<Date?, Date?> = withContext(Dispatchers.IO) {
        val oldest = transaktionDao.getOldestTransaktion()?.datum
        val newest = transaktionDao.getNewestTransaktion()?.datum
        Pair(
            if (oldest != null && oldest > 0L) DateTimeUtils.ticksToDate(oldest) else null,
            if (newest != null && newest > 0L) DateTimeUtils.ticksToDate(newest) else null
        )
    }

    suspend fun getSaldoValues(cutoffTicks: Long): SaldoResult {
        return withContext(Dispatchers.IO) {
            transaktionDao.getSaldoValues(cutoffTicks)
        }
    }

    suspend fun getAllZwecke(): List<ZweckEntity> = withContext(Dispatchers.IO) {
        zweckDao.getActiveZwecke()
    }

    suspend fun getDeletedZwecke(): List<ZweckEntity> = withContext(Dispatchers.IO) {
        zweckDao.getDeletedZwecke()
    }

    suspend fun restoreZweck(zweckId: Int) = withContext(Dispatchers.IO) {
        zweckDao.restoreZweck(zweckId)
    }

    suspend fun getActiveTransaktionenForOrder(orderIdPrefix: String): List<TransaktionEntity> = withContext(Dispatchers.IO) {
        transaktionDao.getActiveTransaktionenForOrder(orderIdPrefix)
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

            // Auch in allen Bilanzprofilen aktualisieren
            if (oldFullString.isNotBlank() && oldFullString != newFullString) {
                for (bpEntity in helperBalanceDao.getAll()) {
                    val bp = com.example.easylife.data.util.BalanceprofileConverter.deserialize(bpEntity)
                    if (bp.bucketForReason(oldFullString) != null) {
                        val updatedBp = bp.replacingReason(oldFullString, newFullString)
                        helperBalanceDao.update(com.example.easylife.data.util.BalanceprofileConverter.serialize(updatedBp))
                    }
                }
            }

            transaktionDao.updateZweckAndDirectionOnTransactions(oldName, trimmed, isIncome)
        }
    }

    suspend fun softDeleteZweckCascading(zweckEntity: ZweckEntity): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val fullString = zweckEntity.benutzerdefinierterZweck ?: return@withTransaction 0
            val zweckName = fullString.substringBefore(':')

            zweckDao.softDeleteZweck(zweckEntity.id)

            // 1:1 Port aus Add_Item_PageModel.cs: entferne gelöschten Zweck aus allen Bilanzprofilen
            for (bpEntity in helperBalanceDao.getAll()) {
                val bp = com.example.easylife.data.util.BalanceprofileConverter.deserialize(bpEntity)
                if (bp.bucketForReason(fullString) != null) {
                    val cleanedBp = bp.withoutReason(fullString)
                    helperBalanceDao.update(com.example.easylife.data.util.BalanceprofileConverter.serialize(cleanedBp))
                }
            }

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
        endDate: Date? = null,
        customDates: List<Date>? = null,
        saldoVisibility: Boolean = true,
        balanceVisibility: Boolean = true
    ): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            val cleanZweck = zweck.substringBefore(':').trim()
            val zweckEntity = zweckDao.findZweckByName(cleanZweck)
            val isIncome = zweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

            val signedAmount = if (isIncome) Math.abs(amount) else -Math.abs(amount)
            val betragStr = String.format(Locale.GERMANY, "%.2f", signedAmount)

            // Generate recurring dates based on options
            val datesList = when {
                !customDates.isNullOrEmpty() -> customDates
                endDate != null -> DateTimeUtils.generateRecurringDatesUntilEndDate(startDate, endDate, intervalType, speziell)
                else -> DateTimeUtils.generateRecurringDates(startDate, intervalType, speziell, count)
            }

            val finalCount = datesList.size

            // 1. Insert Auftrag
            val auftrag = AuftragEntity(
                option = if (endDate != null) 3 else 2,
                anzahlAnWiederholungen = if (endDate != null) DateTimeUtils.formatDatumanzeige(endDate) else finalCount.toString(),
                artAnWiederholungen = intervalType,
                speziell = speziell
            )
            val orderId = auftragDao.insert(auftrag)

            // 2. Generate recurring transactions in bulk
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
                        auftragsOption = if (endDate != null) 3 else 2,
                        anzahlAnWiederholungen = if (endDate != null) DateTimeUtils.formatDatumanzeige(endDate) else finalCount.toString(),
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

    suspend fun editRecurringOrderEditId2(
        orderIdPrefix: String,
        newZweck: String,
        newAmount: Double,
        newStartDate: Date,
        newNotiz: String?,
        newIntervalType: String,
        newSpeziell: String?,
        targetCount: Int,
        isBriefumschlag: Boolean,
        zweckChanged: Boolean = true,
        amountChanged: Boolean = true,
        notizChanged: Boolean = true,
        briefumschlagChanged: Boolean = true,
        reviveSwitch: Boolean = false,
        dateChanged: Boolean = true,
        scheduleChanged: Boolean = true,
        balanceVisibility: Boolean = true,
        balanceVisibilityChanged: Boolean = false,
        endDate: Date? = null
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val cleanZweck = newZweck.substringBefore(':').trim()
            val zweckEntity = zweckDao.findZweckByName(cleanZweck)
            val isIncome = zweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

            // Revive_Switch (1:1 Edit_Version2.cs): gelöschte Termine der Serie wieder aktivieren
            if (reviveSwitch) {
                transaktionDao.reviveOrderSeries(orderIdPrefix)
            }

            val activeSeries = transaktionDao.getActiveTransaktionenForOrder(orderIdPrefix)
            if (activeSeries.isEmpty()) return@withTransaction

            val firstTx = activeSeries.first()
            val dirtyFlags = SeriesEditDirtyFlags(
                zweckChanged = zweckChanged,
                amountChanged = amountChanged,
                notizChanged = notizChanged,
                briefumschlagChanged = briefumschlagChanged,
                balanceVisibilityChanged = balanceVisibilityChanged,
                dateChanged = dateChanged,
                scheduleChanged = scheduleChanged
            )

            val effectiveOption = if (endDate != null) 3 else 2
            val optionChanged = scheduleChanged && ((firstTx.auftragsOption ?: 2) != effectiveOption)
            val endDateChanged = scheduleChanged && endDate != null &&
                (firstTx.anzahlAnWiederholungen != DateTimeUtils.formatDatumanzeige(endDate))

            val hasScheduleChanged = optionChanged || endDateChanged || SeriesDirtyFieldUpdater.hasScheduleChanged(
                firstTx = firstTx,
                currentSeriesSize = activeSeries.size,
                newStartDateTicks = DateTimeUtils.dateToTicks(newStartDate),
                newIntervalType = newIntervalType,
                newSpeziell = newSpeziell,
                targetCount = targetCount,
                reviveSwitch = reviveSwitch,
                dateChanged = dateChanged,
                scheduleChanged = scheduleChanged
            )

            val oldZweck = firstTx.zweck

            if (!hasScheduleChanged) {
                for (tx in activeSeries) {
                    val updated = SeriesDirtyFieldUpdater.applyToExistingTransaction(
                        tx = tx,
                        cleanZweck = cleanZweck,
                        isIncome = isIncome,
                        newAmount = newAmount,
                        newNotiz = newNotiz,
                        isBriefumschlag = isBriefumschlag,
                        balanceVisibility = balanceVisibility,
                        dirtyFlags = dirtyFlags
                    )
                    transaktionDao.update(updated)
                }

                if (zweckChanged && oldZweck != null && oldZweck != cleanZweck) {
                    zweckDao.decrementPrevalence(oldZweck)
                    zweckDao.incrementPrevalence(cleanZweck)
                }
            } else {
                val signedAmount = if (isIncome) Math.abs(newAmount) else -Math.abs(newAmount)
                val betragStr = SeriesDirtyFieldUpdater.formatGermanAmount(signedAmount)
                val effectiveStartDate = if (dateChanged) newStartDate else DateTimeUtils.ticksToDate(firstTx.datum ?: 0L)
                val datesList = if (endDate != null) {
                    DateTimeUtils.generateRecurringDatesUntilEndDate(effectiveStartDate, endDate, newIntervalType, newSpeziell)
                } else {
                    DateTimeUtils.generateRecurringDates(effectiveStartDate, newIntervalType, newSpeziell, targetCount)
                }
                val finalAnzahlStr = if (endDate != null) {
                    DateTimeUtils.formatDatumanzeige(endDate)
                } else {
                    datesList.size.toString()
                }

                val orderIdInt = orderIdPrefix.toIntOrNull()
                if (orderIdInt != null) {
                    val existingAuftrag = auftragDao.getById(orderIdInt)
                    if (existingAuftrag != null) {
                        auftragDao.update(
                            existingAuftrag.copy(
                                option = effectiveOption,
                                anzahlAnWiederholungen = finalAnzahlStr,
                                artAnWiederholungen = newIntervalType,
                                speziell = newSpeziell
                            )
                        )
                    }
                }

                val minCount = Math.min(activeSeries.size, datesList.size)
                for (i in 0 until minCount) {
                    val item = activeSeries[i]
                    val date = datesList[i]
                    val dirtyUpdated = SeriesDirtyFieldUpdater.applyToExistingTransaction(
                        tx = item,
                        cleanZweck = cleanZweck,
                        isIncome = isIncome,
                        newAmount = newAmount,
                        newNotiz = newNotiz,
                        isBriefumschlag = isBriefumschlag,
                        balanceVisibility = balanceVisibility,
                        dirtyFlags = dirtyFlags
                    )
                    val updated = dirtyUpdated.copy(
                        datum = DateTimeUtils.dateToTicks(date),
                        datumanzeige = DateTimeUtils.formatDatumanzeige(date),
                        auftragsOption = effectiveOption,
                        artAnWiederholungen = newIntervalType,
                        speziell = newSpeziell,
                        anzahlAnWiederholungen = finalAnzahlStr
                    )
                    transaktionDao.update(updated)
                }

                if (datesList.size > activeSeries.size) {
                    val newTxList = mutableListOf<TransaktionEntity>()
                    for (i in activeSeries.size until datesList.size) {
                        val date = datesList[i]
                        newTxList.add(
                            TransaktionEntity(
                                id = 0,
                                zweck = cleanZweck,
                                betrag = betragStr,
                                datum = DateTimeUtils.dateToTicks(date),
                                datumanzeige = DateTimeUtils.formatDatumanzeige(date),
                                notiz = newNotiz,
                                auftragsId = "$orderIdPrefix.${i + 1}",
                                auftragsOption = effectiveOption,
                                anzahlAnWiederholungen = finalAnzahlStr,
                                artAnWiederholungen = newIntervalType,
                                speziell = newSpeziell,
                                orderVisibility = true,
                                contentVisibility = true,
                                saldoVisibility = !isBriefumschlag,
                                saldoVisibilityString = if (!isBriefumschlag) "Ja" else "Nein",
                                balanceVisibility = balanceVisibility,
                                balanceVisibilityString = if (balanceVisibility) "Ja" else "Nein",
                                pseudotext = null
                            )
                        )
                    }
                    transaktionDao.insertAll(newTxList)
                }

                if (activeSeries.size > datesList.size) {
                    for (i in datesList.size until activeSeries.size) {
                        transaktionDao.softDeleteById(activeSeries[i].id)
                    }
                }

                if (zweckChanged && oldZweck != null && oldZweck != cleanZweck) {
                    zweckDao.decrementPrevalence(oldZweck)
                    zweckDao.incrementPrevalence(cleanZweck)
                } else {
                    zweckDao.incrementPrevalence(cleanZweck)
                }
            }
        }
    }

    suspend fun editRecurringOrderEditId3(
        orderIdPrefix: String,
        fromTxId: Int,
        newZweck: String,
        newAmount: Double,
        newStartDate: Date,
        newNotiz: String?,
        newIntervalType: String,
        newSpeziell: String?,
        targetCount: Int,
        isBriefumschlag: Boolean,
        zweckChanged: Boolean = true,
        amountChanged: Boolean = true,
        notizChanged: Boolean = true,
        briefumschlagChanged: Boolean = true,
        dateChanged: Boolean = true,
        scheduleChanged: Boolean = true,
        balanceVisibility: Boolean = true,
        balanceVisibilityChanged: Boolean = false,
        endDate: Date? = null
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val fromTx = transaktionDao.getById(fromTxId) ?: return@withTransaction
            val fromTicks = fromTx.datum ?: return@withTransaction

            val cleanZweck = newZweck.substringBefore(':').trim()
            val zweckEntity = zweckDao.findZweckByName(cleanZweck)
            val isIncome = zweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

            val allSeries = transaktionDao.getActiveTransaktionenForOrder(orderIdPrefix)
            val seriesFromHere = allSeries.filter { (it.datum ?: 0) >= fromTicks }
            if (seriesFromHere.isEmpty()) return@withTransaction

            val firstTx = seriesFromHere.first()
            val dirtyFlags = SeriesEditDirtyFlags(
                zweckChanged = zweckChanged,
                amountChanged = amountChanged,
                notizChanged = notizChanged,
                briefumschlagChanged = briefumschlagChanged,
                balanceVisibilityChanged = balanceVisibilityChanged,
                dateChanged = dateChanged,
                scheduleChanged = scheduleChanged
            )

            val effectiveOption = if (endDate != null) 3 else 2
            val optionChanged = scheduleChanged && ((firstTx.auftragsOption ?: 2) != effectiveOption)
            val endDateChanged = scheduleChanged && endDate != null &&
                (firstTx.anzahlAnWiederholungen != DateTimeUtils.formatDatumanzeige(endDate))

            val hasScheduleChanged = optionChanged || endDateChanged || SeriesDirtyFieldUpdater.hasScheduleChanged(
                firstTx = firstTx,
                currentSeriesSize = seriesFromHere.size,
                newStartDateTicks = DateTimeUtils.dateToTicks(newStartDate),
                newIntervalType = newIntervalType,
                newSpeziell = newSpeziell,
                targetCount = targetCount,
                reviveSwitch = false,
                dateChanged = dateChanged,
                scheduleChanged = scheduleChanged
            )

            val oldZweck = firstTx.zweck

            if (!hasScheduleChanged) {
                for (tx in seriesFromHere) {
                    val updated = SeriesDirtyFieldUpdater.applyToExistingTransaction(
                        tx = tx,
                        cleanZweck = cleanZweck,
                        isIncome = isIncome,
                        newAmount = newAmount,
                        newNotiz = newNotiz,
                        isBriefumschlag = isBriefumschlag,
                        balanceVisibility = balanceVisibility,
                        dirtyFlags = dirtyFlags
                    )
                    transaktionDao.update(updated)
                }

                if (zweckChanged && oldZweck != null && oldZweck != cleanZweck) {
                    zweckDao.decrementPrevalence(oldZweck)
                    zweckDao.incrementPrevalence(cleanZweck)
                }
            } else {
                val signedAmount = if (isIncome) Math.abs(newAmount) else -Math.abs(newAmount)
                val betragStr = SeriesDirtyFieldUpdater.formatGermanAmount(signedAmount)
                val effectiveStartDate = if (dateChanged) newStartDate else DateTimeUtils.ticksToDate(firstTx.datum ?: 0L)
                val datesList = if (endDate != null) {
                    DateTimeUtils.generateRecurringDatesUntilEndDate(effectiveStartDate, endDate, newIntervalType, newSpeziell)
                } else {
                    DateTimeUtils.generateRecurringDates(effectiveStartDate, newIntervalType, newSpeziell, targetCount)
                }
                val finalAnzahlStr = if (endDate != null) {
                    DateTimeUtils.formatDatumanzeige(endDate)
                } else {
                    datesList.size.toString()
                }

                val minCount = Math.min(seriesFromHere.size, datesList.size)
                for (i in 0 until minCount) {
                    val item = seriesFromHere[i]
                    val date = datesList[i]
                    val dirtyUpdated = SeriesDirtyFieldUpdater.applyToExistingTransaction(
                        tx = item,
                        cleanZweck = cleanZweck,
                        isIncome = isIncome,
                        newAmount = newAmount,
                        newNotiz = newNotiz,
                        isBriefumschlag = isBriefumschlag,
                        balanceVisibility = balanceVisibility,
                        dirtyFlags = dirtyFlags
                    )
                    val updated = dirtyUpdated.copy(
                        datum = DateTimeUtils.dateToTicks(date),
                        datumanzeige = DateTimeUtils.formatDatumanzeige(date),
                        auftragsOption = effectiveOption,
                        artAnWiederholungen = newIntervalType,
                        speziell = newSpeziell,
                        anzahlAnWiederholungen = finalAnzahlStr
                    )
                    transaktionDao.update(updated)
                }

                if (datesList.size > seriesFromHere.size) {
                    val startIndex = allSeries.size
                    val newTxList = mutableListOf<TransaktionEntity>()
                    for (i in seriesFromHere.size until datesList.size) {
                        val date = datesList[i]
                        newTxList.add(
                            TransaktionEntity(
                                id = 0,
                                zweck = cleanZweck,
                                betrag = betragStr,
                                datum = DateTimeUtils.dateToTicks(date),
                                datumanzeige = DateTimeUtils.formatDatumanzeige(date),
                                notiz = newNotiz,
                                auftragsId = "$orderIdPrefix.${startIndex + (i - seriesFromHere.size) + 1}",
                                auftragsOption = effectiveOption,
                                anzahlAnWiederholungen = finalAnzahlStr,
                                artAnWiederholungen = newIntervalType,
                                speziell = newSpeziell,
                                orderVisibility = true,
                                contentVisibility = true,
                                saldoVisibility = !isBriefumschlag,
                                saldoVisibilityString = if (!isBriefumschlag) "Ja" else "Nein",
                                balanceVisibility = balanceVisibility,
                                balanceVisibilityString = if (balanceVisibility) "Ja" else "Nein",
                                pseudotext = null
                            )
                        )
                    }
                    transaktionDao.insertAll(newTxList)
                }

                if (seriesFromHere.size > datesList.size) {
                    for (i in datesList.size until seriesFromHere.size) {
                        transaktionDao.softDeleteById(seriesFromHere[i].id)
                    }
                }

                if (zweckChanged && oldZweck != null && oldZweck != cleanZweck) {
                    zweckDao.decrementPrevalence(oldZweck)
                    zweckDao.incrementPrevalence(cleanZweck)
                } else {
                    zweckDao.incrementPrevalence(cleanZweck)
                }
            }
        }
    }

    suspend fun shiftOrderSeriesByDays(orderIdPrefix: String, timespanDays: Int) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val seriesList = transaktionDao.getActiveTransaktionenForOrder(orderIdPrefix)
            val msShift = timespanDays * 86_400_000L

            for (item in seriesList) {
                val currentEpochMs = DateTimeUtils.ticksToEpochMs(item.datum ?: 0)
                val newEpochMs = currentEpochMs + msShift
                val newTicks = DateTimeUtils.epochMsToTicks(newEpochMs)
                val newDate = Date(newEpochMs)
                val newDatumanzeige = DateTimeUtils.formatDatumanzeige(newDate)

                var newAnzahl = item.anzahlAnWiederholungen
                if (item.auftragsOption == 3 && !item.anzahlAnWiederholungen.isNullOrBlank()) {
                    try {
                        val parsedEnd = SimpleDateFormat("EEEE, d.M.yyyy", Locale.GERMAN).parse(item.anzahlAnWiederholungen)
                        if (parsedEnd != null) {
                            val newEndMs = parsedEnd.time + msShift
                            newAnzahl = DateTimeUtils.formatDatumanzeige(Date(newEndMs))
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val updated = item.copy(
                    datum = newTicks,
                    datumanzeige = newDatumanzeige,
                    anzahlAnWiederholungen = newAnzahl
                )
                transaktionDao.update(updated)
            }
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

    suspend fun cleanCollisionTrashcanItems() = withContext(Dispatchers.IO) {
        database.withTransaction {
            val activeList = transaktionDao.getAllTransaktionen().filter { it.contentVisibility == true }
            val activeAuftragsIds = activeList.mapNotNull { it.auftragsId }.toSet()

            val disabledList = transaktionDao.getDisabledTransaktionenWithZweck()
            for (item in disabledList) {
                val orderId = item.transaktion.auftragsId
                if (!orderId.isNullOrEmpty() && activeAuftragsIds.contains(orderId)) {
                    transaktionDao.permanentDeleteById(item.transaktion.id)
                }
            }
        }
    }

    suspend fun getTrashcanBundledItems(): TrashcanBundledItems = withContext(Dispatchers.IO) {
        cleanCollisionTrashcanItems()

        val disabledList = transaktionDao.getDisabledTransaktionenWithZweck()

        val singleItems = mutableListOf<TransaktionWithZweck>()
        val seriesItemsMap = mutableMapOf<OrderFiveTuple, TransaktionWithZweck>()

        for (item in disabledList) {
            val tx = item.transaktion
            val orderId = tx.auftragsId
            if (orderId.isNullOrBlank()) {
                singleItems.add(item)
            } else {
                val prefix = orderId.substringBefore('.')
                val tuple = OrderFiveTuple(
                    orderIdPrefix = prefix,
                    option = tx.auftragsOption,
                    countStr = tx.anzahlAnWiederholungen,
                    intervalType = tx.artAnWiederholungen,
                    speziell = tx.speziell
                )
                if (!seriesItemsMap.containsKey(tuple)) {
                    seriesItemsMap[tuple] = item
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
                prefix.toIntOrNull()?.let { database.notificationDao().deleteByAuftragsId(it) }
            } else {
                transaktionDao.permanentDeleteById(id)
            }
            auftragDao.cleanOrphanAuftraege()
        }
    }

    suspend fun emptyTrashcan() = withContext(Dispatchers.IO) {
        database.withTransaction {
            transaktionDao.emptyTrashcan()
            auftragDao.cleanOrphanAuftraege()
        }
    }

    suspend fun exportDatabaseBackup(context: Context, uri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            EasyLifeDatabase.exportDatabaseToUri(context, uri)
        }
    }

    suspend fun importExternalDatabase(context: Context, uri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            EasyLifeDatabase.importDatabaseFromUri(context, uri)
        }
    }

    /**
     * Speichert einen aufgeteilten Kassenzettel (Split-Bon) atomar in einer Room-@Transaction:
     * 1. Persistiert alle aktivierten Artikel-Zweck-Lernregeln in `receipt_item_rules`.
     * 2. Legt pro Zweck-Gruppe eine eigene Transaktion mit passendem Vorzeichen, Datum und Notiz an.
     */
    suspend fun saveSplitReceipt(
        groups: List<SplitReceiptGroup>,
        rulesToSave: List<ReceiptItemRuleEntity>,
        date: Date,
        saldoVisibility: Boolean = true,
        balanceVisibility: Boolean = true
    ): Int = withContext(Dispatchers.IO) {
        if (groups.isEmpty()) return@withContext 0

        val ticks = DateTimeUtils.dateToTicks(date)
        val datumanzeige = DateTimeUtils.formatDatumanzeige(date)
        val entities = mutableListOf<TransaktionEntity>()

        for (group in groups) {
            val cleanZweck = group.zweckName.substringBefore(':').trim()
            if (cleanZweck.isBlank()) continue

            val zweckEntity = zweckDao.findZweckByName(cleanZweck)
            val isIncome = zweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true)
                ?: group.zweckName.endsWith(":Einnahmen", ignoreCase = true)

            val signedAmount = if (isIncome) kotlin.math.abs(group.totalAmount) else -kotlin.math.abs(group.totalAmount)
            val betragStr = String.format(Locale.GERMANY, "%.2f", signedAmount)

            entities.add(
                TransaktionEntity(
                    id = 0,
                    zweck = cleanZweck,
                    betrag = betragStr,
                    datum = ticks,
                    datumanzeige = datumanzeige,
                    notiz = group.generatedNote,
                    auftragsId = null,
                    auftragsOption = 1,
                    anzahlAnWiederholungen = null,
                    artAnWiederholungen = null,
                    speziell = null,
                    orderVisibility = false,
                    contentVisibility = true,
                    saldoVisibility = saldoVisibility,
                    balanceVisibility = balanceVisibility,
                    pseudotext = null
                )
            )
        }

        if (entities.isEmpty()) return@withContext 0
        database.receiptItemRuleDao().saveSplitReceiptAtomically(rulesToSave, entities).size
    }
}
