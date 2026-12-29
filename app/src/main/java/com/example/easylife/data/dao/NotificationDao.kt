package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.NotificationEntity

@Dao
interface NotificationDao {

    @Query("SELECT * FROM Notification ORDER BY Id DESC")
    suspend fun getAll(): List<NotificationEntity>

    @Query("SELECT * FROM Notification WHERE Auftrags_ID = :auftragsId LIMIT 1")
    suspend fun findByAuftragsId(auftragsId: Int): NotificationEntity?

    @Query("SELECT * FROM Notification WHERE Notification_ID = :notificationId LIMIT 1")
    suspend fun findByNotificationId(notificationId: Int): NotificationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity): Long

    @Update
    suspend fun update(notification: NotificationEntity)

    @Query("DELETE FROM Notification WHERE Id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM Notification WHERE Auftrags_ID = :auftragsId")
    suspend fun deleteByAuftragsId(auftragsId: Int)

    @Query("SELECT COUNT(*) FROM Notification")
    suspend fun getCount(): Int
}
