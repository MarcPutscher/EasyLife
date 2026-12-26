package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Budget")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Name")
    val name: String? = null,

    @ColumnInfo(name = "Goal")
    val goal: Double? = 0.0,

    @ColumnInfo(name = "Current")
    val current: Double? = 0.0,

    @ColumnInfo(name = "Name_Of_Enabled_Reasons")
    val nameOfEnabledReasons: String? = null
)
