package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.ToDoItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ToDoDao {

    @Query("SELECT * FROM To_Do_Item WHERE (Is_Removed = 0 OR Is_Removed IS NULL) ORDER BY Is_Done ASC, Is_Important DESC, Id DESC")
    fun observeActiveToDos(): Flow<List<ToDoItemEntity>>

    @Query("SELECT * FROM To_Do_Item WHERE Is_Removed = 1 ORDER BY Id DESC")
    fun observeDeletedToDos(): Flow<List<ToDoItemEntity>>

    @Query("SELECT * FROM To_Do_Item ORDER BY Id DESC")
    suspend fun getAllToDos(): List<ToDoItemEntity>

    @Query("SELECT * FROM To_Do_Item WHERE Id = :id LIMIT 1")
    suspend fun getById(id: Int): ToDoItemEntity?

    @Query("SELECT * FROM To_Do_Item WHERE LOWER(To_Do) = LOWER(:title) AND (Is_Removed = 0 OR Is_Removed IS NULL) LIMIT 1")
    suspend fun findActiveByTitle(title: String): ToDoItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ToDoItemEntity): Long

    @Update
    suspend fun update(item: ToDoItemEntity)

    @Query("UPDATE To_Do_Item SET Is_Done = :isDone WHERE Id = :id")
    suspend fun setDone(id: Int, isDone: Boolean)

    @Query("UPDATE To_Do_Item SET Is_Important = :isImportant WHERE Id = :id")
    suspend fun setImportant(id: Int, isImportant: Boolean)

    @Query("UPDATE To_Do_Item SET Is_Removed = 1, Self_Destruct_Date = :selfDestructTicks WHERE Id = :id")
    suspend fun softDelete(id: Int, selfDestructTicks: Long)

    @Query("UPDATE To_Do_Item SET Is_Removed = 0, Self_Destruct_Date = 0 WHERE Id = :id")
    suspend fun restore(id: Int)

    @Query("DELETE FROM To_Do_Item WHERE Id = :id")
    suspend fun permanentDelete(id: Int)

    @Query("DELETE FROM To_Do_Item WHERE Is_Removed = 1")
    suspend fun emptyDeletedToDos()
}
