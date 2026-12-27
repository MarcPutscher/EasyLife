package com.example.easylife.data.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat

object NotificationScheduler {

    private const val CHANNEL_ID = "easylife_recurring_orders"
    private const val CHANNEL_NAME = "Dauerauftrag Benachrichtigungen"

    fun scheduleRecurringOrderNotification(
        context: Context,
        orderId: Long,
        zweck: String,
        amountStr: String,
        intervalType: String
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Erinnerungen für fällige Daueraufträge"
        }
        notificationManager.createNotificationChannel(channel)

        val title = "Dauerauftrag erstellt"
        val message = "Dauerauftrag für '$zweck' ($amountStr € - $intervalType) wurde angelegt."

        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(orderId.toInt(), notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
