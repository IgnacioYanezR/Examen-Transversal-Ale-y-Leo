package com.example.aleyleo_final.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "lecturas", foreignKeys = [ForeignKey(
    entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"],
    onDelete = ForeignKey.CASCADE
)], indices = [Index("usuarioId")])
data class LecturaQr(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long,
    val contenido: String,
    val fecha: Long = System.currentTimeMillis()
)
