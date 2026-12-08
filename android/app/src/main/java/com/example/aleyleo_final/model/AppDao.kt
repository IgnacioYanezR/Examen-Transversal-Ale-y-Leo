package com.example.aleyleo_final.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT usuarios.* FROM usuarios INNER JOIN sesion ON usuarios.id = sesion.usuarioId WHERE sesion.id = 1")
    suspend fun sesionActual(): Usuario?
    @Insert suspend fun crearUsuario(usuario: Usuario): Long
    @Query("SELECT * FROM usuarios WHERE mail = :mail LIMIT 1")
    suspend fun buscarUsuario(mail: String): Usuario?
    @Query("SELECT usuarios.* FROM usuarios INNER JOIN sesion ON usuarios.id = sesion.usuarioId WHERE sesion.id = 1")
    fun observarSesion(): Flow<Usuario?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun guardarSesion(sesion: Sesion)
    @Query("DELETE FROM sesion") suspend fun cerrarSesion()
    @Query("UPDATE usuarios SET nombre = :nombre WHERE id = :id")
    suspend fun actualizarNombre(id: Long, nombre: String)
    @Insert suspend fun guardarLectura(lectura: LecturaQr): Long
    @Query("SELECT * FROM lecturas WHERE usuarioId = :usuarioId ORDER BY fecha DESC, id DESC")
    fun observarLecturas(usuarioId: Long): Flow<List<LecturaQr>>
    @Query("SELECT * FROM lecturas WHERE id = :id AND usuarioId = :usuarioId")
    fun observarLectura(id: Long, usuarioId: Long): Flow<LecturaQr?>
    @Query("DELETE FROM lecturas WHERE id = :id AND usuarioId = :usuarioId")
    suspend fun borrarLectura(id: Long, usuarioId: Long)
}
