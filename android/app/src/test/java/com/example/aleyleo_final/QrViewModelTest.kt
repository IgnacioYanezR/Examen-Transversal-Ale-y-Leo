package com.example.aleyleo_final

import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import com.example.aleyleo_final.viewmodel.QrViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QrViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun preparar() { Dispatchers.setMain(dispatcher) }
    @After fun limpiar() { Dispatchers.resetMain() }

    @Test fun falloAlGuardarConservaContenidoYPermiteReintentarAntesDeNavegar() = runTest(dispatcher) {
        var fallar = true
        val guardados = mutableListOf<String>()
        val vm = QrViewModel { texto ->
            if (fallar) throw IllegalStateException("Disco no disponible")
            guardados.add(texto)
        }
        assertTrue(vm.iniciar())
        vm.resultado(EnlacesQr.CATALOGO)
        assertNull(vm.consumirRuta())
        advanceUntilIdle()
        assertFalse(vm.ocupado)
        assertFalse(vm.guardado)
        assertEquals(EnlacesQr.CATALOGO, vm.contenido)
        assertNull(vm.consumirRuta())
        fallar = false
        vm.guardar()
        advanceUntilIdle()
        assertEquals(listOf(EnlacesQr.CATALOGO), guardados)
        assertTrue(vm.guardado)
        assertEquals("tienda", vm.consumirRuta())
        assertNull(vm.contenido)
        assertNull(vm.consumirRuta())
    }

    @Test fun qrAjenoSeConservaComoTextoSinNavegar() = runTest(dispatcher) {
        val guardados = mutableListOf<String>()
        val vm = QrViewModel { guardados.add(it); Unit }
        vm.iniciar()
        vm.resultado("https://example.com")
        advanceUntilIdle()
        assertTrue(vm.guardado)
        assertNull(vm.consumirRuta())
        assertEquals("https://example.com", vm.contenido)
        assertEquals(1, guardados.size)
        vm.guardar()
        advanceUntilIdle()
        assertEquals(1, guardados.size)
    }

    @Test fun rechazaTextoVacioYExcesivoSinPersistir() = runTest(dispatcher) {
        var guardados = 0
        val vm = QrViewModel { guardados++ }
        for (valor in listOf(null, "", " ", "x".repeat(4097))) {
            vm.iniciar()
            vm.resultado(valor)
            advanceUntilIdle()
            assertFalse(vm.ocupado)
            assertFalse(vm.guardado)
        }
        assertEquals(0, guardados)
    }
}
