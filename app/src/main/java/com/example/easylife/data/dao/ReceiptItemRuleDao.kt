package com.example.easylife.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.easylife.data.entity.ReceiptItemRuleEntity
import com.example.easylife.data.entity.TransaktionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReceiptItemRuleDao {

    @Query("SELECT * FROM receipt_item_rules ORDER BY keyword ASC")
    fun getAllRulesFlow(): Flow<List<ReceiptItemRuleEntity>>

    @Query("SELECT * FROM receipt_item_rules ORDER BY keyword ASC")
    suspend fun getAllRules(): List<ReceiptItemRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: ReceiptItemRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<ReceiptItemRuleEntity>)

    @Query("DELETE FROM receipt_item_rules WHERE keyword = :keyword")
    suspend fun deleteByKeyword(keyword: String)

    @Query("DELETE FROM receipt_item_rules")
    suspend fun deleteAll()

    /**
     * Bearbeitet eine bestehende Regel atomar – unterstützt auch das Ändern des Stichworts (Primärschlüssel).
     */
    @Transaction
    suspend fun replaceRule(oldKeyword: String, newRule: ReceiptItemRuleEntity) {
        if (!oldKeyword.equals(newRule.keyword, ignoreCase = true)) {
            deleteByKeyword(oldKeyword)
        }
        upsertRule(newRule)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplitTransaction(transaktion: TransaktionEntity): Long

    @Query("UPDATE Zweck SET Benutzerdefinierter_Prevalence = COALESCE(Benutzerdefinierter_Prevalence, 0) + 1 WHERE Benutzerdefinierter_Zweck LIKE :zweckName || ':%' OR Benutzerdefinierter_Zweck = :zweckName")
    suspend fun incrementZweckPrevalence(zweckName: String)

    /**
     * Speichert alle neuen/aktualisierten Lern-Regeln sowie sämtliche aufgeteilten
     * Zweck-Transaktionen eines Split-Kassenbons atomar in einer einzigen Room-Transaktion.
     */
    @Transaction
    suspend fun saveSplitReceiptAtomically(
        rulesToSave: List<ReceiptItemRuleEntity>,
        transactionsToInsert: List<TransaktionEntity>
    ): List<Long> {
        if (rulesToSave.isNotEmpty()) {
            upsertRules(rulesToSave)
        }
        val insertedIds = mutableListOf<Long>()
        for (tx in transactionsToInsert) {
            val newId = insertSplitTransaction(tx)
            insertedIds.add(newId)
            tx.zweck?.takeIf { it.isNotBlank() }?.let { zweckName ->
                incrementZweckPrevalence(zweckName)
            }
        }
        return insertedIds
    }
}
