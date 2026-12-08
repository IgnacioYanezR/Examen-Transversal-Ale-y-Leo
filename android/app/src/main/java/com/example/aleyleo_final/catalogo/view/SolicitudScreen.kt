package com.example.aleyleo_final.catalogo.view

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.aleyleo_final.catalogo.model.precioCLP
import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import com.example.aleyleo_final.catalogo.qr.GeneradorQr
import com.example.aleyleo_final.catalogo.viewmodel.TiendaViewModel
import com.example.aleyleo_final.view.fechaLegible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ImagenQr(contenido: String, descripcion: String) {
    var error by remember(contenido) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(null, contenido) {
        value = withContext(Dispatchers.Default) { runCatching { GeneradorQr.crear(contenido) }.getOrNull() }
        error = value == null
    }
    bitmap?.let { Image(it.asImageBitmap(), descripcion, Modifier.fillMaxWidth().aspectRatio(1f)) }
        ?: if (error) Text("No se pudo generar el QR.") else CircularProgressIndicator()
}

@Composable
fun QrDialog(titulo: String, contenido: String, cerrar: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(onDismissRequest = cerrar, title = { Text(titulo) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ImagenQr(contenido, "QR de $titulo")
            Text("Escanea con el lector de AleYLeo para abrir el catálogo en la aplicación instalada.")
        }
    }, dismissButton = { TextButton(onClick = {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, contenido) }, "Compartir catálogo"))
    }) { Text("Compartir enlace") } }, confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } })
}

@Composable
fun SolicitudScreen(token: String, vm: TiendaViewModel, volver: () -> Unit) {
    LaunchedEffect(token) { vm.abrirSolicitud(token) }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = volver) { Text("Volver") }
            Text("Solicitud de compra", style = MaterialTheme.typography.headlineMedium)
            if (vm.cargandoSolicitud) CircularProgressIndicator()
            vm.errorSolicitud?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                Button(onClick = { vm.abrirSolicitud(token) }) { Text("Reintentar") }
            }
            vm.solicitud?.takeIf { it.pedido.token == token }?.let { completo ->
                val p = completo.pedido
                Text("Solicitud #${p.id}", style = MaterialTheme.typography.titleLarge)
                Text(fechaLegible(p.fecha))
                Text("Registrada · Sin cobro ni reserva de existencias")
                Text("Destinatario: ${p.destinatario}")
                Text("Entrega: ${p.direccion}")
                HorizontalDivider()
                completo.lineas.forEach {
                    Text("${it.cantidad} × ${it.nombre} (${it.codigo})")
                    Text("${precioCLP(it.precio.toLong())} c/u · ${precioCLP(it.precio.toLong() * it.cantidad)}")
                }
                HorizontalDivider()
                Text("Total: ${precioCLP(p.total)}", style = MaterialTheme.typography.titleLarge)
                ImagenQr(EnlacesQr.solicitud(p.token), "QR de la solicitud #${p.id}")
                Text("Este QR consulta la solicitud en el servidor. Puedes abrirla en otro dispositivo conectado al mismo servidor con la cuenta del titular o de un administrador.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
