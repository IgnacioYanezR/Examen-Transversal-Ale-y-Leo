package com.example.aleyleo_final

import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.aleyleo_final.network.BackendClient
import com.example.aleyleo_final.model.AppRepository
import com.example.aleyleo_final.navigation.AppNavigation
import com.example.aleyleo_final.ui.theme.AleYLeofinalTheme
import com.example.aleyleo_final.catalogo.data.TiendaRepository

class MainActivity : ComponentActivity() {
    private var enlacePendiente by mutableStateOf<String?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enlacePendiente = savedInstanceState?.getString("enlacePendiente") ?: intent?.dataString
        enableEdgeToEdge()
        val backend = BackendClient(applicationContext)
        val repository = AppRepository(backend)
        val tienda = TiendaRepository(backend)
        setContent { AleYLeofinalTheme { AppNavigation(repository, tienda, enlacePendiente) { enlacePendiente = null; intent.data = null } } }
    }
    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        enlacePendiente = intent.dataString
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("enlacePendiente", enlacePendiente)
        super.onSaveInstanceState(outState)
    }
}

