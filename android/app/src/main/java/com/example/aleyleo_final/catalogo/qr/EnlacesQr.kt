package com.example.aleyleo_final.catalogo.qr

object EnlacesQr {
    const val CATALOGO = "aleyleo://catalogo"
    private val solicitud = Regex("aleyleo://solicitud/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})")
    fun solicitud(token: String): String {
        val enlace = "aleyleo://solicitud/$token"
        require(solicitud.matches(enlace))
        return enlace
    }
    fun ruta(texto: String): String? {
        val valor = texto.trim()
        if (valor == CATALOGO) return "tienda"
        return solicitud.matchEntire(valor)?.groupValues?.get(1)?.let { "solicitud/$it" }
    }
}
