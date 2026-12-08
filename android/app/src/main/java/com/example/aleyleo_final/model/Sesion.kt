package com.example.aleyleo_final.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sesion", foreignKeys = [ForeignKey(
    entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"],
    onDelete = ForeignKey.CASCADE
)], indices = [Index("usuarioId")])
data class Sesion(@PrimaryKey val id: Int = 1, val usuarioId: Long)
