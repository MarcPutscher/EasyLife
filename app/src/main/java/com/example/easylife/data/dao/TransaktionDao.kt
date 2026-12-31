package com.example.easylife.data.dao

import androidx.paging.PagingSource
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

data class ZweckAggregateRow(
    val zweck: String,
    val count: Int,
    val totalAmount: Double
)

data class DateRangeResult(
    val minTicks: Long?,
    val maxTicks: Long?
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
          AND (:startTicks IS NULL OR Datum >= :startTicks)
          AND (:endTicks IS NULL OR Datum <= :endTicks)
          AND (:searchQuery IS NULL OR :searchQuery = '' OR (
               (:searchZweck = 1 AND Zweck LIKE '%' || :searchQuery || '%') OR 
               (:searchNotiz = 1 AND Notiz LIKE '%' || :searchQuery || '%') OR 
               (:searchBetrag = 1 AND Betrag LIKE '%' || :searchQuery || '%') OR 
               (:searchDatum = 1 AND Datumanzeige LIKE '%' || :searchQuery || '%') OR 
               (:searchTxId = 1 AND CAST(Id AS TEXT) LIKE '%' || :searchQuery || '%') OR 
               (:searchAuftragsId = 1 AND Auftrags_id LIKE '%' || :searchQuery || '%')))
        ORDER BY 
            CASE WHEN :sortByZweck = 1 THEN LOWER(COALESCE(Zweck, '')) END ASC,
            Datum DESC,
            Id DESC
    """)
    fun pagingSourceFiltered(
        searchQuery: String?,
        accountFilter: Int,
        startTicks: Long? = null,
        endTicks: Long? = null,
        sortByZweck: Boolean = false,
        searchZweck: Boolean = true,
        searchNotiz: Boolean = true,
        searchBetrag: Boolean = true,
        searchDatum: Boolean = true,
        searchTxId: Boolean = true,
        searchAuftragsId: Boolean = true
    ): PagingSource<Int, TransaktionWithZweck>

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
    suspend fun insert(transaktion: TransaktionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transaktionen: List<TransaktionEntity>): List<Long>

    @Update
    suspend fun update(transaktion: TransaktionEntity)

    @Delete
    suspend fun delete(transaktion: TransaktionEntity)

    @Query("DELETE FROM Transaktion WHERE Id = :id")
    suspend fun deleteById(id: Int)

    @Query("UPDATE Transaktion SET Content_Visibility = 0 WHERE Id = :id")
    suspend fun softDeleteById(id: Int)

    @Query("UPDATE Transaktion SET Content_Visibility = 0 WHERE Auftrags_id LIKE :orderIdPrefix || '.%' OR Auftrags_id = :orderIdPrefix")
    suspend fun softDeleteOrderSeries(orderIdPrefix: String)

    @Query("UPDATE Transaktion SET Content_Visibility = 0 WHERE (Auftrags_id LIKE :orderIdPrefix || '.%' OR Auftrags_id = :orderIdPrefix) AND Datum >= :fromTicks")
    suspend fun softDeleteOrderSeriesFromDate(orderIdPrefix: String, fromTicks: Long)

    @Query("DELETE FROM Transaktion WHERE Auftrags_id LIKE :orderIdPrefix || '.%' OR Auftrags_id = :orderIdPrefix")
    suspend fun deleteOrderSeries(orderIdPrefix: String)

    @Query("""
        UPDATE Transaktion 
        SET Zweck = :newZweckName,
            Betrag = CASE 
                WHEN :isIncome = 1 THEN (CASE WHEN INSTR(Betrag, '-') = 1 THEN SUBSTR(Betrag, 2) ELSE Betrag END)
                ELSE (CASE WHEN INSTR(Betrag, '-') = 1 THEN Betrag ELSE '-' || Betrag END)
            END
        WHERE :oldZweckName != '' AND (Zweck = :oldZweckName OR Zweck LIKE :oldZweckName || ':%')
    """)
    suspend fun updateZweckAndDirectionOnTransactions(oldZweckName: String, newZweckName: String, isIncome: Boolean): Int

    @Query("UPDATE Transaktion SET Content_Visibility = 0 WHERE :zweckName != '' AND (Zweck = :zweckName OR Zweck LIKE :zweckName || ':%')")
    suspend fun softDeleteTransaktionenByZweck(zweckName: String): Int

    @Transaction
    @Query("""
        SELECT * FROM Transaktion 
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND Id != :txId
          AND Datum = :datum
          AND (
              ABS(CAST(REPLACE(REPLACE(Betrag, '.', ''), ',', '.') AS REAL)) = :absAmount
          )
        ORDER BY Id DESC
        LIMIT 1
    """)
    suspend fun findComplementaryTransaction(txId: Int, datum: Long, absAmount: Double): TransaktionWithZweck?

    @Transaction
    @Query("SELECT * FROM Transaktion WHERE Content_Visibility = 0 ORDER BY Id DESC")
    suspend fun getDisabledTransaktionenWithZweck(): List<TransaktionWithZweck>

    @Query("UPDATE Transaktion SET Content_Visibility = 1 WHERE Id = :id")
    suspend fun reviveById(id: Int)

    @Query("UPDATE Transaktion SET Content_Visibility = 1 WHERE Auftrags_id LIKE :orderIdPrefix || '.%' OR Auftrags_id = :orderIdPrefix")
    suspend fun reviveOrderSeries(orderIdPrefix: String)

    @Query("DELETE FROM Transaktion WHERE Content_Visibility = 0 AND Id = :id")
    suspend fun permanentDeleteById(id: Int)

    @Query("DELETE FROM Transaktion WHERE Content_Visibility = 0 AND (Auftrags_id LIKE :orderIdPrefix || '.%' OR Auftrags_id = :orderIdPrefix)")
    suspend fun permanentDeleteOrderSeries(orderIdPrefix: String)

    @Query("DELETE FROM Transaktion WHERE Content_Visibility = 0")
    suspend fun emptyTrashcan()

    @Query("SELECT * FROM Transaktion WHERE Id = :id")
    suspend fun getById(id: Int): TransaktionEntity?

    @Query("SELECT COUNT(*) FROM Transaktion")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM Transaktion WHERE Content_Visibility = 1")
    suspend fun getActiveCount(): Int

    @Query("SELECT COUNT(*) FROM Transaktion WHERE Zweck = :zweckName OR Zweck LIKE :zweckName || ':%'")
    suspend fun countUsageOfZweck(zweckName: String): Int

    @Query("SELECT * FROM Transaktion WHERE Content_Visibility = 1 AND (Auftrags_id LIKE :orderIdPrefix || '.%' OR Auftrags_id = :orderIdPrefix) ORDER BY Datum ASC")
    suspend fun getActiveTransaktionenForOrder(orderIdPrefix: String): List<TransaktionEntity>

    @Query("SELECT * FROM Transaktion")
    suspend fun getAllTransaktionen(): List<TransaktionEntity>

    @Query("SELECT * FROM Transaktion ORDER BY Datum ASC LIMIT 1")
    suspend fun getOldestTransaktion(): TransaktionEntity?

    @Query("SELECT * FROM Transaktion ORDER BY Datum DESC LIMIT 1")
    suspend fun getNewestTransaktion(): TransaktionEntity?

    @Transaction
    @Query("SELECT * FROM Transaktion WHERE Auftrags_id IS NOT NULL AND Auftrags_id != ''")
    suspend fun getTransaktionenWithAuftrag(): List<TransaktionWithAuftrag>

    @Query("""
        SELECT * FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND Auftrags_id IS NOT NULL AND Auftrags_id != ''
        ORDER BY Datum ASC
    """)
    suspend fun getActiveRecurringTransactions(): List<TransaktionEntity>

    @Query("""
        SELECT 
            Zweck AS zweck,
            COUNT(*) AS count,
            COALESCE(SUM(
                CASE 
                    WHEN INSTR(Betrag, ',') > 0 THEN CAST(REPLACE(REPLACE(Betrag, '.', ''), ',', '.') AS REAL)
                    ELSE CAST(Betrag AS REAL)
                END
            ), 0.0) AS totalAmount
        FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (Balance_Visibility = 1 OR Balance_Visibility IS NULL)
          AND Datum >= :startTicks
          AND Datum <= :endTicks
          AND Zweck IS NOT NULL
        GROUP BY Zweck
        ORDER BY Zweck ASC
    """)
    suspend fun getBalanceAggregatesInRange(startTicks: Long, endTicks: Long): List<ZweckAggregateRow>

    @Query("""
        SELECT * FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (Balance_Visibility = 1 OR Balance_Visibility IS NULL)
          AND Datum >= :startTicks
          AND Datum <= :endTicks
          AND Zweck = :zweck
        ORDER BY Datum DESC
    """)
    suspend fun getBalanceTransactionsForZweckInRange(
        zweck: String,
        startTicks: Long,
        endTicks: Long
    ): List<TransaktionEntity>

    @Query("""
        SELECT * FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (Balance_Visibility = 1 OR Balance_Visibility IS NULL)
          AND Datum >= :startTicks
          AND Datum <= :endTicks
          AND Zweck IS NOT NULL
        ORDER BY Datum DESC
    """)
    suspend fun getBalanceTransactionsInRange(
        startTicks: Long,
        endTicks: Long
    ): List<TransaktionEntity>

    @Query("""
        SELECT MIN(Datum) AS minTicks, MAX(Datum) AS maxTicks
        FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (Balance_Visibility = 1 OR Balance_Visibility IS NULL)
          AND Datum IS NOT NULL AND Datum > 0
    """)
    suspend fun getBalanceDateRange(): DateRangeResult

    /**
     * Aggregiert alle Ausgaben (Hauptkonto: Saldo_Visibility = 1, negativer Betrag) im Zeitraum für das Budget-System
     * (1:1 Home_PageModel.Budget_Methode).
     */
    @Query("""
        SELECT 
            Zweck AS zweck,
            COUNT(*) AS count,
            COALESCE(SUM(
                ABS(
                    CASE 
                        WHEN INSTR(Betrag, ',') > 0 THEN CAST(REPLACE(REPLACE(Betrag, '.', ''), ',', '.') AS REAL)
                        ELSE CAST(Betrag AS REAL)
                    END
                )
            ), 0.0) AS totalAmount
        FROM Transaktion
        WHERE (Content_Visibility = 1 OR Content_Visibility IS NULL)
          AND (Saldo_Visibility = 1 OR Saldo_Visibility IS NULL)
          AND Datum >= :startTicks
          AND Datum <= :endTicks
          AND Zweck IS NOT NULL
          AND (
              CASE 
                  WHEN INSTR(Betrag, ',') > 0 THEN CAST(REPLACE(REPLACE(Betrag, '.', ''), ',', '.') AS REAL)
                  ELSE CAST(Betrag AS REAL)
              END
          ) < 0
        GROUP BY Zweck
        ORDER BY Zweck ASC
    """)
    suspend fun getMonthlyBudgetExpensesInRange(startTicks: Long, endTicks: Long): List<ZweckAggregateRow>
}
