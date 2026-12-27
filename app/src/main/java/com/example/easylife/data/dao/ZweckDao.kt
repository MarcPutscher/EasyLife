package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.easylife.data.entity.ZweckEntity

@Dao
interface ZweckDao {
    @Query("SELECT COUNT(*) FROM Zweck")
    suspend fun getCount(): Int

    @Query("SELECT * FROM Zweck WHERE (Reason_Visibility = 1 OR Reason_Visibility IS NULL) ORDER BY Benutzerdefinierter_Prevalence DESC, Benutzerdefinierter_Zweck ASC")
    suspend fun getActiveZwecke(): List<ZweckEntity>

    @Query("SELECT * FROM Zweck ORDER BY Benutzerdefinierter_Prevalence DESC, Benutzerdefinierter_Zweck ASC")
    suspend fun getAllZwecke(): List<ZweckEntity>

    @Query("SELECT * FROM Zweck WHERE LOWER(Benutzerdefinierter_Zweck) LIKE LOWER(:zweckName || ':%') OR LOWER(Benutzerdefinierter_Zweck) = LOWER(:zweckName) LIMIT 1")
    suspend fun findZweckByName(zweckName: String): ZweckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(zweck: ZweckEntity): Long

    @Update
    suspend fun update(zweck: ZweckEntity)

    @Query("UPDATE Zweck SET Reason_Visibility = 0 WHERE Id = :id")
    suspend fun softDeleteZweck(id: Int)

    @Query("UPDATE Zweck SET Reason_Visibility = 1 WHERE Id = :id")
    suspend fun restoreZweck(id: Int)

    @Query("SELECT * FROM Zweck WHERE Reason_Visibility = 0 ORDER BY Benutzerdefinierter_Zweck ASC")
    suspend fun getDeletedZwecke(): List<ZweckEntity>

    @Query("UPDATE Zweck SET Benutzerdefinierter_Prevalence = COALESCE(Benutzerdefinierter_Prevalence, 0) + 1 WHERE Benutzerdefinierter_Zweck = :zweckName OR Benutzerdefinierter_Zweck LIKE :zweckName || ':%'")
    suspend fun incrementPrevalence(zweckName: String)

    @Query("UPDATE Zweck SET Benutzerdefinierter_Prevalence = MAX(0, COALESCE(Benutzerdefinierter_Prevalence, 0) - 1) WHERE Benutzerdefinierter_Zweck = :zweckName OR Benutzerdefinierter_Zweck LIKE :zweckName || ':%'")
    suspend fun decrementPrevalence(zweckName: String)
}
