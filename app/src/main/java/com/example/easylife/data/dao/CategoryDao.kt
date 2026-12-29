package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT COUNT(*) FROM Category")
    suspend fun getCount(): Int

    @Query("SELECT * FROM Category ORDER BY Title ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM Category ORDER BY Title ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM Category WHERE Id = :id LIMIT 1")
    suspend fun getById(id: Int): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM Category WHERE Id = :id")
    suspend fun deleteById(id: Int)
}
