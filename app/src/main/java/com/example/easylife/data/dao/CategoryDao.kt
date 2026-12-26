package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Query

@Dao
interface CategoryDao {
    @Query("SELECT COUNT(*) FROM Category")
    suspend fun getCount(): Int
}
