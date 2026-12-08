package com.example.aleyleo_final.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.aleyleo_final.model.Usuario

@Composable
fun InicioScreen(usuario: Usuario, abrirQr: () -> Unit, abrirHistorial: () -> Unit, abrirPerfil: () -> Unit, abrirTienda: () -> Unit, abrirAdmin: () -> Unit) {
    Pagina("Artesanias AleYLeo") {
        Text("Hola, ${usuario.nombre}", style = MaterialTheme.typography.headlineSmall)
        if (usuario.esAdmin) Text("Administrador · Gestiona productos desde Catálogo → Administrar")
        Text("Descubre piezas hechas a mano, guarda tus favoritas y arma tu próximo pedido.")
        Button(onClick = abrirTienda, modifier = Modifier.fillMaxWidth()) { Text("Catálogo de artesanías") }
        if (usuario.esAdmin) {
            FilledTonalButton(onClick = abrirAdmin, modifier = Modifier.fillMaxWidth()) { Text("Administrar productos") }
        }
        Button(onClick = abrirQr, modifier = Modifier.fillMaxWidth()) { Text("Lector QR") }
        OutlinedButton(onClick = abrirHistorial, modifier = Modifier.fillMaxWidth()) { Text("Historial") }
        OutlinedButton(onClick = abrirPerfil, modifier = Modifier.fillMaxWidth()) { Text("Mi perfil") }
    }
}
