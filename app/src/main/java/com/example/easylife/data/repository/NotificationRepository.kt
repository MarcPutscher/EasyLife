package com.example.easylife.data.repository

import android.content.Context
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.NotificationEntity
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

data class PendingOrderNotification(
    val entityId: Int,
    val notificationId: Int,
    val auftragsId: Int,
    val zweck: String,
    val lastDateText: String,
    val lastDateTicks: Long,
    val description: String
)

class NotificationRepository(
    private val context: Context,
    private val database: EasyLifeDatabase
) {
    private val notificationDao = database.notificationDao()
    private val transaktionDao = database.transaktionDao()

    suspend fun getAllPendingNotifications(): List<PendingOrderNotification> = withContext(Dispatchers.IO) {
        val entries = notificationDao.getAll()
        val result = mutableListOf<PendingOrderNotification>()
        for (entry in entries) {
            val orderId = entry.auftragsId ?: 0
            val notifId = entry.notificationId ?: entry.id
            val series = if (orderId > 0) {
                transaktionDao.getActiveTransaktionenForOrder(orderId.toString())
            } else {
                emptyList()
            }
            val lastTx = series.lastOrNull()
            val zweck = lastTx?.zweck ?: "Auftrag #$orderId"
            val lastDateTicks = lastTx?.datum ?: 0L
            val lastDateText = lastTx?.datumanzeige
                ?: if (lastDateTicks > 0L) DateTimeUtils.formatDatumanzeige(DateTimeUtils.ticksToDate(lastDateTicks)) else "Kein Termin"
            val desc = if (lastTx != null) {
                "Letzter Termin für '$zweck' (${lastTx.betrag ?: "0,00"} €) am $lastDateText"
            } else {
                "Benachrichtigung #$notifId für Auftrag #$orderId"
            }

            result.add(
                PendingOrderNotification(
                    entityId = entry.id,
                    notificationId = notifId,
                    auftragsId = orderId,
                    zweck = zweck,
                    lastDateText = lastDateText,
                    lastDateTicks = lastDateTicks,
                    description = desc
                )
            )
        }
        result.sortedBy { if (it.lastDateTicks > 0L) it.lastDateTicks else Long.MAX_VALUE }
    }

    suspend fun registerAndScheduleForOrder(
        orderId: Int,
        zweck: String,
        lastOccurrenceDate: Date,
        amountStr: String
    ): Long = withContext(Dispatchers.IO) {
        val existing = notificationDao.findByAuftragsId(orderId)
        val notificationId = existing?.notificationId ?: (10000 + orderId)

        val savedId = if (existing != null) {
            notificationDao.update(existing.copy(notificationId = notificationId))
            existing.id.toLong()
        } else {
            notificationDao.insert(
                NotificationEntity(
                    id = 0,
                    auftragsId = orderId,
                    notificationId = notificationId
                )
            )
        }

        val formattedDate = DateTimeUtils.formatDatumanzeige(lastOccurrenceDate)
        NotificationScheduler.scheduleOrderReminder(
            context = context,
            notificationId = notificationId,
            triggerAtMillis = lastOccurrenceDate.time,
            title = "Dauerauftrag endet: $zweck",
            message = "Letzte Buchung ($amountStr €) am $formattedDate."
        )
        savedId
    }

    suspend fun removeNotification(entityId: Int, notificationId: Int) = withContext(Dispatchers.IO) {
        NotificationScheduler.cancelOrderReminder(context, notificationId)
        notificationDao.deleteById(entityId)
    }

    suspend fun removeNotificationForOrder(orderId: Int) = withContext(Dispatchers.IO) {
        val existing = notificationDao.findByAuftragsId(orderId)
        if (existing != null) {
            NotificationScheduler.cancelOrderReminder(context, existing.notificationId ?: existing.id)
            notificationDao.deleteById(existing.id)
        }
    }

    suspend fun resyncAllActiveOrderNotifications(): Int = withContext(Dispatchers.IO) {
        val allActive = transaktionDao.getAllTransaktionen()
            .filter { it.contentVisibility != false && !it.auftragsId.isNullOrBlank() }
        val byOrder = allActive.groupBy { it.auftragsId!!.substringBefore('.').toIntOrNull() }
        var scheduledCount = 0
        val nowMs = System.currentTimeMillis()
        for ((orderId, items) in byOrder) {
            if (orderId == null || orderId <= 0) continue
            val lastTx = items.maxByOrNull { it.datum ?: 0L } ?: continue
            val lastMs = DateTimeUtils.ticksToEpochMs(lastTx.datum ?: 0L)
            if (lastMs > nowMs) {
                registerAndScheduleForOrder(
                    orderId = orderId,
                    zweck = lastTx.zweck ?: "Dauerauftrag",
                    lastOccurrenceDate = Date(lastMs),
                    amountStr = lastTx.betrag ?: "0,00"
                )
                scheduledCount++
            }
        }
        scheduledCount
    }
}
