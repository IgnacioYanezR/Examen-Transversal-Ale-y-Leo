package com.example.aleyleo_final

import com.example.aleyleo_final.network.BackendUrl
import org.junit.Assert.*
import org.junit.Test

class BackendUrlTest {
    @Test fun aceptaEmuladorRedLocalYHttps() {
        assertEquals("http://10.0.2.2:5000", BackendUrl.normalizar(" http://10.0.2.2:5000/api/ "))
        assertEquals("http://192.168.1.20:5000", BackendUrl.normalizar("http://192.168.1.20:5000/"))
        assertEquals("https://api.example.com", BackendUrl.normalizar("https://api.example.com"))
    }
    @Test fun rechazaDireccionesInsegurasOAmbiguas() {
        for (value in listOf("example.com", "http://api.example.com", "ftp://192.168.1.1", "http://user:pass@192.168.1.1",
            "http://192.168.1.1/productos", "http://192.168.1.1?x=1", "http://192.168.1.1:99999", "http://172.32.1.1")) {
            var rejected = false
            try { BackendUrl.normalizar(value) } catch (_: IllegalArgumentException) { rejected = true }
            assertTrue(value, rejected)
        }
    }
}
