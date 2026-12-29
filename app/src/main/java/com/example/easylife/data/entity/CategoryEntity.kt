package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Category")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "Title")
    val title: String? = null,

    @ColumnInfo(name = "Color")
    val color: String? = null,

    @ColumnInfo(name = "Count")
    val count: Int? = 0,

    @ColumnInfo(name = "Is_Select")
    val isSelect: Boolean? = false
)
