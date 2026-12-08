package com.example.aleyleo_final.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.aleyleo_final.viewmodel.LoginViewModel

@Composable
fun PerfilScreen(vm: LoginViewModel, volver: () -> Unit) {
    val usuario = vm.usuario ?: return
    var nombre by rememberSaveable(usuario.id, usuario.nombre) { mutableStateOf(usuario.nombre) }
    Pagina("Mi perfil", volver) {
        Text(usuario.mail)
        Text(if (usuario.esAdmin) "Rol: Administrador" else "Rol: Cliente · Catálogo de solo lectura")
        OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") },
            singleLine = true, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.guardarNombre(nombre) }, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) { Text("Guardar perfil") }
        Mensaje(vm.mensaje)
        OutlinedButton(onClick = vm::cerrarSesion, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
    }
}
