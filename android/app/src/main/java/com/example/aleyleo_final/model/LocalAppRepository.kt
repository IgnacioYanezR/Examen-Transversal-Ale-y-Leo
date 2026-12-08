package com.example.aleyleo_final.model

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAppRepository(private val dao: AppDao) {
    val sesion = dao.observarSesion()

    suspend fun registrar(nombre: String, mail: String, pass: String, confirmacion: String) = withContext(Dispatchers.IO) {
        Validaciones.registro(nombre, mail, pass, confirmacion)?.let { throw IllegalArgumentException(it) }
        val correo = Validaciones.normalizarMail(mail)
        require(!correo.endsWith("@aleyleo.local")) { "Este dominio está reservado para administración." }
        require(dao.buscarUsuario(correo) == null) { "Ya existe una cuenta con ese correo." }
        val salt = PasswordHasher.nuevaSal()
        try {
            dao.crearUsuario(Usuario(nombre = nombre.trim(), mail = correo,
                passwordHash = PasswordHasher.hash(pass, salt), salt = salt))
        } catch (e: SQLiteConstraintException) {
            throw IllegalArgumentException("Ya existe una cuenta con ese correo.")
        }
    }

    suspend fun ingresar(mail: String, pass: String) = withContext(Dispatchers.IO) {
        val correo = Validaciones.normalizarMail(mail)
        Validaciones.mail(correo)?.let { throw IllegalArgumentException(it) }
        require(pass.isNotEmpty() && pass.length <= 128) { "Ingresa tu contraseña (máximo 128 caracteres)." }
        val usuario = dao.buscarUsuario(correo)
        require(usuario != null && PasswordHasher.verificar(pass, usuario)) { "Credenciales inválidas." }
        dao.guardarSesion(Sesion(usuarioId = usuario.id))
    }

    suspend fun cerrarSesion() = dao.cerrarSesion()
    suspend fun actualizarNombre(usuarioId: Long, nombre: String) {
        Validaciones.nombre(nombre)?.let { throw IllegalArgumentException(it) }
        dao.actualizarNombre(usuarioId, nombre.trim())
    }
    suspend fun guardarLectura(usuarioId: Long, contenido: String): Long {
        require(contenido.isNotBlank() && contenido.length <= 4096) { "El QR debe contener texto de hasta 4096 caracteres." }
        return dao.guardarLectura(LecturaQr(usuarioId = usuarioId, contenido = contenido))
    }
    fun lecturas(usuarioId: Long) = dao.observarLecturas(usuarioId)
    fun lectura(id: Long, usuarioId: Long) = dao.observarLectura(id, usuarioId)
    suspend fun borrarLectura(id: Long, usuarioId: Long) = dao.borrarLectura(id, usuarioId)
}
