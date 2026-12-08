package com.example.aleyleo_final.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

@Composable
fun Pagina(titulo: String, volver: (() -> Unit)? = null, centrada: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, if (centrada) Alignment.CenterVertically else Alignment.Top)) {
            if (volver != null) TextButton(onClick = volver, modifier = Modifier.align(Alignment.Start)) { Text("Volver") }
            Text(titulo, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}

@Composable
fun Mensaje(texto: String?) {
    if (texto != null) Text(texto, color = MaterialTheme.colorScheme.primary)
}

fun fechaLegible(fecha: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(fecha))
