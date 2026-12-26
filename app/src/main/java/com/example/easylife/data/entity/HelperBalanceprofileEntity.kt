package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "HelperBalanceprofile")
data class HelperBalanceprofileEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Outcome_Account")
    val outcomeAccount: String? = null,

    @ColumnInfo(name = "Income_Account")
    val incomeAccount: String? = null,

    @ColumnInfo(name = "Outcome_Cash")
    val outcomeCash: String? = null,

    @ColumnInfo(name = "Income_Cash")
    val incomeCash: String? = null,

    @ColumnInfo(name = "Letter_Outcome")
    val letterOutcome: String? = null,

    @ColumnInfo(name = "Letter_Income")
    val letterIncome: String? = null,

    @ColumnInfo(name = "Ignore")
    val ignore: String? = null
)
