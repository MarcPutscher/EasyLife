package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Query

@Dao
interface HelperBalanceDao {
    @Query("SELECT COUNT(*) FROM HelperBalanceprofile")
    suspend fun getCount(): Int
}
