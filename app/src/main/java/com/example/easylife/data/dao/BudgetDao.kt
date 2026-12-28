package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    @Query("SELECT * FROM Budget ORDER BY CASE WHEN Name = 'Monat' THEN 0 ELSE 1 END, Name ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM Budget ORDER BY CASE WHEN Name = 'Monat' THEN 0 ELSE 1 END, Name ASC")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT * FROM Budget WHERE LOWER(Name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): BudgetEntity?

    @Query("SELECT * FROM Budget WHERE Id = :id LIMIT 1")
    suspend fun getById(id: Int): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("DELETE FROM Budget WHERE Id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM Budget")
    suspend fun getCount(): Int
}
