package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.easylife.data.entity.SuggestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SuggestionDao {

    @Query("SELECT * FROM Suggestion ORDER BY Id DESC")
    fun observeAll(): Flow<List<SuggestionEntity>>

    @Query("SELECT * FROM Suggestion ORDER BY Id DESC")
    suspend fun getAll(): List<SuggestionEntity>

    @Query("SELECT * FROM Suggestion WHERE UPPER(Suggestion_value) = UPPER(:value) LIMIT 1")
    suspend fun findByValueIgnoreCase(value: String): SuggestionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(suggestion: SuggestionEntity): Long

    @Query("DELETE FROM Suggestion WHERE Id = :id")
    suspend fun deleteById(id: Int)
}
