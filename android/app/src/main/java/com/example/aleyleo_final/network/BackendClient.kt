package com.example.aleyleo_final.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ApiException(val status: Int, message: String) : IllegalArgumentException(message)

interface BackendPreferences {
    fun get(key: String, default: String? = null): String?
    fun put(key: String, value: String?)
}

private class AndroidBackendPreferences(context: Context) : BackendPreferences {
    private val prefs = context.applicationContext.getSharedPreferences("backend", Context.MODE_PRIVATE)
    override fun get(key: String, default: String?) = prefs.getString(key, default)
    override fun put(key: String, value: String?) { prefs.edit().putString(key, value).commit() }
}

class BackendClient(private val prefs: BackendPreferences) {
    constructor(context: Context) : this(AndroidBackendPreferences(context))
    val token = MutableStateFlow(prefs.get("token"))
    val servidor: String get() = prefs.get("servidor", "http://10.0.2.2:5000")!!

    fun configurar(valor: String) {
        val normalizado = BackendUrl.normalizar(valor)
        prefs.put("servidor", normalizado)
        prefs.put("token", null)
        prefs.put("pedidoPendiente", null)
        token.value = null
    }
    fun guardarToken(valor: String?) {
        prefs.put("token", valor)
        token.value = valor
    }
    fun pedidoPendiente(): String? = prefs.get("pedidoPendiente")
    fun guardarPedidoPendiente(valor: String?) { prefs.put("pedidoPendiente", valor) }

    suspend fun request(method: String, path: String, data: JSONObject? = null, auth: Boolean = true): JSONObject = withContext(Dispatchers.IO) {
        val currentToken = token.value
        if (auth && currentToken == null) throw ApiException(401, "Inicia sesión para continuar.")
        val connection = URL("${servidor}/api$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 8000
            connection.readTimeout = 12000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            if (auth) connection.setRequestProperty("Authorization", "Bearer $currentToken")
            if (data != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(data.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = try { if (raw.isBlank()) JSONObject() else JSONObject(raw) }
                catch (_: Exception) { throw ApiException(status, "El servidor no devolvió una respuesta válida de Ale y Leo.") }
            if (status !in 200..299) {
                if (status == 401 && auth && token.value == currentToken) guardarToken(null)
                throw ApiException(status, response.optJSONObject("error")?.optString("mensaje")?.takeIf { it.isNotBlank() }
                    ?: "El servidor respondió con error $status.")
            }
            response
        } catch (e: IOException) {
            throw IllegalArgumentException("No se pudo conectar con el servidor. Comprueba que Python esté iniciado, la dirección y la red.", e)
        } finally { connection.disconnect() }
    }
}
