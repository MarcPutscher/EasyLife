package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.HelperBalanceprofileEntity

@Dao
interface HelperBalanceDao {
    @Query("SELECT COUNT(*) FROM HelperBalanceprofile")
    suspend fun getCount(): Int

    @Query("SELECT * FROM HelperBalanceprofile ORDER BY Id ASC")
    suspend fun getAll(): List<HelperBalanceprofileEntity>

    @Query("SELECT * FROM HelperBalanceprofile WHERE Id = :id LIMIT 1")
    suspend fun getById(id: Int): HelperBalanceprofileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: HelperBalanceprofileEntity): Long

    @Update
    suspend fun update(profile: HelperBalanceprofileEntity)

    @Query("DELETE FROM HelperBalanceprofile WHERE Id = :id")
    suspend fun deleteById(id: Int)
}
