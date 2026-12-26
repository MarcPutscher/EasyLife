package com.example.easylife.data.entity

import androidx.room.Embedded
import androidx.room.Relation

data class TransaktionWithZweck(
    @Embedded
    val transaktion: TransaktionEntity,

    @Relation(
        parentColumn = "Zweck",
        entityColumn = "Benutzerdefinierter_Zweck",
        entity = ZweckEntity::class
    )
    val zweckEntity: ZweckEntity?
)
