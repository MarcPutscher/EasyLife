package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.StylingprofileEntity

@Dao
interface StylingprofileDao {

    @Query("SELECT * FROM Stylingprofile ORDER BY Id DESC")
    suspend fun getAll(): List<StylingprofileEntity>

    @Query("SELECT * FROM Stylingprofile WHERE Id = :id LIMIT 1")
    suspend fun getById(id: Int): StylingprofileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: StylingprofileEntity): Long

    @Update
    suspend fun update(profile: StylingprofileEntity)

    @Query("DELETE FROM Stylingprofile WHERE Id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM Stylingprofile")
    suspend fun getCount(): Int
}
