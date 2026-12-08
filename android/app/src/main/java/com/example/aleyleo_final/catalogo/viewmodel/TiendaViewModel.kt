package com.example.aleyleo_final.catalogo.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aleyleo_final.catalogo.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class TiendaViewModel(private val repo: TiendaRepository, private val usuarioId: Long, val esAdmin: Boolean = false) : ViewModel() {
    var entidades by mutableStateOf(emptyList<ProductoEntity>())
        private set
    val productos get() = entidades.map { it.artesania() }
    var edicionGuardada by mutableStateOf(0)
        private set
    var solicitud by mutableStateOf<PedidoCompleto?>(null)
        private set
    var cargandoSolicitud by mutableStateOf(false)
        private set
    var errorSolicitud by mutableStateOf<String?>(null)
        private set
    var favoritos by mutableStateOf(setOf<String>())
        private set
    var carrito by mutableStateOf(emptyList<ItemCarrito>())
        private set
    var pedidos by mutableStateOf(emptyList<PedidoCompleto>())
        private set
    var ocupado by mutableStateOf(false)
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set
    var pedidoCreado by mutableStateOf<Long?>(null)
        private set

    private val observaciones = mutableListOf<Job>()
    init { observar() }
    private fun observar() {
        observaciones.forEach { it.cancel() }
        observaciones.clear()
        observaciones += viewModelScope.launch { repo.productos().catch { mensaje = "No se pudo cargar el catálogo. Pulsa Actualizar desde el servidor." }.collect { entidades = it } }
        observaciones += viewModelScope.launch { repo.favoritos(usuarioId).catch { mensaje = "No se pudieron cargar los favoritos. Pulsa Actualizar desde el servidor." }.collect { favoritos = it.map { f -> f.codigo }.toSet() } }
        observaciones += viewModelScope.launch { repo.carrito(usuarioId).catch { mensaje = "No se pudo cargar el carrito. Pulsa Actualizar desde el servidor." }.collect { carrito = it } }
        observaciones += viewModelScope.launch { repo.pedidos(usuarioId).catch { mensaje = "No se pudieron cargar los pedidos. Pulsa Actualizar desde el servidor." }.collect { pedidos = it } }
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (ocupado) return
        ocupado = true
        mensaje = null
        viewModelScope.launch {
            try { accion() }
            catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { mensaje = e.message }
            catch (_: Exception) { mensaje = "No se pudo guardar el cambio. Inténtalo nuevamente." }
            finally { ocupado = false }
        }
    }
    fun favorito(codigo: String) = ejecutar { repo.alternarFavorito(usuarioId, codigo) }
    fun cantidad(codigo: String, cambio: Int) = ejecutar {
        repo.cambiarCantidad(usuarioId, codigo, cambio)
        if (cambio > 0) mensaje = "Artesanía agregada al carrito."
    }
    fun quitar(codigo: String) = ejecutar { repo.quitar(usuarioId, codigo) }
    fun comprar(nombre: String, direccion: String) = ejecutar { pedidoCreado = repo.comprar(usuarioId, nombre, direccion) }
    fun cerrarConfirmacion() { pedidoCreado = null }
    fun limpiarMensaje() { mensaje = null }
    fun actualizar() = ejecutar { repo.actualizar(); observar(); mensaje = "Datos actualizados desde el servidor." }
    fun guardarProducto(producto: ProductoEntity, nuevo: Boolean) = ejecutar {
        repo.guardarProducto(usuarioId, producto, nuevo)
        edicionGuardada++
        mensaje = "Producto guardado."
    }
    fun eliminarProducto(codigo: String) = ejecutar {
        repo.eliminarProducto(usuarioId, codigo)
        mensaje = "Producto eliminado. Las solicitudes anteriores se conservaron."
    }
    fun abrirSolicitud(token: String) {
        solicitud = null
        errorSolicitud = null
        cargandoSolicitud = true
        viewModelScope.launch {
            try { solicitud = repo.abrirSolicitud(usuarioId, token) }
            catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { errorSolicitud = e.message }
            catch (_: Exception) { errorSolicitud = "No se pudo cargar la solicitud. Intenta nuevamente." }
            finally { cargandoSolicitud = false }
        }
    }
}
