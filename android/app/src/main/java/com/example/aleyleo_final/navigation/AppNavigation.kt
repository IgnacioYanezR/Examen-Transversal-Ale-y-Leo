package com.example.aleyleo_final.navigation

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.aleyleo_final.model.AppRepository
import com.example.aleyleo_final.view.*
import com.example.aleyleo_final.viewmodel.*
import com.example.aleyleo_final.catalogo.data.TiendaRepository
import com.example.aleyleo_final.catalogo.view.*
import com.example.aleyleo_final.catalogo.viewmodel.TiendaViewModel
import com.example.aleyleo_final.catalogo.qr.EnlacesQr

@Composable
fun AppNavigation(repository: AppRepository, tiendaRepository: TiendaRepository, enlace: String? = null, consumirEnlace: () -> Unit = {}) {
    val auth: LoginViewModel = viewModel(factory = AppViewModelFactory { LoginViewModel(repository) })
    if (auth.cargandoSesion) { Pagina("ALEyLEO") { CircularProgressIndicator() }; return }
    if (auth.errorSesion) {
        Pagina("ALEyLEO") {
            Text("No se pudo comprobar la sesión con el servidor. Revisa la conexión o cambia su dirección.")
            Button(onClick = auth::cargarSesion) { Text("Reintentar") }
            ConfigurarServidor(auth)
            Mensaje(auth.mensaje)
        }
        return
    }
    // Cada cambio de cuenta crea su propio grafo. Atrás no puede recuperar pantallas de otra sesión.
    key(auth.usuario?.id) {
        val nav = rememberNavController()
        val usuario = auth.usuario
        val tienda: TiendaViewModel? = if (usuario != null) viewModel(key = "tienda-${usuario.id}-${auth.versionSesion}",
            factory = AppViewModelFactory { TiendaViewModel(tiendaRepository, usuario.id, usuario.esAdmin) }) else null
        LaunchedEffect(usuario?.id, enlace) {
            if (usuario != null && enlace != null) {
                EnlacesQr.ruta(enlace)?.let {
                    nav.navigate(it) {
                        popUpTo("inicio")
                        launchSingleTop = true
                    }
                }
                consumirEnlace()
            }
        }
        NavHost(navController = nav, startDestination = if (usuario == null) "login" else "inicio") {
            if (usuario == null) {
                composable("login") { LoginScreen(auth) { auth.limpiarFormulario(); nav.navigate("registro") } }
                composable("registro") { RegistroScreen(auth) { nav.popBackStack() } }
            } else {
                composable("inicio") {
                    InicioScreen(usuario, { nav.navigate("qr") }, { nav.navigate("historial") }, {
                        auth.limpiarMensaje(); nav.navigate("perfil")
                    }, { nav.navigate("tienda") }, { nav.navigate("administrar") })
                }
                composable("tienda") {
                    TiendaScreen(tienda!!, usuario.nombre, { nav.popBackStack() }, { nav.navigate("qr") }, { nav.navigate("artesania/$it") }, { nav.navigate("solicitud/$it") })
                }
                if (usuario.esAdmin) {
                    composable("administrar") {
                        TiendaScreen(tienda!!, usuario.nombre, { nav.popBackStack() }, { nav.navigate("qr") }, { nav.navigate("artesania/$it") }, { nav.navigate("solicitud/$it") }, seccionInicial = "Administrar")
                    }
                }
                composable("solicitud/{token}", arguments = listOf(navArgument("token") { type = NavType.StringType })) { entry ->
                    SolicitudScreen(entry.arguments?.getString("token").orEmpty(), tienda!!, { nav.popBackStack() })
                }
                composable("artesania/{codigo}", arguments = listOf(navArgument("codigo") { type = NavType.StringType })) { entry ->
                    DetalleArtesaniaScreen(entry.arguments?.getString("codigo").orEmpty(), tienda!!, { nav.popBackStack() }, {
                        if (!nav.popBackStack("tienda", false)) nav.navigate("tienda") { launchSingleTop = true }
                    })
                }
                composable("perfil") { PerfilScreen(auth) { nav.popBackStack() } }
                composable("qr") {
                    val qr: QrViewModel = viewModel(factory = AppViewModelFactory {
                        QrViewModel { texto -> repository.guardarLectura(usuario.id, texto); Unit }
                    })
                    QrScreen(qr, { nav.popBackStack() }, { nav.navigate("historial") }, { nav.navigate(it) { launchSingleTop = true } })
                }
                composable("historial") {
                    val historial: HistorialViewModel = viewModel(factory = AppViewModelFactory { HistorialViewModel(repository, usuario.id) })
                    HistorialScreen(historial, { nav.popBackStack() }, { nav.navigate("detalle/$it") })
                }
                composable("detalle/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                    val historial: HistorialViewModel = viewModel(factory = AppViewModelFactory { HistorialViewModel(repository, usuario.id) })
                    DetalleQrScreen(historial, entry.arguments?.getLong("id") ?: 0, { nav.popBackStack() })
                }
            }
        }
    }
}
