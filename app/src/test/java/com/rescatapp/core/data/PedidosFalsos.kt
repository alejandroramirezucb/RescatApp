package com.rescatapp.core.data

import com.rescatapp.core.data.remote.PedidoDto
import com.rescatapp.core.model.EstadoPagoSimulado
import com.rescatapp.core.model.EstadoPedido
import com.rescatapp.core.model.Oferta

fun MutableList<Oferta>.cambiarStock(id: Int, cambio: Int) {
    replaceAll {
        if (it.id ==
            id
        ) {
            it.copy(cantidadDisponible = it.cantidadDisponible + cambio)
        } else {
            it
        }
    }
}

fun SupabaseApiFalsa.siguienteIdPedido() = (pedidos.maxOfOrNull { it.id } ?: 0) + 1

@Suppress("UNCHECKED_CAST")
fun SupabaseApiFalsa.reservarItems(datos: Map<String, Any>): List<PedidoDto> {
    val items = (datos["p_items"] as List<Map<String, Int>>).map { item ->
        val oferta = ofertas.first { it.id == item["oferta_id"] }
        if (oferta.cantidadDisponible < item.getValue("cantidad")) {
            throw errorServidor("No hay stock suficiente para ${oferta.nombre}")
        }
        oferta.aItemPedido(item.getValue("cantidad"))
    }
    items.forEach { ofertas.cambiarStock(it.ofertaId, -it.cantidad) }
    val primera = ofertas.first { it.id == items.first().ofertaId }
    return pedidos.guardar(primera.crearPedidoCarrito(siguienteIdPedido(), items))
}

fun SupabaseApiFalsa.cancelar(id: Int): List<PedidoDto> {
    val pedido = pedidos.first { it.id == id }
    if (pedido.estado == EstadoPedido.CANCELADO) return listOf(pedido.aDto())
    if (pedido.estado != EstadoPedido.RESERVADO) {
        throw errorServidor("Solo puedes cancelar un pedido reservado")
    }
    pedido.itemsDesglosados.forEach { ofertas.cambiarStock(it.ofertaId, it.cantidad) }
    return pedidos.guardar(
        pedido.copy(
            estado = EstadoPedido.CANCELADO,
            estadoPagoSimulado = EstadoPagoSimulado.ANULADO
        )
    )
}
