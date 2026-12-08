package com.example.aleyleo_final.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.aleyleo_final.catalogo.data.*

@Database(entities = [Usuario::class, LecturaQr::class, Sesion::class, Favorito::class, ItemCarrito::class, Pedido::class, LineaPedido::class, ProductoEntity::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao
    abstract fun tiendaDao(): TiendaDao

    companion object {
        @Volatile private var instancia: AppDatabase? = null
        fun obtener(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "aleyleo.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).addCallback(CATALOGO_CALLBACK).build().also { instancia = it }
        }
    }
}
