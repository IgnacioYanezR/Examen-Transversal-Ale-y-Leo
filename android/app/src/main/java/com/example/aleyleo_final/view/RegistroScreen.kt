package com.example.aleyleo_final.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.aleyleo_final.viewmodel.LoginViewModel

@Composable
fun RegistroScreen(vm: LoginViewModel, volver: () -> Unit) {
    val regresar = { if (!vm.ocupado) { vm.limpiarFormulario(); volver() } }
    BackHandler { regresar() }
    Pagina("Crear cuenta", regresar) {
        OutlinedTextField(value = vm.nombre, onValueChange = { vm.nombre = it },
            label = { Text("Nombre") }, singleLine = true, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vm.mail, onValueChange = { vm.mail = it },
            label = { Text("Correo Electrónico") }, singleLine = true, enabled = !vm.ocupado,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vm.pass, onValueChange = { vm.pass = it },
            label = { Text("Contraseña") }, singleLine = true, enabled = !vm.ocupado,
            supportingText = { Text("Entre 8 y 128 caracteres") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vm.confirmacion, onValueChange = { vm.confirmacion = it },
            label = { Text("Confirmar contraseña") }, singleLine = true, enabled = !vm.ocupado,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.registrar(volver) }, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) {
            Text(if (vm.ocupado) "Creando cuenta…" else "Registrarme")
        }
        Mensaje(vm.mensaje)
    }
}
