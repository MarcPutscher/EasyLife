package com.example.easylife.data.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class OrderNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "EasyLife Dauerauftrag"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Ein geplanter Dauerauftrag läuft aus oder ist fällig."
        NotificationScheduler.showImmediateNotification(context, notificationId, title, message)
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
    }
}
