package com.example.aleyleo_final.catalogo.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.aleyleo_final.catalogo.model.*
import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import com.example.aleyleo_final.catalogo.viewmodel.TiendaViewModel
import com.example.aleyleo_final.view.fechaLegible

@Composable
fun TiendaScreen(vm: TiendaViewModel, nombreUsuario: String, volver: () -> Unit, abrirQr: () -> Unit, abrirProducto: (String) -> Unit, abrirSolicitud: (String) -> Unit = {}, seccionInicial: String = "Catálogo") {
    var seccion by rememberSaveable { mutableStateOf(if (seccionInicial == "Administrar" && vm.esAdmin) "Administrar" else "Catálogo") }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("Todas") }
    var checkout by rememberSaveable { mutableStateOf(false) }
    var qrCatalogo by rememberSaveable { mutableStateOf(false) }
    val cantidad = vm.carrito.sumOf { it.cantidad }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = volver) { Text("Volver") }
                Text("ALE Y LEO", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = abrirQr) { Text("Leer QR") }
            }
            TextButton(onClick = vm::actualizar, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) { Text("Actualizar desde el servidor") }
            if (vm.esAdmin) {
                TextButton(onClick = { seccion = if (seccion == "Administrar") "Catálogo" else "Administrar"; vm.limpiarMensaje() },
                    modifier = Modifier.fillMaxWidth()) {
                    Text(if (seccion == "Administrar") "Ver catálogo" else "Administrar productos")
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf("Catálogo", "Favoritos", "Carrito", "Pedidos") + if (vm.esAdmin) listOf("Administrar") else emptyList()).forEach { opcion ->
                    FilterChip(selected = seccion == opcion, onClick = { seccion = opcion; vm.limpiarMensaje() },
                        label = { Text(if (opcion == "Carrito") "Carrito ($cantidad)" else opcion) })
                }
            }
            vm.mensaje?.let { mensaje ->
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(mensaje, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = vm::limpiarMensaje) { Text("Cerrar") }
                    }
                }
            }
            if (vm.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (seccion) {
                "Catálogo", "Favoritos" -> {
                    val productos = vm.productos.filter {
                        (seccion != "Favoritos" || it.codigo in vm.favoritos) &&
                            (categoria == "Todas" || it.categoria == categoria) &&
                            (busqueda.isBlank() || "${it.nombre} ${it.categoria} ${it.codigo}".contains(busqueda.trim(), ignoreCase = true))
                    }
                    LazyColumn(Modifier.weight(1f).testTag("catalogo-lista"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        item {
                            Text(if (seccion == "Favoritos") "Tus piezas favoritas" else "Hecho a mano.\nElegido con cariño.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("Artesanías para acompañar tu día a día.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Precios en CLP · Catálogo de demostración", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton(onClick = { qrCatalogo = true }) { Text("QR del catálogo") }
                        }
                        item {
                            OutlinedTextField(value = busqueda, onValueChange = { busqueda = it }, singleLine = true,
                                label = { Text("Buscar nombre, categoría o código") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                (listOf("Todas") + vm.productos.map { it.categoria }.distinct()).forEach { opcion ->
                                    FilterChip(selected = categoria == opcion, onClick = { categoria = opcion }, label = { Text(opcion) })
                                }
                            }
                            Text("${productos.size} artesanías", style = MaterialTheme.typography.labelLarge)
                        }
                        if (productos.isEmpty()) item {
                            EstadoVacio(if (seccion == "Favoritos") "Aún no hay favoritos que coincidan." else "No encontramos artesanías con esa búsqueda.",
                                "Prueba otra categoría o guarda una pieza con el corazón.")
                            TextButton(onClick = { busqueda = ""; categoria = "Todas"; seccion = "Catálogo" }) { Text("Ver todo el catálogo") }
                        }
                        items(productos, key = { it.codigo }) { producto ->
                            TarjetaProducto(producto, producto.codigo in vm.favoritos, vm.ocupado,
                                { vm.favorito(producto.codigo) }, { vm.cantidad(producto.codigo, 1) }, { abrirProducto(producto.codigo) })
                        }
                    }
                }
                "Carrito" -> {
                    LazyColumn(Modifier.weight(1f).testTag("carrito-lista"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        item { Text("Tu carrito", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold) }
                        if (vm.carrito.isEmpty()) item {
                            EstadoVacio("Tu carrito está esperando una pieza especial.", "Agrega tus artesanías favoritas para continuar.")
                            Button(onClick = { seccion = "Catálogo" }) { Text("Explorar catálogo") }
                        }
                        items(vm.carrito, key = { it.codigo }) { item ->
                            vm.productos.find { it.codigo == item.codigo }?.let { producto ->
                                OutlinedCard(Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Image(painterResource(producto.imagen), producto.nombre, Modifier.size(72.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                                            Text("${precioCLP(producto.precio.toLong())} / unidad", style = MaterialTheme.typography.bodySmall)
                                            Text(precioCLP(producto.precio.toLong() * item.cantidad), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { vm.cantidad(item.codigo, -1) }, enabled = !vm.ocupado,
                                            modifier = Modifier.semantics { contentDescription = "Restar ${producto.nombre}" }) { Text("−") }
                                        Text("${item.cantidad}")
                                        TextButton(onClick = { vm.cantidad(item.codigo, 1) }, enabled = !vm.ocupado && item.cantidad < 99,
                                            modifier = Modifier.semantics { contentDescription = "Sumar ${producto.nombre}" }) { Text("+") }
                                        Spacer(Modifier.weight(1f))
                                        TextButton(onClick = { vm.quitar(item.codigo) }, enabled = !vm.ocupado) { Text("Quitar") }
                                    }
                                }
                            }
                        }
                        if (vm.carrito.isNotEmpty()) item {
                            HorizontalDivider()
                            Spacer(Modifier.height(16.dp))
                            Text("Total: ${precioCLP(totalCarrito(vm))}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Compra de demostración. No se realizarán cobros ni envíos.", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { vm.limpiarMensaje(); checkout = true }, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) { Text("Comprar") }
                        }
                    }
                }
                "Pedidos" -> {
                    LazyColumn(Modifier.weight(1f).testTag("pedidos-lista"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        item { Text("Tus pedidos", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold) }
                        if (vm.pedidos.isEmpty()) item { EstadoVacio("Todavía no tienes pedidos.", "Aquí quedarán guardadas tus compras de demostración.") }
                        items(vm.pedidos, key = { it.pedido.id }) { completo ->
                            OutlinedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Pedido #${completo.pedido.id}", style = MaterialTheme.typography.titleLarge)
                                    Text("Demostración · Sin cobro", color = MaterialTheme.colorScheme.primary)
                                    Text(fechaLegible(completo.pedido.fecha), style = MaterialTheme.typography.bodySmall)
                                    completo.lineas.forEach { Text("${it.cantidad} × ${it.nombre} · ${precioCLP(it.precio.toLong() * it.cantidad)}") }
                                    HorizontalDivider()
                                    Text("Total: ${precioCLP(completo.pedido.total)}", fontWeight = FontWeight.Bold)
                                    Text(completo.pedido.destinatario)
                                    Text(completo.pedido.direccion, style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = { abrirSolicitud(completo.pedido.token) }) { Text("Ver solicitud y QR") }
                                }
                            }
                        }
                    }
                }
                "Administrar" -> if (vm.esAdmin) AdministrarProductos(vm, Modifier.weight(1f))
            }
        }
    }
    if (checkout && vm.pedidoCreado == null) CheckoutDialog(vm, nombreUsuario) { if (!vm.ocupado) checkout = false }
    vm.pedidoCreado?.let { id ->
        AlertDialog(onDismissRequest = { checkout = false; vm.cerrarConfirmacion(); seccion = "Pedidos" },
            title = { Text("¡Pedido #$id registrado!") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Solicitud guardada en el servidor. Escanea el QR para consultar su detalle con una cuenta autorizada. No se realizó ningún cobro.")
                    vm.pedidos.find { it.pedido.id == id }?.let { ImagenQr(EnlacesQr.solicitud(it.pedido.token), "QR de la solicitud #$id") }
                }
            },
            confirmButton = { TextButton(onClick = { checkout = false; vm.cerrarConfirmacion(); seccion = "Pedidos" }) { Text("Ver mis pedidos") } })
    }
    if (qrCatalogo) QrDialog("Catálogo AleYLeo", EnlacesQr.CATALOGO) { qrCatalogo = false }
}

private fun totalCarrito(vm: TiendaViewModel) = vm.carrito.sumOf { item -> (vm.productos.find { it.codigo == item.codigo }?.precio?.toLong() ?: 0L) * item.cantidad }

@Composable
private fun EstadoVacio(titulo: String, detalle: String) {
    Column(Modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleLarge)
        Text(detalle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TarjetaProducto(producto: Artesania, favorito: Boolean, ocupado: Boolean, alternar: () -> Unit, agregar: () -> Unit, detalle: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Box(Modifier.fillMaxWidth().background(Color(0xFFF2E9DD))) {
            Image(painterResource(producto.imagen), "Ilustración de ${producto.nombre}", Modifier.fillMaxWidth().height(200.dp), contentScale = ContentScale.Fit)
            FilledTonalIconButton(onClick = alternar, enabled = !ocupado, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                .semantics { contentDescription = if (favorito) "Quitar ${producto.nombre} de favoritos" else "Guardar ${producto.nombre} en favoritos" }) {
                Text(if (favorito) "♥" else "♡", style = MaterialTheme.typography.headlineSmall)
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${producto.categoria.uppercase()} · ${producto.codigo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(producto.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(precioCLP(producto.precio.toLong()), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = detalle, modifier = Modifier.weight(1f)) { Text("Ver detalle") }
                Button(onClick = agregar, enabled = !ocupado && producto.stock > 0, modifier = Modifier.weight(1f)) { Text(if (producto.stock > 0) "Agregar" else "Agotado") }
            }
        }
    }
}

@Composable
private fun CheckoutDialog(vm: TiendaViewModel, nombreUsuario: String, cerrar: () -> Unit) {
    var nombre by rememberSaveable { mutableStateOf(nombreUsuario) }
    var direccion by rememberSaveable { mutableStateOf("") }
    val valido = nombre.trim().length in 2..100 && direccion.trim().length in 8..250
    AlertDialog(onDismissRequest = cerrar, title = { Text("Confirmar compra") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pedido de demostración: sin cobros ni envíos reales.")
                Text("${vm.carrito.sumOf { it.cantidad }} unidades · ${precioCLP(totalCarrito(vm))}", fontWeight = FontWeight.Bold)
                OutlinedTextField(nombre, { nombre = it.take(100) }, label = { Text("Nombre del destinatario") }, singleLine = true, enabled = !vm.ocupado)
                OutlinedTextField(direccion, { direccion = it.take(250) }, label = { Text("Dirección y comuna") }, minLines = 2, enabled = !vm.ocupado,
                    supportingText = { Text("Entre 8 y 250 caracteres") })
                vm.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = { TextButton(onClick = cerrar, enabled = !vm.ocupado) { Text("Cancelar") } },
        confirmButton = { Button(onClick = { vm.comprar(nombre, direccion) }, enabled = valido && !vm.ocupado && vm.carrito.isNotEmpty()) {
            Text(if (vm.ocupado) "Guardando…" else "Confirmar pedido")
        } })
}

@Composable
fun DetalleArtesaniaScreen(codigo: String, vm: TiendaViewModel, volver: () -> Unit, abrirTienda: () -> Unit) {
    val producto = vm.productos.find { it.codigo == codigo }
    Surface(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().testTag("detalle-lista"), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { TextButton(onClick = volver) { Text("Volver") } }
            if (producto == null) item { Text("No encontramos esta artesanía.") }
            else {
                item { Image(painterResource(producto.imagen), "Ilustración de ${producto.nombre}", Modifier.fillMaxWidth().height(260.dp).background(Color(0xFFF2E9DD), RoundedCornerShape(24.dp))) }
                item {
                    Text("${producto.categoria} · ${producto.codigo}", color = MaterialTheme.colorScheme.primary)
                    Text(producto.nombre, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("${precioCLP(producto.precio.toLong())} CLP", style = MaterialTheme.typography.headlineSmall)
                }
                item { Text(producto.descripcion); Text("Imagen ilustrativa · Producto de demostración", style = MaterialTheme.typography.labelSmall) }
                item {
                    Text("Existencias: ${producto.stock}")
                    Button(onClick = { vm.cantidad(codigo, 1) }, enabled = !vm.ocupado && producto.stock > 0, modifier = Modifier.fillMaxWidth()) { Text("Agregar al carrito") }
                    OutlinedButton(onClick = { vm.favorito(codigo) }, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) {
                        Text(if (codigo in vm.favoritos) "♥ Quitar de favoritos" else "♡ Guardar en favoritos")
                    }
                    vm.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = abrirTienda) { Text("Ir a la tienda y comprar") }
                }
            }
        }
    }
}
