package com.example.aleyleo_final.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class QrViewModel(private val guardarLectura: suspend (String) -> Unit) : ViewModel() {
    var contenido by mutableStateOf<String?>(null)
        private set
    var mensaje by mutableStateOf("Pulsa Escanear QR para abrir el lector.")
        private set
    var ocupado by mutableStateOf(false)
        private set
    var guardado by mutableStateOf(false)
        private set
    fun iniciar(): Boolean {
        if (ocupado) return false
        ocupado = true
        contenido = null
        guardado = false
        mensaje = "Abriendo el lector…"
        return true
    }
    fun cancelar() {
        ocupado = false
        mensaje = "Lectura cancelada. Puedes volver a intentarlo."
    }
    fun error() {
        ocupado = false
        mensaje = "No se pudo abrir la cámara. Revisa el permiso y que no esté siendo utilizada por otra aplicación."
    }
    fun resultado(valor: String?) {
        if (valor.isNullOrBlank() || valor.length > 4096) {
            ocupado = false
            mensaje = "El QR no contiene texto válido o supera los 4096 caracteres."
            return
        }
        contenido = valor
        guardar()
    }
    // Solo abandonar el lector después de guardar: un fallo debe permitir reintentar.
    fun consumirRuta(): String? {
        if (ocupado || !guardado) return null
        val ruta = contenido?.let(EnlacesQr::ruta) ?: return null
        contenido = null
        return ruta
    }
    fun guardar() {
        val texto = contenido ?: return
        if (guardado) return
        ocupado = true
        viewModelScope.launch {
            try {
                guardarLectura(texto)
                guardado = true
                mensaje = "Lectura guardada en tu historial del servidor."
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { mensaje = "Se leyó el QR, pero no se pudo guardar. Puedes reintentar."
            } finally { ocupado = false }
        }
    }
}
