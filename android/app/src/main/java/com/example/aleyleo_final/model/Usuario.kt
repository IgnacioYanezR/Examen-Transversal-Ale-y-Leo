package com.example.aleyleo_final.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios", indices = [Index(value = ["mail"], unique = true)])
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val mail: String,
    val passwordHash: String,
    val salt: String,
    @androidx.room.ColumnInfo(defaultValue = "0") val esAdmin: Boolean = false
)
