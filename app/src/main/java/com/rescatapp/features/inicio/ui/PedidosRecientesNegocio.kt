package com.rescatapp.features.inicio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rescatapp.core.designsystem.components.DetallesClientePedido
import com.rescatapp.core.designsystem.components.TarjetaPedido
import com.rescatapp.core.designsystem.theme.bordeTarjeta
import com.rescatapp.core.model.Pedido

@Composable
internal fun PedidosRecientesNegocio(
    pedidos: List<Pedido>,
    onVerDetalle: ((Pedido) -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Pedidos recientes", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Consulta los packs y el estado de cada pedido.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (pedidos.isEmpty()) {
            EstadoSinPedidos()
        } else {
            pedidos.forEach { pedido ->
                TarjetaPedido(
                    pedido = pedido,
                    onVerDetalle = onVerDetalle?.let { accion -> { accion(pedido) } }
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetallesClientePedido(pedido, Modifier.padding(16.dp))
                    Text(
                        text = "Pedido #${pedido.id} · ${pedido.estado.etiqueta}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EstadoSinPedidos() {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = bordeTarjeta(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Tu próximo rescate empieza aquí",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Aún no hay pedidos registrados para este negocio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
