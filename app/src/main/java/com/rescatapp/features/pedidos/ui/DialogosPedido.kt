package com.rescatapp.features.pedidos.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.rescatapp.core.designsystem.components.CampoConError
import com.rescatapp.core.designsystem.components.DialogoConfirmacion
import com.rescatapp.core.model.EstadoPedido
import com.rescatapp.core.model.Pedido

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
    onConfirmar: (String) -> Unit,
    onDescartar: () -> Unit,
    antesDeHorario: Boolean = pedido.esAntesDelHorarioDeRetiro()
) {
    var codigo by remember { mutableStateOf("") }
    DialogoConfirmacion(
        titulo = "Confirmar retiro de pedido",
        textoConfirmar = "Confirmar entrega",
        icono = Icons.Outlined.TaskAlt,
        onConfirmar = { onConfirmar(codigo.trim()) },
        onDescartar = onDescartar
    ) {
        ResumenPedidoDialogo(pedido, esNegocio = true)
        if (antesDeHorario) {
            AvisoHorarioAnticipado(pedido)
        }
        CampoConError(
            etiqueta = "Código que muestra el cliente",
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
