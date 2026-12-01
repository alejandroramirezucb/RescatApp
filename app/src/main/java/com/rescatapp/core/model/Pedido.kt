package com.rescatapp.core.model

import com.rescatapp.core.util.aHoraOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val PATRON_ITEM_RESUMEN = Regex("""^(\d+)x\s+(.+)$""")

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

    val ahorroTotal: Double
        get() = ahorroUnitario * cantidad

    val pesoTotal: Double
        get() = pesoKgUnitario * cantidad

    val tieneDesgloseMonetario: Boolean
        get() = precioUnitario > 0.0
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
        get() {
            if (items.isNotEmpty()) return items
            val partes = nombreOferta.split(", ").mapNotNull { segmento ->
                val coincidencia = PATRON_ITEM_RESUMEN.matchEntire(segmento.trim())
                    ?: return@mapNotNull null
                val cantidad = coincidencia.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
                    ?: return@mapNotNull null
                val nombre = coincidencia.groupValues[2].trim().takeIf { it.isNotEmpty() }
                    ?: return@mapNotNull null
                cantidad to nombre
            }
            val totalSegmentos = nombreOferta.split(", ").size
            return when {
                partes.size == totalSegmentos && partes.size == 1 -> {
                    val (cantidad, nombre) = partes.first()
                    listOf(
                        DetalleItemPedido(
                            ofertaId = ofertaId,
                            nombre = nombre,
                            cantidad = cantidad,
                            precioUnitario = precioPagado / cantidad,
                            ahorroUnitario = ahorro / cantidad,
                            pesoKgUnitario = pesoKg / cantidad
                        )
                    )
                }

                partes.size == totalSegmentos && partes.size > 1 -> {
                    partes.map { (cantidad, nombre) ->
                        DetalleItemPedido(
                            ofertaId = ofertaId,
                            nombre = nombre,
                            cantidad = cantidad,
                            precioUnitario = 0.0
                        )
                    }
                }

                else -> listOf(
                    DetalleItemPedido(
                        ofertaId = ofertaId,
                        nombre = nombreOferta,
                        cantidad = 1,
                        precioUnitario = precioPagado,
                        ahorroUnitario = ahorro,
                        pesoKgUnitario = pesoKg
                    )
                )
            }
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
