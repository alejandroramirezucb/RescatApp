package com.rescatapp.core.data

import com.rescatapp.core.data.remote.NegocioDto
import com.rescatapp.core.data.remote.PedidoDto
import com.rescatapp.core.data.remote.PerfilDto
import com.rescatapp.core.data.remote.SupabaseApi
import com.rescatapp.core.data.remote.TokenDto
import com.rescatapp.core.model.DetalleItemPedido
import com.rescatapp.core.model.EstadoPagoSimulado.ANULADO
import com.rescatapp.core.model.EstadoPedido
import com.rescatapp.core.model.Notificacion
import com.rescatapp.core.model.Oferta
import com.rescatapp.core.model.Pedido
import kotlinx.coroutines.CompletableDeferred
import okhttp3.RequestBody

class SupabaseApiFalsa(
    ofertas: List<Oferta> = ofertasDeEjemplo,
    pedidos: List<Pedido> = emptyList(),
    notificaciones: List<Notificacion> = emptyList()
) : SupabaseApi {
    val ofertas = ofertas.toMutableList()
    val pedidos = pedidos.toMutableList()
    val notificaciones = notificaciones.toMutableList()
    val ofertasCreadas = mutableListOf<Map<String, Any?>>()
    private val itemsPorPedido = mutableMapOf<Int, List<Pair<Int, Int>>>()
    var negocios = listOf(NegocioDto(1, "Panadería La Central"))
    var perfil = PerfilDto("Ana Pérez", "CLIENTE")
    var confirmarCorreo = false
    var fallo: Exception? = null
    var falloSincronizarPedidos: Exception? = null
    var cancelacionesSolicitadas = 0
    var cuentasEliminadas = 0
    var esperaCancelacion: CompletableDeferred<Unit>? = null
    var esperaCreacion: CompletableDeferred<Unit>? = null

    override suspend fun iniciarSesion(datos: Map<String, String>) = responder { tokenDePrueba() }

    override suspend fun renovarToken(datos: Map<String, String>) = responder { tokenDePrueba() }

    override suspend fun registrarUsuario(datos: Map<String, Any>) = responder {
        if (confirmarCorreo) TokenDto(null, null, null, null) else tokenDePrueba()
    }

    override suspend fun eliminarMiCuenta(token: String) {
        responder { cuentasEliminadas++ }
    }

    override suspend fun obtenerPerfil(token: String, id: String) = responder { listOf(perfil) }

    override suspend fun obtenerNegocio(token: String, propietarioId: String) =
        responder { negocios }

    override suspend fun obtenerOfertas(token: String?) = responder { ofertas.map { it.aDto() } }

    override suspend fun crearOferta(token: String, oferta: Map<String, Any?>) {
        esperaCreacion?.await()
        responder {
            ofertasCreadas.add(oferta)
            val nueva = ofertasDeEjemplo.first().copy(
                id = (ofertas.maxOfOrNull { it.id } ?: 0) + 1,
                propietarioId = USUARIO_PRUEBA
            )
            ofertas.add(nueva.conCampos(oferta))
        }
    }

    override suspend fun editarOferta(token: String, id: String, oferta: Map<String, Any?>) =
        responder {
            reemplazarOferta(id.removePrefix("eq.").toInt()) { it.conCampos(oferta) }
        }

    override suspend fun eliminarOferta(token: String, datos: Map<String, Any>) {
        responder { ofertas.removeAll { it.id == datos["p_oferta_id"] } }
    }

    override suspend fun cambiarEstadoOferta(token: String, datos: Map<String, Any>) = responder {
        reemplazarOferta(datos["p_oferta_id"] as Int) {
            it.copy(estadoPublicacion = datos["p_estado"] as String)
        }
    }

    override suspend fun guardarUbicacionNegocio(
        token: String,
        propietarioId: String,
        datos: Map<String, Double>
    ) = responder {
        ofertas.replaceAll { it.copy(latitud = datos["latitud"], longitud = datos["longitud"]) }
    }

    override suspend fun subirImagen(token: String, ruta: String, imagen: RequestBody) = Unit

    override suspend fun obtenerPedidos(token: String) = responder {
        falloSincronizarPedidos?.let { throw it }
        pedidos.map { it.aDto() }
    }

    override suspend fun reservarOferta(token: String, datos: Map<String, Any>) = responder {
        val oferta = ofertas.first { it.id == datos["p_oferta_id"] }
        if (oferta.estaAgotada) throw errorServidor("Esta oferta está agotada")
        reemplazarOferta(oferta.id) { it.copy(cantidadDisponible = it.cantidadDisponible - 1) }
        val pedidoBase = oferta.crearPedido((pedidos.maxOfOrNull { it.id } ?: 0) + 1)
        val itemUnico = DetalleItemPedido(
            ofertaId = oferta.id,
            nombre = oferta.nombre,
            cantidad = 1,
            precioUnitario = oferta.precioRescate,
            ahorroUnitario = oferta.ahorroPorUnidad,
            pesoKgUnitario = oferta.pesoKg
        )
        pedidos.guardar(pedidoBase.copy(items = listOf(itemUnico)))
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun reservarCarrito(token: String, datos: Map<String, Any>) = responder {
        val itemsBrutos = datos["p_items"] as? List<Map<String, Any>> ?: emptyList()
        if (itemsBrutos.isEmpty()) throw errorServidor("El carrito esta vacio")
        val solicitados = itemsBrutos.map {
            (it["oferta_id"] as Int) to (it["cantidad"] as Int)
        }
        val ofertasElegidas = solicitados.map { (id, cantidad) ->
            val oferta = ofertas.first { it.id == id }
            if (cantidad <= 0 || oferta.cantidadDisponible < cantidad) {
                throw errorServidor("No hay stock suficiente para ${oferta.nombre}")
            }
            oferta to cantidad
        }
        val primerComercio = ofertasElegidas.first().first.comercio
        if (ofertasElegidas.any { (oferta, _) ->
                !oferta.comercio.equals(primerComercio, ignoreCase = true)
            }
        ) {
            throw errorServidor(
                "Todos los productos del carrito deben pertenecer al mismo negocio"
            )
        }
        ofertasElegidas.forEach { (oferta, cantidad) ->
            reemplazarOferta(oferta.id) {
                it.copy(cantidadDisponible = it.cantidadDisponible - cantidad)
            }
        }
        val primera = ofertasElegidas.first().first
        val nuevoId = (pedidos.maxOfOrNull { it.id } ?: 0) + 1
        itemsPorPedido[nuevoId] = solicitados
        val resumen = ofertasElegidas.joinToString(", ") { (oferta, cantidad) ->
            "${cantidad}x ${oferta.nombre}"
        }
        val detalleItems = ofertasElegidas.map { (oferta, cantidad) ->
            DetalleItemPedido(
                ofertaId = oferta.id,
                nombre = oferta.nombre,
                cantidad = cantidad,
                precioUnitario = oferta.precioRescate,
                ahorroUnitario = oferta.ahorroPorUnidad,
                pesoKgUnitario = oferta.pesoKg
            )
        }
        val pedidoConsolidado = primera.crearPedido(nuevoId).copy(
            nombreOferta = resumen,
            precioPagado = ofertasElegidas.sumOf { (oferta, c) -> oferta.precioRescate * c },
            ahorro = ofertasElegidas.sumOf { (oferta, c) -> oferta.ahorroPorUnidad * c },
            pesoKg = ofertasElegidas.sumOf { (oferta, c) -> oferta.pesoKg * c },
            items = detalleItems
        )
        pedidos.guardar(pedidoConsolidado)
    }

    override suspend fun cancelarPedido(token: String, datos: Map<String, Any>): List<PedidoDto> {
        cancelacionesSolicitadas++
        esperaCancelacion?.await()
        fallo?.let { throw it }
        val pedido = pedidos.first { it.id == datos["p_pedido_id"] }
        if (pedido.estado == EstadoPedido.CANCELADO) return listOf(pedido.aDto())
        if (pedido.estado != EstadoPedido.RESERVADO) {
            throw errorServidor("Solo puedes cancelar un pedido reservado")
        }
        val items = itemsPorPedido[pedido.id] ?: listOf(pedido.ofertaId to 1)
        items.forEach { (ofertaId, cantidad) ->
            reemplazarOferta(ofertaId) {
                it.copy(cantidadDisponible = it.cantidadDisponible + cantidad)
            }
        }
        val cancelado = pedido.copy(estado = EstadoPedido.CANCELADO, estadoPagoSimulado = ANULADO)
        return pedidos.guardar(cancelado)
    }

    override suspend fun avanzarPedido(token: String, datos: Map<String, Any?>) = responder {
        val pedido = pedidos.first { it.id == datos["p_pedido_id"] }
        val siguiente = pedido.estado.siguiente()
            ?: throw errorServidor("El pedido ya está ${pedido.estado.etiqueta}")
        pedidos.guardar(pedido.copy(estado = siguiente))
    }

    override suspend fun obtenerNotificaciones(token: String) =
        responder { notificaciones.map { it.aDto() } }

    override suspend fun marcarNotificacionesLeidas(
        token: String,
        destinatarioId: String,
        id: String?,
        datos: Map<String, Boolean>
    ) = responder {
        notificaciones.replaceAll { if (it.coincide(id)) it.copy(leida = true) else it }
    }

    override suspend fun eliminarNotificaciones(
        token: String,
        destinatarioId: String,
        id: String?
    ) {
        responder { notificaciones.removeAll { it.coincide(id) } }
    }

    private fun <T> responder(respuesta: () -> T): T {
        fallo?.let { throw it }
        return respuesta()
    }

    private fun reemplazarOferta(id: Int, cambio: (Oferta) -> Oferta) {
        ofertas.replaceAll { if (it.id == id) cambio(it) else it }
    }
}
