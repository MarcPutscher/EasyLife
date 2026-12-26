package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Transaktion",
    indices = [
        Index("Datum"),
        Index("Auftrags_id"),
        Index("Zweck"),
        Index("Content_Visibility")
    ]
)
data class TransaktionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Zweck")
    val zweck: String? = null,

    @ColumnInfo(name = "Betrag")
    val betrag: String? = null,

    @ColumnInfo(name = "Datum")
    val datum: Long = 0L, // .NET DateTime Ticks

    @ColumnInfo(name = "Datumanzeige")
    val datumanzeige: String? = null,

    @ColumnInfo(name = "Notiz")
    val notiz: String? = null,

    @ColumnInfo(name = "Auftrags_id")
    val auftragsId: String? = null,

    @ColumnInfo(name = "Auftrags_Option")
    val auftragsOption: Int = 1,

    @ColumnInfo(name = "Anzahl_an_Wiederholungen")
    val anzahlAnWiederholungen: String? = null,

    @ColumnInfo(name = "Art_an_Wiederholungen")
    val artAnWiederholungen: String? = null,

    @ColumnInfo(name = "Speziell")
    val speziell: String? = null,

    @ColumnInfo(name = "Order_Visibility")
    val orderVisibility: Boolean = false,

    @ColumnInfo(name = "Content_Visibility")
    val contentVisibility: Boolean = true,

    @ColumnInfo(name = "Balance_Visibility")
    val balanceVisibility: Boolean = true,

    @ColumnInfo(name = "Balance_Visibility_String")
    val balanceVisibilityString: String? = "Ja",

    @ColumnInfo(name = "Saldo_Visibility")
    val saldoVisibility: Boolean = true,

    @ColumnInfo(name = "Saldo_Visibility_String")
    val saldoVisibilityString: String? = "Ja",

    @ColumnInfo(name = "Pseudotext")
    val pseudotext: String? = null
)
