package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "OvertimeItem",
    indices = [Index("Date"), Index("Is_Removed")]
)
data class OvertimeItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Time")
    val time: Int = 0,

    @ColumnInfo(name = "Is_Select")
    val isSelect: Boolean = false,

    @ColumnInfo(name = "Is_Removed")
    val isRemoved: Boolean = false,

    @ColumnInfo(name = "Date")
    val date: Long = 0L,

    @ColumnInfo(name = "Datumanzeige")
    val datumanzeige: String? = null
)
