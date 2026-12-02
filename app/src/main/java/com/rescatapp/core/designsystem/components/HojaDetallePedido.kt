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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rescatapp.core.designsystem.theme.bordeTarjeta
import com.rescatapp.core.model.Pedido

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
