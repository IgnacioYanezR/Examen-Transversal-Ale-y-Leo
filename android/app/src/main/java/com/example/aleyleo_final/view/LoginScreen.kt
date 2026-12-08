package com.example.aleyleo_final.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.aleyleo_final.viewmodel.LoginViewModel

@Composable
fun LoginScreen(loginViewModel: LoginViewModel, abrirRegistro: () -> Unit) {
    Pagina("Iniciar Sesión", centrada = true) {
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = loginViewModel.mail, onValueChange = { loginViewModel.mail = it },
            label = { Text("Correo Electrónico") }, singleLine = true, enabled = !loginViewModel.ocupado,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = loginViewModel.pass, onValueChange = { loginViewModel.pass = it },
            label = { Text("Contraseña") }, singleLine = true, enabled = !loginViewModel.ocupado,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        Button(onClick = loginViewModel::login, enabled = !loginViewModel.ocupado,
            modifier = Modifier.padding(top = 32.dp).fillMaxWidth()) { Text(if (loginViewModel.ocupado) "Ingresando…" else "Ingresar") }
        Mensaje(loginViewModel.mensaje)
        ConfigurarServidor(loginViewModel)
        TextButton(onClick = abrirRegistro, enabled = !loginViewModel.ocupado) { Text("Crear una cuenta") }
        Text("Inicia sesión para ver el catálogo. Si aún no tienes cuenta, puedes crear una cuenta de cliente.",
            style = MaterialTheme.typography.bodySmall)
        Text("Acceso administrador: ingresa con el correo y la contraseña de administración. Al entrar verás Administrar productos.",
            style = MaterialTheme.typography.bodySmall)
    }
}
