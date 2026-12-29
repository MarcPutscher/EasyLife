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

    @Query("DELETE FROM Auftrag WHERE Id = :id")
    suspend fun deleteById(id: Int)

    @Query("""
        DELETE FROM Auftrag WHERE Id NOT IN (
            SELECT DISTINCT CAST(
                CASE 
                    WHEN INSTR(Auftrags_id, '.') > 0 THEN SUBSTR(Auftrags_id, 1, INSTR(Auftrags_id, '.') - 1)
                    ELSE Auftrags_id 
                END AS INTEGER
            ) 
            FROM Transaktion 
            WHERE Auftrags_id IS NOT NULL AND Auftrags_id != ''
        )
    """)
    suspend fun cleanOrphanAuftraege()
}
