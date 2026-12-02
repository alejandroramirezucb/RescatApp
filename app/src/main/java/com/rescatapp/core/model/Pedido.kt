package com.rescatapp.core.model

import com.rescatapp.core.util.aHoraOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DetalleItemPedido(
    val ofertaId: Int,
    val nombre: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val ahorroUnitario: Double = 0.0,
    val pesoKgUnitario: Double = 0.0
) {
    val subtotal: Double
        get() = precioUnitario * cantidad

    val pesoTotal: Double
        get() = pesoKgUnitario * cantidad
}

data class Pedido(
    val id: Int,
    val ofertaId: Int,
    val nombreOferta: String,
    val comercio: String,
    val categoria: Categoria,
    val precioPagado: Double,
    val ahorro: Double,
    val pesoKg: Double,
    val horaRetiroDesde: String,
    val horaRetiroHasta: String,
    val estado: EstadoPedido,
    val imagenUri: String? = null,
    val fecha: LocalDate = LocalDate.now(),
    val codigoServidor: String? = null,
    val fechaRetiro: LocalDate = fecha,
    val clienteNombre: String? = null,
    val clienteTelefono: String? = null,
    val estadoPagoSimulado: EstadoPagoSimulado = EstadoPagoSimulado.segun(estado),
    val items: List<DetalleItemPedido> = emptyList()
) {
    val estaActivo: Boolean
        get() = !estado.esFinal

    val codigoRescate: String
        get() = codigoServidor.orEmpty()

    val itemsDesglosados: List<DetalleItemPedido>
        get() = items.ifEmpty {
            listOf(DetalleItemPedido(ofertaId, nombreOferta, 1, precioPagado, ahorro, pesoKg))
        }

    val unidadesTotales: Int
        get() = itemsDesglosados.sumOf { it.cantidad }

    val esMultiProducto: Boolean
        get() = itemsDesglosados.size > 1

    val tituloResumen: String
        get() = if (esMultiProducto) {
            "Pedido #$id · ${itemsDesglosados.size} productos ($unidadesTotales uds.)"
        } else {
            val unico = itemsDesglosados.first()
            if (unico.cantidad > 1) "${unico.cantidad}x ${unico.nombre}" else unico.nombre
        }

    val subtituloProductos: String?
        get() = if (esMultiProducto) {
            itemsDesglosados.joinToString(", ") { "${it.cantidad}x ${it.nombre}" }
        } else {
            null
        }

    fun esAntesDelHorarioDeRetiro(ahora: Instant = Instant.now()): Boolean {
        val desde = horaRetiroDesde.aHoraOrNull() ?: return false
        val inicioRetiro = fechaRetiro.atTime(desde)
            .atZone(ZoneId.of("America/La_Paz"))
            .toInstant()
        return ahora.isBefore(inicioRetiro)
    }
}
