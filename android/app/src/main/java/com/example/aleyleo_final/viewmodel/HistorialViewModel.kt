package com.example.aleyleo_final.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aleyleo_final.model.AppRepository
import com.example.aleyleo_final.model.LecturaQr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class HistorialViewModel(private val repository: AppRepository, private val usuarioId: Long) : ViewModel() {
    var lecturas by mutableStateOf<List<LecturaQr>>(emptyList())
        private set
    var cargando by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var borrando by mutableStateOf(false)
        private set
    private var observacion: Job? = null
    init { cargar() }
    fun cargar() {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            cargando = true
            error = null
            try {
                repository.lecturas(usuarioId).collect { lecturas = it; cargando = false }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { error = "No se pudo cargar el historial."; cargando = false }
        }
    }
    fun borrar(id: Long, alTerminar: () -> Unit) {
        if (borrando) return
        borrando = true
        viewModelScope.launch {
            try {
                repository.borrarLectura(id, usuarioId)
                alTerminar()
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { error = "No se pudo eliminar la lectura."
            } finally { borrando = false }
        }
    }
}
