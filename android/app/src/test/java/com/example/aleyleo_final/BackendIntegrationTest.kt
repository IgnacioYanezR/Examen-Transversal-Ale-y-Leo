package com.example.aleyleo_final

import com.example.aleyleo_final.catalogo.data.ProductoEntity
import com.example.aleyleo_final.catalogo.data.TiendaRepository
import com.example.aleyleo_final.model.AppRepository
import com.example.aleyleo_final.network.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.UUID

class BackendIntegrationTest {
    private class Memoria : BackendPreferences {
        val datos = mutableMapOf<String, String>()
        override fun get(key: String, default: String?) = datos[key] ?: default
        override fun put(key: String, value: String?) { if (value == null) datos.remove(key) else datos[key] = value }
    }

    @Test fun repositoriosKotlinContraPythonPorHttpReal() = runBlocking {
        val url = System.getenv("ALEYLEO_TEST_URL")
        assumeTrue("Requiere un backend temporal y ALEYLEO_TEST_URL", !url.isNullOrBlank())
        val api = BackendClient(Memoria()).apply { configurar(url!!) }
        val cuentas = AppRepository(api)
        cuentas.probarServidor()
        val correo = "test-${UUID.randomUUID()}@example.com"
        cuentas.registrar("Ana Prueba", correo, "Password123", "Password123")
        cuentas.ingresar(correo, "Password123")
        val usuario = requireNotNull(cuentas.sesion.first())
        assertFalse(usuario.esAdmin)
        cuentas.actualizarNombre(usuario.id, "Ana Editada")
        assertEquals("Ana Editada", cuentas.sesion.first()?.nombre)
        val idLectura = cuentas.guardarLectura(usuario.id, "aleyleo://catalogo")
        assertTrue(cuentas.lecturas(usuario.id).first().any { it.id == idLectura })
        cuentas.borrarLectura(idLectura, usuario.id)
        assertFalse(cuentas.lecturas(usuario.id).first().any { it.id == idLectura })

        val apiAdmin = BackendClient(Memoria()).apply { configurar(url!!) }
        val cuentaAdmin = AppRepository(apiAdmin)
        cuentaAdmin.ingresar("admin@example.invalid", "AleLeoSoloDemo2026")
        val admin = requireNotNull(cuentaAdmin.sesion.first())
        assertTrue(admin.esAdmin)
        val adminTienda = TiendaRepository(apiAdmin)
        val codigo = "JVM-" + UUID.randomUUID().toString().take(8).uppercase()
        val producto = ProductoEntity(codigo, "Prueba Kotlin", "Prueba", "Integración con Python", 1234, "Jarrón", 2)
        adminTienda.guardarProducto(admin.id, producto, true)
        val tienda = TiendaRepository(api)
        assertTrue(tienda.productos().first().any { it.codigo == codigo })
        var rechazado = false
        try { tienda.eliminarProducto(usuario.id, codigo) } catch (e: ApiException) { rechazado = e.status == 403 }
        assertTrue(rechazado)
        tienda.alternarFavorito(usuario.id, codigo)
        assertTrue(tienda.favoritos(usuario.id).first().any { it.codigo == codigo })
        tienda.cambiarCantidad(usuario.id, codigo, 1)
        assertEquals(1, tienda.carrito(usuario.id).first().single { it.codigo == codigo }.cantidad)
        val idPedido = tienda.comprar(usuario.id, "Ana", "Calle Prueba 123")
        assertTrue(tienda.carrito(usuario.id).first().isEmpty())
        val pedido = tienda.pedidos(usuario.id).first().single { it.pedido.id == idPedido }
        assertEquals(1234L, pedido.pedido.total)
        val segundo = BackendClient(Memoria()).apply { configurar(url!!) }
        val segundaCuenta = AppRepository(segundo)
        segundaCuenta.ingresar(correo, "Password123")
        assertEquals(usuario.id, segundaCuenta.sesion.first()?.id)
        assertEquals(pedido, TiendaRepository(segundo).abrirSolicitud(usuario.id, pedido.pedido.token))
        adminTienda.eliminarProducto(admin.id, codigo)
        assertEquals(pedido, tienda.abrirSolicitud(usuario.id, pedido.pedido.token))
        cuentas.cerrarSesion()
        assertNull(cuentas.sesion.first())
        api.guardarToken("token-invalido")
        try { api.request("GET", "/usuarios/me"); fail("Debía rechazar la sesión") }
        catch (e: ApiException) { assertEquals(401, e.status) }
        assertNull(api.token.value)
    }
}
