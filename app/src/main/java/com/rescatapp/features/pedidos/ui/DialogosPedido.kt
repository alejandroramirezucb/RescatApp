package com.rescatapp.features.pedidos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rescatapp.core.designsystem.components.CampoConError
import com.rescatapp.core.designsystem.components.DialogoConfirmacion
import com.rescatapp.core.model.EstadoPedido
import com.rescatapp.core.model.Pedido
import com.rescatapp.core.util.formatearHorario

@Composable
internal fun DialogoConfirmarAvance(
    pedido: Pedido,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit,
    antesDeHorario: Boolean = pedido.esAntesDelHorarioDeRetiro()
) {
    val esPreparar = pedido.estado == EstadoPedido.RESERVADO
    val titulo = if (esPreparar) {
        "¿Comenzar a preparar el pedido?"
    } else {
        "¿Marcar pedido como listo?"
    }
    val textoConfirmar = if (esPreparar) "Sí, comenzar" else "Sí, está listo"
    val descripcion = if (esPreparar) {
        "Se enviará un aviso al cliente y ya no podrá cancelar la reserva."
    } else {
        "Se notificará al cliente que su pedido ya está listo para retirar."
    }
    val icono = if (esPreparar) Icons.Outlined.Restaurant else Icons.Outlined.Inventory2

    DialogoConfirmacion(
        titulo = titulo,
        textoConfirmar = textoConfirmar,
        icono = icono,
        onConfirmar = onConfirmar,
        onDescartar = onDescartar
    ) {
        ResumenPedidoDialogo(pedido, esNegocio = true)
        if (antesDeHorario) {
            AvisoHorarioAnticipado(pedido)
        }
        Text(text = descripcion, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun DialogoConfirmarRetiro(
    pedido: Pedido,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit,
    onCodigoConfirmado: ((String) -> Unit)? = null,
    antesDeHorario: Boolean = pedido.esAntesDelHorarioDeRetiro()
) {
    var codigo by remember { mutableStateOf("") }
    DialogoConfirmacion(
        titulo = "Confirmar retiro de pedido",
        textoConfirmar = "Confirmar entrega",
        icono = Icons.Outlined.TaskAlt,
        onConfirmar = {
            if (onCodigoConfirmado != null) {
                onCodigoConfirmado(codigo.trim())
            } else {
                onConfirmar()
            }
        },
        onDescartar = onDescartar
    ) {
        ResumenPedidoDialogo(pedido, esNegocio = true)
        if (antesDeHorario) {
            AvisoHorarioAnticipado(pedido)
        }
        CampoConError(
            etiqueta = "Codigo que muestra el cliente",
            valor = codigo,
            onValorCambiado = { codigo = it },
            ejemplo = "#APV-123"
        )
        Text(
            text = "Comprueba que el código coincida con el que te muestra el cliente.",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Al confirmar, el pedido quedará marcado como recogido.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
internal fun AvisoHorarioAnticipado(pedido: Pedido) {
    val horario = formatearHorario(
        pedido.fechaRetiro,
        pedido.horaRetiroDesde,
        pedido.horaRetiroHasta
    )
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Horario de retiro anticipado",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Este pedido está programado para $horario. " +
                        "Aún no inició el horario de retiro; verifica antes de continuar.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
internal fun DialogoCancelarPedido(
    pedido: Pedido,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit,
    esNegocio: Boolean = false
) {
    DialogoConfirmacion(
        titulo = "Cancelar pedido",
        textoConfirmar = "Sí, cancelar",
        icono = Icons.Outlined.Cancel,
        onConfirmar = onConfirmar,
        onDescartar = onDescartar,
        colorConfirmar = MaterialTheme.colorScheme.error
    ) {
        ResumenPedidoDialogo(pedido, esNegocio)
        Text(
            text = "¿Estás seguro de cancelar este pedido? " +
                "La unidad se devolverá al inventario disponible de la oferta.",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "El pago simulado se anulará al confirmar la cancelación. " +
                "No se realizó un cobro bancario real y no se necesita un reembolso bancario.",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Solo se puede cancelar antes de que la tienda acepte el pedido.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ResumenPedidoDialogo(pedido: Pedido, esNegocio: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = pedido.nombreOferta, style = MaterialTheme.typography.titleSmall)
            Text(text = pedido.comercio, style = MaterialTheme.typography.bodySmall)
            Text(
                text = if (esNegocio) "Pedido #${pedido.id}" else pedido.codigoRescate,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
