package com.example.aleyleo_final

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.aleyleo_final.catalogo.data.*
import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import com.example.aleyleo_final.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MigracionesTest {
    @Test fun migracionUnoATresConservaUsuarioSesionYLectura() = comprobar(1)
    @Test fun migracionDosATresConservaTambienSolicitudYCarrito() = comprobar(2)

    private fun comprobar(version: Int) = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val nombre = "migracion-${UUID.randomUUID()}.db"
        val archivo = context.getDatabasePath(nombre)
        archivo.parentFile?.mkdirs()
        var actual: AppDatabase? = null
        try {
            val esquema = instrumentation.context.assets.open(
                "com.example.aleyleo_final.model.AppDatabase/$version.json"
            ).bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
            SQLiteDatabase.openOrCreateDatabase(archivo, null).use { anterior ->
                val tablas = esquema.getJSONArray("entities")
                for (i in 0 until tablas.length()) {
                    val tabla = tablas.getJSONObject(i)
                    val nombreTabla = tabla.getString("tableName")
                    anterior.execSQL(tabla.getString("createSql").replace("\${TABLE_NAME}", nombreTabla))
                    val indices = tabla.getJSONArray("indices")
                    for (j in 0 until indices.length()) {
                        anterior.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", nombreTabla))
                    }
                }
                val setup = esquema.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) anterior.execSQL(setup.getString(i))
                val sal = PasswordHasher.nuevaSal()
                anterior.execSQL("INSERT INTO usuarios (id,nombre,mail,passwordHash,salt) VALUES (1,?,?,?,?)",
                    arrayOf("Cuenta anterior", ADMIN_MAIL, PasswordHasher.hash("Anterior123", sal), sal))
                anterior.execSQL("INSERT INTO sesion (id,usuarioId) VALUES (1,1)")
                anterior.execSQL("INSERT INTO lecturas (id,usuarioId,contenido,fecha) VALUES (1,1,'Lectura anterior',1000)")
                if (version == 2) {
                    anterior.execSQL("INSERT INTO favoritos (usuarioId,codigo) VALUES (1,'ART-001')")
                    anterior.execSQL("INSERT INTO carrito (usuarioId,codigo,cantidad) VALUES (1,'ART-001',2)")
                    anterior.execSQL("INSERT INTO pedidos (id,usuarioId,fecha,destinatario,direccion,total) VALUES (1,1,1000,'Ana','Calle Prueba 123',100)")
                    anterior.execSQL("INSERT INTO lineas_pedido (pedidoId,codigo,nombre,precio,cantidad) VALUES (1,'ART-001','Nombre anterior',100,1)")
                }
                anterior.version = version
            }
            val db = Room.databaseBuilder(context, AppDatabase::class.java, nombre)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3).addCallback(CATALOGO_CALLBACK).build()
            actual = db
            // Estas consultas abren Room y hacen que valide el esquema migrado.
            val anterior = requireNotNull(db.dao().buscarUsuario(ADMIN_MAIL))
            assertFalse(anterior.esAdmin)
            assertTrue(PasswordHasher.verificar("Anterior123", anterior))
            assertEquals(1L, db.dao().sesionActual()?.id)
            assertEquals("Lectura anterior", db.dao().observarLecturas(1).first().single().contenido)
            assertTrue(requireNotNull(db.dao().buscarUsuario("admin1@aleyleo.local")).esAdmin)
            assertEquals(10, db.tiendaDao().productos().first().size)
            if (version == 2) {
                assertEquals(2, db.tiendaDao().leerCarrito(1).single().cantidad)
                assertEquals("ART-001", db.tiendaDao().favoritos(1).first().single().codigo)
                val pedido = db.tiendaDao().pedidos(1).first().single()
                assertEquals("Nombre anterior", pedido.lineas.single().nombre)
                assertEquals(100L, pedido.pedido.total)
                assertNotNull(EnlacesQr.ruta(EnlacesQr.solicitud(pedido.pedido.token)))
            }
        } finally {
            actual?.close()
            context.deleteDatabase(nombre)
        }
    }
}
