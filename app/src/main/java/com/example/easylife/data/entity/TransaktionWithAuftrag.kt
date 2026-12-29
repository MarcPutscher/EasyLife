package com.example.easylife.data.entity

import androidx.room.Embedded
import androidx.room.Relation

data class TransaktionWithAuftrag(
    @Embedded
    val transaktion: TransaktionEntity,

    @Relation(
        parentColumn = "Auftrags_id",
        entityColumn = "Id",
        entity = AuftragEntity::class
    )
    val auftragEntity: AuftragEntity?
)
