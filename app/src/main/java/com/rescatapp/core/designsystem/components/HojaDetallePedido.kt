package com.rescatapp.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rescatapp.core.designsystem.theme.bordeTarjeta
import com.rescatapp.core.model.DetalleItemPedido
import com.rescatapp.core.model.EstadoPagoSimulado
import com.rescatapp.core.model.Pedido
import com.rescatapp.core.util.formatearDinero
import com.rescatapp.core.util.formatearHorario
import com.rescatapp.core.util.formatearPeso

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaDetallePedido(pedido: Pedido, esNegocio: Boolean, onDescartar: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDescartar,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        ContenidoDetallePedido(
            pedido = pedido,
            esNegocio = esNegocio,
            onCerrar = onDescartar,
            modifier = Modifier.navigationBarsPadding()
        )
    }
}

@Composable
fun ContenidoDetallePedido(
    pedido: Pedido,
    esNegocio: Boolean,
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EncabezadoDetallePedido(pedido = pedido, esNegocio = esNegocio)
        BloqueRolPedido(pedido = pedido, esNegocio = esNegocio)
        SeccionEspecificacionesPedido(items = pedido.itemsDesglosados)
        SeccionTotalesPedido(pedido = pedido, esNegocio = esNegocio)
        BotonSecundario(
            texto = "Cerrar",
            onClick = onCerrar,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun EncabezadoDetallePedido(pedido: Pedido, esNegocio: Boolean) {
    val etiquetaUnidades = if (pedido.unidadesTotales == 1) "unidad" else "unidades"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pedido #${pedido.id}",
                style = MaterialTheme.typography.headlineSmall
            )
            ChipEstado(pedido.estado)
        }
        Text(
            text = if (esNegocio) {
                "Resumen de preparación · ${pedido.unidadesTotales} $etiquetaUnidades"
            } else {
                pedido.comercio
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BloqueRolPedido(pedido: Pedido, esNegocio: Boolean) {
    if (esNegocio) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            border = bordeTarjeta(),
            modifier = Modifier.fillMaxWidth()
        ) {
            DetallesClientePedido(pedido, Modifier.padding(14.dp))
        }
    } else if (pedido.estaActivo && pedido.codigoRescate.isNotBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "CÓDIGO DE RESCATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = pedido.codigoRescate,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Mostrar al retirar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun SeccionEspecificacionesPedido(items: List<DetalleItemPedido>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Especificaciones del pedido",
            style = MaterialTheme.typography.titleMedium
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.medium,
            border = bordeTarjeta(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { indice, item ->
                    FilaItemPedido(item)
                    if (indice < items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaItemPedido(item: DetalleItemPedido) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                text = "${item.cantidad}x",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.nombre,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (item.tieneDesgloseMonetario) {
                val detallePeso = if (item.pesoTotal > 0.0) {
                    " · ${item.pesoTotal.formatearPeso()}"
                } else {
                    ""
                }
                Text(
                    text = "${item.precioUnitario.formatearDinero()} c/u$detallePeso",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (item.tieneDesgloseMonetario) {
            Text(
                text = item.subtotal.formatearDinero(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SeccionTotalesPedido(pedido: Pedido, esNegocio: Boolean) {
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
                    etiqueta = "Pago simulado",
                    valor = if (pedido.estadoPagoSimulado == EstadoPagoSimulado.ANULADO) {
                        "Pago simulado anulado"
                    } else {
                        "Pago simulado aprobado"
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
