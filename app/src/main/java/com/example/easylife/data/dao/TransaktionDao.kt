package com.example.easylife.data.dao

import androidx.paging.PagingSource
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.entity.TransaktionWithAuftrag
import com.example.easylife.data.entity.TransaktionWithZweck

data class SaldoResult(
    val mainSaldo: Double?,
    val letterSaldo: Double?
)

@Dao
interface TransaktionDao {

    @Query("SELECT * FROM Transaktion WHERE Content_Visibility = 1 ORDER BY Datum DESC")
    fun pagingSourceAllActive(): PagingSource<Int, TransaktionEntity>

    @Transaction
    @Query("SELECT * FROM Transaktion WHERE Content_Visibility = 1 ORDER BY Datum DESC")
    fun pagingSourceAllActiveWithZweck(): PagingSource<Int, TransaktionWithZweck>

    @Transaction
    @Query("""
        SELECT * FROM Transaktion 
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (:accountFilter = 0 OR 
              (:accountFilter = 1 AND (Saldo_Visibility = 1 OR Saldo_Visibility IS NULL)) OR 
              (:accountFilter = 2 AND Saldo_Visibility = 0))
          AND (:searchQuery IS NULL OR :searchQuery = '' OR 
               Zweck LIKE '%' || :searchQuery || '%' OR 
               Notiz LIKE '%' || :searchQuery || '%' OR 
               Betrag LIKE '%' || :searchQuery || '%' OR 
               Datumanzeige LIKE '%' || :searchQuery || '%' OR 
               CAST(Id AS TEXT) LIKE '%' || :searchQuery || '%' OR 
               Auftrags_id LIKE '%' || :searchQuery || '%')
        ORDER BY Datum DESC
    """)
    fun pagingSourceFiltered(searchQuery: String?, accountFilter: Int): PagingSource<Int, TransaktionWithZweck>

    @Query("""
        SELECT 
            SUM(CASE WHEN (Saldo_Visibility = 1 OR Saldo_Visibility IS NULL) THEN CAST(REPLACE(REPLACE(Betrag, '.', ''), ',', '.') AS REAL) ELSE 0 END) as mainSaldo,
            SUM(CASE WHEN Saldo_Visibility = 0 THEN CAST(REPLACE(REPLACE(Betrag, '.', ''), ',', '.') AS REAL) ELSE 0 END) as letterSaldo
        FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (Datum IS NULL OR Datum <= :cutoffTicks)
    """)
    suspend fun getSaldoValues(cutoffTicks: Long): SaldoResult

    @Query("SELECT * FROM Transaktion ORDER BY Datum DESC")
    fun pagingSourceAll(): PagingSource<Int, TransaktionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaktion: TransaktionEntity)

    @Update
    suspend fun update(transaktion: TransaktionEntity)

    @Delete
    suspend fun delete(transaktion: TransaktionEntity)

    @Query("DELETE FROM Transaktion WHERE Id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM Transaktion WHERE Id = :id")
    suspend fun getById(id: Int): TransaktionEntity?

    @Query("SELECT COUNT(*) FROM Transaktion")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM Transaktion WHERE Content_Visibility = 1")
    suspend fun getActiveCount(): Int

    @Query("SELECT * FROM Transaktion")
    suspend fun getAllTransaktionen(): List<TransaktionEntity>

    @Query("SELECT * FROM Transaktion ORDER BY Datum ASC LIMIT 1")
    suspend fun getOldestTransaktion(): TransaktionEntity?

    @Query("SELECT * FROM Transaktion ORDER BY Datum DESC LIMIT 1")
    suspend fun getNewestTransaktion(): TransaktionEntity?

    @Transaction
    @Query("SELECT * FROM Transaktion WHERE Auftrags_id IS NOT NULL AND Auftrags_id != ''")
    suspend fun getTransaktionenWithAuftrag(): List<TransaktionWithAuftrag>
}
