package com.example.aleyleo_final.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.aleyleo_final.viewmodel.LoginViewModel

@Composable
fun ConfigurarServidor(vm: LoginViewModel) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    var direccion by rememberSaveable(vm.servidor) { mutableStateOf(vm.servidor) }
    Text("Servidor: ${vm.servidor}", style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = { direccion = vm.servidor; abierto = true }, enabled = !vm.ocupado) { Text("Configurar servidor") }
    if (abierto) AlertDialog(onDismissRequest = { abierto = false }, title = { Text("Conexión con Python") },
        text = { Column {
            Text("En un teléfono usa la IP del computador en la misma red, por ejemplo http://192.168.1.20:5000. En el emulador usa http://10.0.2.2:5000.")
            OutlinedTextField(direccion, { direccion = it }, label = { Text("Dirección del servidor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        } },
        confirmButton = { TextButton(onClick = { vm.configurarServidor(direccion); abierto = false }) { Text("Guardar y comprobar") } },
        dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } })
}
