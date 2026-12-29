package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Auftrag")
data class AuftragEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Option")
    val option: Int? = 0,

    @ColumnInfo(name = "Anzahl_an_Wiederholungen")
    val anzahlAnWiederholungen: String? = null,

    @ColumnInfo(name = "Art_an_Wiederholungen")
    val artAnWiederholungen: String? = null,

    @ColumnInfo(name = "Speziell")
    val speziell: String? = null
)
