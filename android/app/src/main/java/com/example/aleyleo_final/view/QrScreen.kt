package com.example.aleyleo_final.view

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.aleyleo_final.catalogo.qr.EnlacesQr
import com.example.aleyleo_final.catalogo.qr.CamaraQr
import com.example.aleyleo_final.viewmodel.QrViewModel

@Composable
fun QrScreen(vm: QrViewModel, volver: () -> Unit, abrirHistorial: () -> Unit, abrirRuta: (String) -> Unit) {
    val context = LocalContext.current
    var escaneando by remember { mutableStateOf(false) }
    var permisoDenegado by remember { mutableStateOf(false) }
    DisposableEffect(vm) { onDispose { if (escaneando) vm.cancelar() } }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permisoDenegado = !concedido
        if (concedido && vm.iniciar()) escaneando = true
    }
    BackHandler(escaneando) { escaneando = false; vm.cancelar() }
    LaunchedEffect(vm.contenido, vm.ocupado, vm.guardado, escaneando) {
        if (!escaneando) vm.consumirRuta()?.let(abrirRuta)
    }
    Pagina("Lector QR", { escaneando = false; vm.cancelar(); volver() }) {
        Text("Escanea el QR del catálogo o de una solicitud de compra con la cámara.")
        if (escaneando) {
            CamaraQr(Modifier.fillMaxWidth().height(300.dp),
                resultado = { escaneando = false; vm.resultado(it) },
                error = { escaneando = false; vm.error() })
            OutlinedButton(onClick = { escaneando = false; vm.cancelar() }) { Text("Detener cámara") }
        } else {
            Button(onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    permisoDenegado = false
                    if (vm.iniciar()) escaneando = true
                } else permiso.launch(Manifest.permission.CAMERA)
            }, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth()) { Text(if (vm.ocupado) "Procesando…" else "Escanear QR") }
        }
        if (permisoDenegado) {
            Text("Permite el acceso a la cámara para escanear códigos QR.")
            TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) { Text("Abrir ajustes de permisos") }
        }
        Mensaje(vm.mensaje)
        vm.contenido?.let {
            if (EnlacesQr.ruta(it) == null) Text("Este código no corresponde al catálogo ni a una solicitud de AleYLeo.")
            SelectionContainer { Text(it) }
            if (!vm.guardado && !vm.ocupado) OutlinedButton(onClick = vm::guardar) { Text("Reintentar guardado") }
        }
        TextButton(onClick = abrirHistorial, enabled = !vm.ocupado) { Text("Ver historial") }
    }
}
