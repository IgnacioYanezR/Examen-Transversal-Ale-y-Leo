package com.example.aleyleo_final.catalogo.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.aleyleo_final.catalogo.data.ProductoEntity
import com.example.aleyleo_final.catalogo.model.precioCLP
import com.example.aleyleo_final.catalogo.viewmodel.TiendaViewModel

@Composable
fun AdministrarProductos(vm: TiendaViewModel, modifier: Modifier = Modifier) {
    if (!vm.esAdmin) return
    var editar by rememberSaveable { mutableStateOf<String?>(null) }
    var eliminar by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm.edicionGuardada) { if (vm.edicionGuardada > 0) editar = null }
    LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Administrar productos", style = MaterialTheme.typography.headlineMedium)
            Text("Crea, consulta, actualiza o elimina productos del catálogo.")
            Button(onClick = { vm.limpiarMensaje(); editar = "" }, enabled = !vm.ocupado) { Text("Crear producto") }
        }
        items(vm.entidades, key = { it.codigo }) { p ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                    Text("${p.codigo} · ${p.categoria}")
                    Text("${precioCLP(p.precio.toLong())} · Existencias: ${p.stock}")
                    Text(p.descripcion)
                    Row {
                        TextButton(onClick = { vm.limpiarMensaje(); editar = p.codigo }, enabled = !vm.ocupado) { Text("Editar ${p.codigo}") }
                        TextButton(onClick = { eliminar = p.codigo }, enabled = !vm.ocupado) { Text("Eliminar ${p.codigo}") }
                    }
                }
            }
        }
        if (vm.entidades.isEmpty()) item { Text("No hay productos. Crea el primero para mostrarlo en el catálogo.") }
    }
    editar?.let { codigo ->
        val producto = vm.entidades.find { it.codigo == codigo }
        key(codigo) {
            EditorProducto(producto, vm) { if (!vm.ocupado) editar = null }
        }
    }
    eliminar?.let { codigo ->
        AlertDialog(onDismissRequest = { eliminar = null }, title = { Text("¿Eliminar $codigo?") },
            text = { Text("Se quitará del catálogo, los favoritos y los carritos. Las solicitudes ya creadas conservarán su detalle.") },
            dismissButton = { TextButton(onClick = { eliminar = null }) { Text("Cancelar") } },
            confirmButton = { TextButton(onClick = { vm.eliminarProducto(codigo); eliminar = null }, enabled = !vm.ocupado) { Text("Eliminar producto") } })
    }
}

@Composable
private fun EditorProducto(producto: ProductoEntity?, vm: TiendaViewModel, cerrar: () -> Unit) {
    var codigo by rememberSaveable { mutableStateOf(producto?.codigo.orEmpty()) }
    var nombre by rememberSaveable { mutableStateOf(producto?.nombre.orEmpty()) }
    var categoria by rememberSaveable { mutableStateOf(producto?.categoria.orEmpty()) }
    var descripcion by rememberSaveable { mutableStateOf(producto?.descripcion.orEmpty()) }
    var precio by rememberSaveable { mutableStateOf(producto?.precio?.toString().orEmpty()) }
    var stock by rememberSaveable { mutableStateOf(producto?.stock?.toString() ?: "0") }
    var imagen by rememberSaveable { mutableStateOf(producto?.imagenNombre ?: "Jarrón") }
    AlertDialog(onDismissRequest = cerrar, title = { Text(if (producto == null) "Crear producto" else "Editar producto") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(codigo, { codigo = it.uppercase().take(30) }, label = { Text("Código") }, singleLine = true, enabled = producto == null && !vm.ocupado)
                OutlinedTextField(nombre, { nombre = it.take(100) }, label = { Text("Nombre del producto") }, singleLine = true, enabled = !vm.ocupado)
                OutlinedTextField(categoria, { categoria = it.take(50) }, label = { Text("Categoría") }, singleLine = true, enabled = !vm.ocupado)
                OutlinedTextField(descripcion, { descripcion = it.take(1000) }, label = { Text("Descripción") }, minLines = 2, enabled = !vm.ocupado)
                OutlinedTextField(precio, { precio = it.take(9) }, label = { Text("Precio CLP") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !vm.ocupado)
                OutlinedTextField(stock, { stock = it.take(7) }, label = { Text("Existencias") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !vm.ocupado)
                Text("Ilustración")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProductoEntity.imagenes.keys.forEach { opcion ->
                        FilterChip(imagen == opcion, { imagen = opcion }, label = { Text(opcion) }, enabled = !vm.ocupado)
                    }
                }
                vm.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = { TextButton(onClick = cerrar, enabled = !vm.ocupado) { Text("Cancelar") } },
        confirmButton = { Button(onClick = {
            vm.guardarProducto(ProductoEntity(codigo.trim(), nombre, categoria, descripcion,
                precio.toIntOrNull() ?: -1, imagen, stock.toIntOrNull() ?: -1), producto == null)
        }, enabled = !vm.ocupado) { Text(if (vm.ocupado) "Guardando…" else "Guardar producto") } })
}
