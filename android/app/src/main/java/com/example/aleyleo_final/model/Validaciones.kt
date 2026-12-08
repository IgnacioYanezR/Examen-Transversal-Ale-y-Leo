package com.example.aleyleo_final.model

import java.util.Locale

object Validaciones {
    fun normalizarMail(mail: String) = mail.trim().lowercase(Locale.ROOT)
    fun nombre(nombre: String): String? =
        if (nombre.trim().length !in 2..80) "El nombre debe tener entre 2 y 80 caracteres." else null
    fun mail(mail: String): String? =
        if (mail.length > 254 || !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(mail))
            "Ingresa un correo electrónico válido." else null
    fun password(pass: String): String? =
        if (pass.length !in 8..128 || pass.isBlank()) "La contraseña debe tener entre 8 y 128 caracteres." else null
    fun registro(nombre: String, mail: String, pass: String, confirmacion: String): String? =
        nombre(nombre) ?: mail(normalizarMail(mail)) ?: password(pass) ?:
        if (pass != confirmacion) "Las contraseñas no coinciden." else null
}
