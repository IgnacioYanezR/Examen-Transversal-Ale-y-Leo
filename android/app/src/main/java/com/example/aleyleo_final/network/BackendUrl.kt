package com.example.aleyleo_final.network

import java.net.URI

object BackendUrl {
    fun normalizar(valor: String): String {
        val uri = try { URI(valor.trim()) } catch (_: Exception) { throw IllegalArgumentException("Ingresa una dirección válida del servidor.") }
        val host = uri.host?.lowercase() ?: throw IllegalArgumentException("Falta el nombre o IP del servidor.")
        require(uri.scheme in listOf("http", "https") && uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Usa una dirección http:// o https:// sin usuario, consulta ni fragmento."
        }
        require(uri.path.orEmpty().trimEnd('/') in listOf("", "/api")) { "Ingresa la dirección principal del servidor, sin otras rutas." }
        require(uri.port == -1 || uri.port in 1..65535) { "El puerto no es válido." }
        val parts = host.split('.').map { it.toIntOrNull() }
        val privateIp = parts.size == 4 && parts.all { it != null && it in 0..255 } &&
            (parts[0] == 10 || parts[0] == 127 || (parts[0] == 192 && parts[1] == 168) ||
                (parts[0] == 172 && parts[1]!! in 16..31))
        require(uri.scheme == "https" || host == "localhost" || privateIp) { "Para un servidor público utiliza HTTPS. HTTP se admite en la red local de demostración." }
        return URI(uri.scheme, null, host, uri.port, null, null, null).toString()
    }
}
