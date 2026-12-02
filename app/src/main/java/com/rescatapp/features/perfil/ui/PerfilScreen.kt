package com.rescatapp.features.perfil.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rescatapp.core.designsystem.components.AvisoTemporal
import com.rescatapp.core.designsystem.components.DialogoConfirmacion
import com.rescatapp.core.designsystem.theme.RescatAppTheme
import com.rescatapp.core.util.URL_POLITICA_PRIVACIDAD

@Composable
fun PerfilScreen(
    onVerNotificaciones: () -> Unit = {},
    onIrALogin: () -> Unit = {},
    onIrARegistro: () -> Unit = {},
    viewModel: PerfilViewModel = hiltViewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    PerfilContenido(
        estado = estado,
        onVerNotificaciones = onVerNotificaciones,
        onIrALogin = onIrALogin,
        onIrARegistro = onIrARegistro,
        onCerrarSesion = viewModel::cerrarSesion,
        onEliminarCuenta = viewModel::eliminarCuenta,
        onElegirUbicacion = viewModel::elegirUbicacion,
        onGuardarUbicacion = viewModel::guardarUbicacion,
        onMensajeMostrado = viewModel::limpiarMensaje
    )
}

@Composable
internal fun PerfilContenido(
    estado: PerfilUiState,
    onVerNotificaciones: () -> Unit,
    onIrALogin: () -> Unit,
    onIrARegistro: () -> Unit,
    onCerrarSesion: () -> Unit,
    onEliminarCuenta: () -> Unit = {},
    onElegirUbicacion: (Double, Double) -> Unit = { _, _ -> },
    onGuardarUbicacion: () -> Unit = {},
    onMensajeMostrado: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    var confirmarEliminacion by remember { mutableStateOf(false) }

    if (confirmarEliminacion) {
        DialogoConfirmacion(
            titulo = "Eliminar cuenta y datos",
            textoConfirmar = "Sí, eliminar mi cuenta",
            onConfirmar = {
                confirmarEliminacion = false
                onEliminarCuenta()
            },
            onDescartar = { confirmarEliminacion = false },
            colorConfirmar = MaterialTheme.colorScheme.error,
            icono = Icons.Outlined.DeleteForever
        ) {
            Text(
                "Esta acción eliminará permanentemente tu perfil, historial y datos " +
                    "asociados en RescatApp y no se puede deshacer."
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            EncabezadoPerfil(estado.nombre, estado.correo, estado.inicial)
            IndicadoresPerfil(estado.impacto)
            InformacionCuenta(estado)
            if (estado.esNegocio && estado.estaAutenticado) {
                UbicacionTienda(estado, onElegirUbicacion, onGuardarUbicacion)
            }
            SesionPerfil(
                estado = estado,
                onIrALogin = onIrALogin,
                onIrARegistro = onIrARegistro,
                onCerrarSesion = onCerrarSesion,
                onSolicitarEliminarCuenta = { confirmarEliminacion = true }
            )
            PreferenciasPerfil(onVerNotificaciones = onVerNotificaciones)
            PrivacidadPerfil(
                onAbrirPoliticaPrivacidad = {
                    runCatching { uriHandler.openUri(URL_POLITICA_PRIVACIDAD) }
                }
            )
            SeccionSostenibilidadODS()
        }
        AvisoTemporal(
            mensaje = estado.mensaje,
            onMostrado = onMensajeMostrado,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Preview(name = "Perfil del cliente", showBackground = true, widthDp = 360, heightDp = 1000)
@Preview(name = "Perfil con texto grande", widthDp = 320, heightDp = 1000, fontScale = 1.5f)
@Composable
private fun PerfilContenidoPreview() {
    RescatAppTheme {
        PerfilContenido(
            estado = PerfilUiState(
                nombre = "Alejandra Ramírez",
                correo = "alejandra.ramirez@ejemplo.com"
            ),
            onVerNotificaciones = {},
            onIrALogin = {},
            onIrARegistro = {},
            onCerrarSesion = {}
        )
    }
}
