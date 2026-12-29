package com.example.easylife.data.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object NotificationScheduler {

    private const val CHANNEL_ID = "easylife_recurring_orders"
    private const val CHANNEL_NAME = "Dauerauftrag Benachrichtigungen"

    fun areNotificationsEnabled(context: Context): Boolean {
        return try {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        } catch (_: Exception) {
            false
        }
    }

    private fun ensureChannel(context: Context): NotificationManager {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Erinnerungen für fällige oder auslaufende Daueraufträge"
        }
        notificationManager.createNotificationChannel(channel)
        return notificationManager
    }

    fun showImmediateNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String
    ) {
        val notificationManager = ensureChannel(context)
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            notificationManager.notify(notificationId, notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun scheduleRecurringOrderNotification(
        context: Context,
        orderId: Long,
        zweck: String,
        amountStr: String,
        intervalType: String
    ) {
        showImmediateNotification(
            context = context,
            notificationId = orderId.toInt(),
            title = "Dauerauftrag erstellt",
            message = "Dauerauftrag für '$zweck' ($amountStr € - $intervalType) wurde angelegt."
        )
    }

    fun scheduleOrderReminder(
        context: Context,
        notificationId: Int,
        triggerAtMillis: Long,
        title: String,
        message: String
    ): Boolean {
        if (triggerAtMillis <= System.currentTimeMillis()) return false
        return try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, OrderNotificationReceiver::class.java).apply {
                putExtra(OrderNotificationReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(OrderNotificationReceiver.EXTRA_TITLE, title)
                putExtra(OrderNotificationReceiver.EXTRA_MESSAGE, message)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun cancelOrderReminder(context: Context, notificationId: Int) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, OrderNotificationReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
