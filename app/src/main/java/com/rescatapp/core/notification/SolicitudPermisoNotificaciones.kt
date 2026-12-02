package com.rescatapp.core.notification

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.rescatapp.core.designsystem.components.DialogoConfirmacion

private const val PREFS_PERMISO = "rescatapp_permisos"
private const val CLAVE_NOTIF_DECIDIDO = "notificaciones_aviso_decidido"

@Composable
fun SolicitudPermisoNotificaciones() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val contexto = LocalContext.current
        var showPermissionRationale by remember { mutableStateOf(false) }

        val lanzadorPermiso = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { concedido ->
            if (!concedido) {
                guardarAvisoNotificacionesDecidido(contexto)
            }
        }

        LaunchedEffect(Unit) {
            val yaConcedido = ContextCompat.checkSelfPermission(
                contexto,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            val actividad = contexto.buscarActividad()
            val debeExplicar = actividad != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    actividad,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            val yaDecidido = avisoNotificacionesYaDecidido(contexto)
            if (!yaConcedido && (debeExplicar || !yaDecidido)) {
                showPermissionRationale = true
            }
        }

        if (showPermissionRationale) {
            DialogoConfirmacion(
                titulo = "Activa los avisos de tus pedidos",
                textoConfirmar = "Activar notificaciones",
                textoDescartar = "Ahora no",
                icono = Icons.Outlined.NotificationsActive,
                onConfirmar = {
                    showPermissionRationale = false
                    guardarAvisoNotificacionesDecidido(contexto)
                    lanzadorPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onDescartar = {
                    showPermissionRationale = false
                    guardarAvisoNotificacionesDecidido(contexto)
                }
            ) {
                Text(
                    "RescatApp usa notificaciones únicamente para avisarte cuando tu " +
                        "reserva pasa a En preparación o Listo para recoger. Puedes " +
                        "cambiar esta preferencia en cualquier momento desde Ajustes."
                )
            }
        }
    }
}

private fun avisoNotificacionesYaDecidido(contexto: Context): Boolean =
    contexto.getSharedPreferences(PREFS_PERMISO, Context.MODE_PRIVATE)
        .getBoolean(CLAVE_NOTIF_DECIDIDO, false)

private fun guardarAvisoNotificacionesDecidido(contexto: Context) {
    contexto.getSharedPreferences(PREFS_PERMISO, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(CLAVE_NOTIF_DECIDIDO, true)
        .apply()
}

private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}
