package com.example.aleyleo_final.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aleyleo_final.model.AppRepository
import com.example.aleyleo_final.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class LoginViewModel(private val repository: AppRepository) : ViewModel() {
    var servidor by mutableStateOf(repository.servidor)
        private set
    var versionSesion by mutableStateOf(0)
        private set
    private var observacion: Job? = null
    var mail by mutableStateOf("")
    var pass by mutableStateOf("")
    var nombre by mutableStateOf("")
    var confirmacion by mutableStateOf("")
    var mensaje by mutableStateOf<String?>(null)
        private set
    var ocupado by mutableStateOf(false)
        private set
    var cargandoSesion by mutableStateOf(true)
        private set
    var usuario by mutableStateOf<Usuario?>(null)
        private set
    var errorSesion by mutableStateOf(false)
        private set

    init { cargarSesion() }

    fun cargarSesion() {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            cargandoSesion = true
            errorSesion = false
            try {
                repository.sesion.collect {
                    if (usuario?.id != it?.id) versionSesion++
                    usuario = it
                    cargandoSesion = false
                }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                errorSesion = true
                cargandoSesion = false
            }
        }
    }
    private fun ejecutar(accion: suspend () -> Unit) {
        if (ocupado) return
        ocupado = true
        mensaje = null
        viewModelScope.launch {
            try { accion()
            } catch (e: CancellationException) { throw e
            } catch (e: IllegalArgumentException) { mensaje = e.message
            } catch (e: Exception) { mensaje = "No se pudo completar la operación con el servidor. Inténtalo nuevamente."
            } finally { ocupado = false }
        }
    }
    fun login() = ejecutar {
        repository.ingresar(mail, pass)
        pass = ""
    }
    fun registrar(alTerminar: () -> Unit) = ejecutar {
        repository.registrar(nombre, mail, pass, confirmacion)
        pass = ""
        confirmacion = ""
        nombre = ""
        alTerminar()
        mensaje = "Cuenta creada. Ya puedes iniciar sesión."
    }
    fun cerrarSesion() = ejecutar {
        repository.cerrarSesion()
        limpiarFormulario()
    }
    fun guardarNombre(nombre: String) = ejecutar {
        val id = usuario?.id ?: return@ejecutar
        repository.actualizarNombre(id, nombre)
        mensaje = "Perfil actualizado."
    }
    fun limpiarFormulario() {
        pass = ""
        confirmacion = ""
        nombre = ""
        mensaje = null
    }
    fun limpiarMensaje() { mensaje = null }
    fun configurarServidor(url: String) = ejecutar {
        repository.configurarServidor(url)
        servidor = repository.servidor
        cargarSesion()
        repository.probarServidor()
        mensaje = "Conexión con Python comprobada. Ya puedes iniciar sesión."
    }
}
