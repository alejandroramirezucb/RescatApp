package com.rescatapp.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rescatapp.core.designsystem.theme.bordeTarjeta
import com.rescatapp.core.model.EstadoPagoSimulado
import com.rescatapp.core.model.Pedido
import com.rescatapp.core.util.formatearDinero
import com.rescatapp.core.util.formatearHorario
import com.rescatapp.core.util.formatearPeso

@Composable
internal fun SeccionTotalesPedido(pedido: Pedido, esNegocio: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = bordeTarjeta(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilaDatoPedido(
                etiqueta = "Horario de recogida",
                valor = formatearHorario(
                    pedido.fechaRetiro,
                    pedido.horaRetiroDesde,
                    pedido.horaRetiroHasta
                )
            )
            FilaDatoPedido(
                etiqueta = "Peso total rescatado",
                valor = pedido.pesoKg.formatearPeso()
            )
            if (!esNegocio) {
                FilaDatoPedido(
                    etiqueta = "Ahorro conseguido",
                    valor = pedido.ahorro.formatearDinero(),
                    colorValor = MaterialTheme.colorScheme.secondary
                )
                FilaDatoPedido(
                    etiqueta = "Estado del pago",
                    valor = if (pedido.estadoPagoSimulado == EstadoPagoSimulado.ANULADO) {
                        "Pago anulado"
                    } else {
                        "Pago confirmado"
                    }
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (esNegocio) "Total del pedido" else "Total pagado",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = pedido.precioPagado.formatearDinero(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FilaDatoPedido(
    etiqueta: String,
    valor: String,
    colorValor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colorValor,
            textAlign = TextAlign.End
        )
    }
}
