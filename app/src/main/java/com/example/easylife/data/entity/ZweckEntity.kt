package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Zweck",
    indices = [Index("Benutzerdefinierter_Zweck")]
)
data class ZweckEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Benutzerdefinierter_Zweck")
    val benutzerdefinierterZweck: String? = null,

    @ColumnInfo(name = "Reason_Visibility")
    val reasonVisibility: Boolean = true,

    @ColumnInfo(name = "Benutzerdefinierter_Prevalence")
    val benutzerdefinierterPrevalence: Int = 0
)
