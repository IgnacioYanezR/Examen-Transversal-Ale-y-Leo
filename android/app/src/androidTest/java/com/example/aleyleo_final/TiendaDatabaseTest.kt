package com.example.aleyleo_final

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.aleyleo_final.catalogo.data.*
import com.example.aleyleo_final.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TiendaDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databases = mutableListOf<AppDatabase>()
    private val names = mutableListOf<String>()

    private fun abrir(nombre: String? = null): AppDatabase {
        val builder = if (nombre == null) Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            else Room.databaseBuilder(context, AppDatabase::class.java, nombre)
        return builder.addMigrations(MIGRATION_1_2, MIGRATION_2_3).addCallback(CATALOGO_CALLBACK)
            .build().also { databases.add(it) }
    }

    @After fun limpiar() {
        databases.forEach { it.close() }
        names.forEach { context.deleteDatabase(it) }
    }

    private suspend fun cliente(db: AppDatabase, mail: String): Usuario {
        val repo = LocalAppRepository(db.dao())
        repo.registrar("Cliente", mail, "Password123", "Password123")
        repo.ingresar(mail, "Password123")
        return requireNotNull(db.dao().sesionActual())
    }

    private suspend fun administrador(db: AppDatabase): Usuario {
        LocalAppRepository(db.dao()).ingresar(ADMIN_MAIL, ADMIN_PASSWORD)
        return requireNotNull(db.dao().sesionActual())
    }

    private suspend fun rechazado(accion: suspend () -> Unit) {
        var rechazo = false
        try { accion() } catch (_: IllegalArgumentException) { rechazo = true }
        assertTrue("Se esperaba rechazar la operación", rechazo)
    }

    @Test fun clienteNoPuedeModificarProductosNiSuplantarAlAdministrador() = runBlocking {
        val db = abrir()
        val admin = administrador(db)
        val usuario = cliente(db, "ana@example.com")
        assertFalse(usuario.esAdmin)
        val tienda = LocalTiendaRepository(db)
        val producto = requireNotNull(db.tiendaDao().producto("ART-001"))
        rechazado { tienda.guardarProducto(usuario.id, producto.copy(precio = 1), false) }
        rechazado { tienda.guardarProducto(admin.id, producto.copy(precio = 1), false) }
        rechazado { tienda.eliminarProducto(usuario.id, producto.codigo) }
        assertEquals(producto, db.tiendaDao().producto(producto.codigo))
    }

    @Test fun solicitudConservaDetalleAlEditarYEliminarProducto() = runBlocking {
        val db = abrir()
        val usuario = cliente(db, "ana@example.com")
        val tienda = LocalTiendaRepository(db)
        val producto = requireNotNull(db.tiendaDao().producto("ART-001"))
        tienda.cambiarCantidad(usuario.id, producto.codigo, 1)
        val id = tienda.comprar(usuario.id, "Ana Cliente", "Calle Prueba 123, Santiago")
        assertTrue(db.tiendaDao().leerCarrito(usuario.id).isEmpty())
        val pedido = tienda.pedidos(usuario.id).first().single()
        assertEquals(id, pedido.pedido.id)
        assertEquals(producto.precio.toLong(), pedido.pedido.total)
        assertEquals(producto.stock, db.tiendaDao().producto(producto.codigo)?.stock)
        val admin = administrador(db)
        tienda.guardarProducto(admin.id, producto.copy(nombre = "Nombre nuevo", precio = 1000), false)
        tienda.eliminarProducto(admin.id, producto.codigo)
        assertNull(db.tiendaDao().producto(producto.codigo))
        val historico = tienda.abrirSolicitud(admin.id, pedido.pedido.token)
        assertEquals(producto.nombre, historico.lineas.single().nombre)
        assertEquals(producto.precio, historico.lineas.single().precio)
    }

    @Test fun solicitudPrivadaYFalloDeCompraNoVacianCarrito() = runBlocking {
        val db = abrir()
        val ana = cliente(db, "ana@example.com")
        val tienda = LocalTiendaRepository(db)
        tienda.cambiarCantidad(ana.id, "ART-001", 1)
        rechazado { tienda.comprar(ana.id, "Ana", "corta") }
        assertEquals(1, db.tiendaDao().leerCarrito(ana.id).size)
        assertTrue(tienda.pedidos(ana.id).first().isEmpty())
        tienda.comprar(ana.id, "Ana", "Calle Prueba 123, Santiago")
        val token = tienda.pedidos(ana.id).first().single().pedido.token
        val leo = cliente(db, "leo@example.com")
        rechazado { tienda.abrirSolicitud(leo.id, token) }
        assertTrue(tienda.pedidos(leo.id).first().isEmpty())
        LocalAppRepository(db.dao()).ingresar("ana@example.com", "Password123")
        assertEquals(ana.id, tienda.abrirSolicitud(ana.id, token).pedido.usuarioId)
    }

    @Test fun stockYLimiteDeCantidadSeValidan() = runBlocking {
        val db = abrir()
        val admin = administrador(db)
        val tienda = LocalTiendaRepository(db)
        val producto = requireNotNull(db.tiendaDao().producto("ART-001"))
        tienda.guardarProducto(admin.id, producto.copy(stock = 0), false)
        rechazado { tienda.cambiarCantidad(admin.id, producto.codigo, 1) }
        tienda.guardarProducto(admin.id, producto.copy(stock = 100), false)
        repeat(99) { tienda.cambiarCantidad(admin.id, producto.codigo, 1) }
        rechazado { tienda.cambiarCantidad(admin.id, producto.codigo, 1) }
        assertEquals(99, db.tiendaDao().leerCarrito(admin.id).single().cantidad)
    }

    @Test fun perfilSesionYCarritoPersistenAlReabrirLaBase() = runBlocking {
        val nombre = "prueba-${UUID.randomUUID()}.db".also { names.add(it) }
        val db = abrir(nombre)
        val usuario = cliente(db, "ana@example.com")
        LocalAppRepository(db.dao()).actualizarNombre(usuario.id, "Ana Nueva")
        LocalTiendaRepository(db).cambiarCantidad(usuario.id, "ART-001", 1)
        db.close()
        val reabierta = abrir(nombre)
        assertEquals(usuario.id, reabierta.dao().sesionActual()?.id)
        assertEquals("Ana Nueva", reabierta.dao().sesionActual()?.nombre)
        assertEquals(1, reabierta.tiendaDao().leerCarrito(usuario.id).single().cantidad)
    }
}
