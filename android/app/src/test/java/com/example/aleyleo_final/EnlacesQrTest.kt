package com.example.aleyleo_final

import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import org.junit.Assert.*
import org.junit.Test

class EnlacesQrTest {
    private val token = "12345678-1234-1234-1234-123456789abc"

    @Test fun reconoceCatalogoYSolicitud() {
        assertEquals("tienda", EnlacesQr.ruta(EnlacesQr.CATALOGO))
        assertEquals("solicitud/$token", EnlacesQr.ruta(EnlacesQr.solicitud(token)))
    }

    @Test fun rechazaDestinosAjenosYEnlacesAlterados() {
        val invalidos = listOf("https://example.com", "aleyleo://producto/ART-001",
            "aleyleo://catalogo?admin=true", "aleyleo://catalogo/otra",
            "aleyleo://solicitud/../perfil", "aleyleo://solicitud/$token?admin=true",
            "aleyleo://solicitud/$token/otra", "aleyleo://solicitud/no-es-un-uuid")
        invalidos.forEach { assertNull(it, EnlacesQr.ruta(it)) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun noGeneraEnlaceConTokenInvalido() { EnlacesQr.solicitud("../perfil") }
}
