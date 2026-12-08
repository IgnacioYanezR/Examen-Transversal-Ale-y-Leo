package com.example.aleyleo_final.model

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// Se guarda un hash con sal, nunca la contraseña en texto plano.
object PasswordHasher {
    private const val ITERACIONES = 210_000
    fun nuevaSal(): String = Base64.getEncoder().encodeToString(
        ByteArray(16).also { SecureRandom().nextBytes(it) }
    )
    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERACIONES, 256)
        return try {
            Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
        } finally { spec.clearPassword() }
    }
    fun verificar(password: String, usuario: Usuario): Boolean = MessageDigest.isEqual(
        Base64.getDecoder().decode(hash(password, usuario.salt)),
        Base64.getDecoder().decode(usuario.passwordHash)
    )
}
