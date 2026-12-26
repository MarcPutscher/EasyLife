package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.AuftragEntity

@Dao
interface AuftragDao {
    @Query("SELECT COUNT(*) FROM Auftrag")
    suspend fun getCount(): Int

    @Query("SELECT * FROM Auftrag WHERE Id = :id")
    suspend fun getById(id: Int): AuftragEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(auftrag: AuftragEntity): Long

    @Update
    suspend fun update(auftrag: AuftragEntity)

    @Delete
    suspend fun delete(auftrag: AuftragEntity)
}
