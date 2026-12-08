package com.example.aleyleo_final

import com.example.aleyleo_final.model.Validaciones
import org.junit.Assert.*
import org.junit.Test

class ValidacionesTest {
    @Test fun registroValidoNormalizaCorreo() {
        assertEquals("ana@example.com", Validaciones.normalizarMail(" ANA@EXAMPLE.COM "))
        assertNull(Validaciones.registro("Ana", " ANA@EXAMPLE.COM ", "Password123", "Password123"))
    }
    @Test fun rechazaRegistroInvalido() {
        assertNotNull(Validaciones.registro(" ", "ana@example.com", "Password123", "Password123"))
        assertNotNull(Validaciones.registro("Ana", "sin-correo", "Password123", "Password123"))
        assertNotNull(Validaciones.registro("Ana", "ana@example.com", "123", "123"))
        assertNotNull(Validaciones.registro("Ana", "ana@example.com", "Password123", "diferente"))
    }
    @Test fun limitesDeNombreYContrasena() {
        assertNull(Validaciones.nombre("ab"))
        assertNull(Validaciones.nombre("a".repeat(80)))
        assertNotNull(Validaciones.nombre("a".repeat(81)))
        assertNull(Validaciones.password("a".repeat(8)))
        assertNull(Validaciones.password("a".repeat(128)))
        assertNotNull(Validaciones.password("a".repeat(129)))
        assertNotNull(Validaciones.password(" ".repeat(8)))
    }
}
