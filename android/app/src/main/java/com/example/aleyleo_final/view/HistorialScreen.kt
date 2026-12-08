package com.example.aleyleo_final.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.selection.SelectionContainer
import com.example.aleyleo_final.viewmodel.HistorialViewModel

@Composable
fun HistorialScreen(vm: HistorialViewModel, volver: () -> Unit, abrirDetalle: (Long) -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = volver) { Text("Volver") }
            Text("Historial", style = MaterialTheme.typography.headlineLarge)
            if (vm.cargando) CircularProgressIndicator()
            if (vm.error != null) {
                Mensaje(vm.error)
                TextButton(onClick = vm::cargar) { Text("Reintentar") }
            }
            if (!vm.cargando && vm.error == null && vm.lecturas.isEmpty()) Text("Todavía no tienes lecturas. Escanea tu primer QR desde Inicio.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(vm.lecturas, key = { it.id }) { lectura ->
                    OutlinedCard(onClick = { abrirDetalle(lectura.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(lectura.contenido, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text(fechaLegible(lectura.fecha), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetalleQrScreen(vm: HistorialViewModel, id: Long, volver: () -> Unit) {
    val lectura = vm.lecturas.find { it.id == id }
    var confirmar by remember { mutableStateOf(false) }
    Pagina("Detalle QR", volver) {
        if (vm.cargando) CircularProgressIndicator()
        else if (lectura == null) Text("La lectura ya no está disponible.")
        else {
            Text(fechaLegible(lectura.fecha))
            SelectionContainer { Text(lectura.contenido) }
            OutlinedButton(onClick = { confirmar = true }, enabled = !vm.borrando) { Text("Eliminar lectura") }
        }
        Mensaje(vm.error)
    }
    if (confirmar) AlertDialog(onDismissRequest = { confirmar = false },
        title = { Text("¿Eliminar lectura?") }, text = { Text("Se borrará de tu historial en el servidor.") },
        confirmButton = { TextButton(onClick = { confirmar = false; vm.borrar(id, volver) }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } })
}
