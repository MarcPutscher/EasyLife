package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Notification")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Auftrags_ID")
    val auftragsId: Int? = 0,

    @ColumnInfo(name = "Notification_ID")
    val notificationId: Int? = 0
)
