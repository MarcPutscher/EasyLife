package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistente Lern-Regel für den Split-Kassenzettel-Scanner:
 * Ordnet einem normalisierten Artikel-Schlüsselwort (lowercase, getrimmt, z. B. "katzenstreu")
 * automatisch einen Zweck (z. B. "Tiere") für zukünftige Kassenbons zu.
 */
@Entity(tableName = "receipt_item_rules")
data class ReceiptItemRuleEntity(
    @PrimaryKey
    @ColumnInfo(name = "keyword")
    val keyword: String,

    @ColumnInfo(name = "zweckName")
    val zweckName: String
)
