package com.example.aleyleo_final.model

import com.example.aleyleo_final.network.ApiException
import com.example.aleyleo_final.network.BackendClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import org.json.JSONObject

class AppRepository(private val api: BackendClient) {
    private val usuario = MutableStateFlow<Usuario?>(null)
    private val historial = MutableStateFlow<List<LecturaQr>>(emptyList())
    val servidor get() = api.servidor

    @OptIn(ExperimentalCoroutinesApi::class)
    val sesion: Flow<Usuario?> = api.token.flatMapLatest { token -> flow {
        if (token == null) { usuario.value = null; historial.value = emptyList() }
        else try { usuario.value = leerUsuario(api.request("GET", "/usuarios/me").getJSONObject("usuario")) }
        catch (e: ApiException) { if (e.status == 401) usuario.value = null else throw e }
        emitAll(usuario)
    } }

    fun configurarServidor(url: String) { api.configurar(url); usuario.value = null; historial.value = emptyList() }
    suspend fun probarServidor() { require(api.request("GET", "/health", auth = false).getString("status") == "ok") { "El servidor no está disponible." } }
    private fun leerUsuario(o: JSONObject) = Usuario(id = o.getLong("id"), nombre = o.getString("nombre"),
        mail = o.getString("mail"), passwordHash = "", salt = "", esAdmin = o.getBoolean("esAdmin"))

    suspend fun registrar(nombre: String, mail: String, pass: String, confirmacion: String) {
        Validaciones.registro(nombre, mail, pass, confirmacion)?.let { throw IllegalArgumentException(it) }
        api.request("POST", "/auth/registro", JSONObject().put("nombre", nombre.trim())
            .put("mail", Validaciones.normalizarMail(mail)).put("password", pass), auth = false)
    }
    suspend fun ingresar(mail: String, pass: String) {
        Validaciones.mail(Validaciones.normalizarMail(mail))?.let { throw IllegalArgumentException(it) }
        val result = api.request("POST", "/auth/login", JSONObject().put("mail", Validaciones.normalizarMail(mail)).put("password", pass), auth = false)
        usuario.value = leerUsuario(result.getJSONObject("usuario"))
        api.guardarToken(result.getString("token"))
    }
    suspend fun cerrarSesion() {
        try { api.request("POST", "/auth/logout") }
        finally { api.guardarToken(null); usuario.value = null; historial.value = emptyList() }
    }
    suspend fun actualizarNombre(usuarioId: Long, nombre: String) {
        require(usuario.value?.id == usuarioId) { "Inicia sesión para continuar." }
        Validaciones.nombre(nombre)?.let { throw IllegalArgumentException(it) }
        usuario.value = leerUsuario(api.request("PUT", "/usuarios/me", JSONObject().put("nombre", nombre.trim())).getJSONObject("usuario"))
    }
    private fun lectura(o: JSONObject) = LecturaQr(o.getLong("id"), o.getLong("usuario_id"), o.getString("contenido"), o.getLong("creado_en") * 1000)
    suspend fun guardarLectura(usuarioId: Long, contenido: String): Long {
        require(usuario.value?.id == usuarioId) { "Inicia sesión para continuar." }
        require(contenido.isNotBlank() && contenido.length <= 4096) { "El QR debe contener texto de hasta 4096 caracteres." }
        val item = lectura(api.request("POST", "/lecturas", JSONObject().put("contenido", contenido)).getJSONObject("lectura"))
        historial.value = listOf(item) + historial.value.filterNot { it.id == item.id }
        return item.id
    }
    fun lecturas(usuarioId: Long): Flow<List<LecturaQr>> = flow {
        require(usuario.value?.id == usuarioId) { "Inicia sesión para continuar." }
        val todas = mutableListOf<LecturaQr>()
        do {
            val result = api.request("GET", "/lecturas?limit=100&offset=${todas.size}")
            val rows = result.getJSONArray("lecturas")
            for (i in 0 until rows.length()) todas.add(lectura(rows.getJSONObject(i)))
        } while (rows.length() == 100)
        historial.value = todas
        emitAll(historial.map { lista -> lista.filter { it.usuarioId == usuarioId } })
    }
    suspend fun borrarLectura(id: Long, usuarioId: Long) {
        require(usuario.value?.id == usuarioId) { "Inicia sesión para continuar." }
        api.request("DELETE", "/lecturas/$id")
        historial.value = historial.value.filterNot { it.id == id }
    }
}
