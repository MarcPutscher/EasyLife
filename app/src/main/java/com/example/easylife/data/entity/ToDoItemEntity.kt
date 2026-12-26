package com.example.easylife.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "To_Do_Item",
    indices = [
        Index("CategoryID"),
        Index("Reminder"),
        Index("Self_Destruct_Date"),
        Index("Is_Removed")
    ]
)
data class ToDoItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int = 0,

    @ColumnInfo(name = "To_Do")
    val toDo: String? = null,

    @ColumnInfo(name = "Reminder")
    val reminder: Long = 0L,

    @ColumnInfo(name = "Self_Destruct_Date")
    val selfDestructDate: Long = 0L,

    @ColumnInfo(name = "Datumanzeige")
    val datumanzeige: String? = null,

    @ColumnInfo(name = "Timeanzeige")
    val timeanzeige: String? = null,

    @ColumnInfo(name = "PseudoDate")
    val pseudoDate: String? = null,

    @ColumnInfo(name = "ViewDate")
    val viewDate: String? = null,

    @ColumnInfo(name = "Is_Important")
    val isImportant: Boolean = false,

    @ColumnInfo(name = "Is_Removed")
    val isRemoved: Boolean = false,

    @ColumnInfo(name = "Is_Done")
    val isDone: Boolean = false,

    @ColumnInfo(name = "Is_Select")
    val isSelect: Boolean = false,

    @ColumnInfo(name = "Time_Select")
    val timeSelect: Boolean = false,

    @ColumnInfo(name = "Note")
    val note: String? = null,

    @ColumnInfo(name = "CategoryID")
    val categoryId: Int = 0,

    @ColumnInfo(name = "Item_BackgroundColor")
    val itemBackgroundColor: String? = "#e3f2ff"
)
