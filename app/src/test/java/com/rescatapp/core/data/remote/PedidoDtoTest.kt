package com.rescatapp.core.data.remote

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.rescatapp.core.data.aDto
import com.rescatapp.core.data.pedidosDeEjemplo
import com.rescatapp.core.model.EstadoPagoSimulado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PedidoDtoTest {
    private val gson = Gson()
    private val json = gson.toJsonTree(pedidosDeEjemplo.first().aDto()).asJsonObject

    @Test
    fun servidorMapeaElPagoAnulado() {
        json.addProperty("estado", "CANCELADO")
        json.addProperty("estado_pago_simulado", "ANULADO")
        assertEquals(
            EstadoPagoSimulado.ANULADO,
            gson.fromJson(json, PedidoDto::class.java).toDomain().estadoPagoSimulado
        )
    }

    @Test
    fun servidorAnteriorSinEstadoDePagoConservaLaCompatibilidad() {
        json.remove("estado_pago_simulado")
        assertEquals(
            EstadoPagoSimulado.APROBADO,
            gson.fromJson(json, PedidoDto::class.java).toDomain().estadoPagoSimulado
        )
        json.addProperty("estado", "CANCELADO")
        assertEquals(
            EstadoPagoSimulado.ANULADO,
            gson.fromJson(json, PedidoDto::class.java).toDomain().estadoPagoSimulado
        )
    }

    @Test
    fun jsonDeSupabaseMapeaYNormalizaLosDatosDelCliente() {
        json.addProperty("cliente_nombre", " Ana Pérez ")
        json.addProperty("cliente_telefono", " +591 71234567 ")

        val pedido = gson.fromJson(json, PedidoDto::class.java).toDomain()

        assertEquals("Ana Pérez", pedido.clienteNombre)
        assertEquals("+591 71234567", pedido.clienteTelefono)
    }

    @Test
    fun servidorAnteriorSinTelefonoSigueMapeandoElNombre() {
        json.addProperty("cliente_nombre", "Ana Pérez")
        json.remove("cliente_telefono")

        val pedido = gson.fromJson(json, PedidoDto::class.java).toDomain()

        assertEquals("Ana Pérez", pedido.clienteNombre)
        assertNull(pedido.clienteTelefono)
    }

    @Test
    fun datosAusentesOVaciosSeConviertenEnNulos() {
        json.addProperty("cliente_nombre", "  ")
        json.addProperty("cliente_telefono", "")

        val pedido = gson.fromJson(json, PedidoDto::class.java).toDomain()

        assertNull(pedido.clienteNombre)
        assertNull(pedido.clienteTelefono)
    }

    @Test
    fun mapeaPedidoItemsYCalculaElResumenMultiProducto() {
        val itemsJson = JsonArray().apply {
            add(
                JsonObject().apply {
                    addProperty("id", 2)
                    addProperty("oferta_id", 10)
                    addProperty("nombre_oferta", "Lasaña")
                    addProperty("cantidad", 2)
                    addProperty("precio_unitario", 12.0)
                    addProperty("ahorro_unitario", 8.0)
                    addProperty("peso_kg_unitario", 0.5)
                }
            )
            add(
                JsonObject().apply {
                    addProperty("id", 1)
                    addProperty("oferta_id", 5)
                    addProperty("nombre_oferta", "4 pedazos de pizza")
                    addProperty("cantidad", 1)
                    addProperty("precio_unitario", 25.0)
                    addProperty("ahorro_unitario", 15.0)
                    addProperty("peso_kg_unitario", 0.6)
                }
            )
        }
        json.addProperty("nombre_oferta", "1x 4 pedazos de pizza, 2x Lasaña")
        json.add("pedido_items", itemsJson)

        val pedido = gson.fromJson(json, PedidoDto::class.java).toDomain()

        assertEquals(2, pedido.items.size)
        assertEquals("4 pedazos de pizza", pedido.items[0].nombre)
        assertEquals("Lasaña", pedido.items[1].nombre)
        assertEquals(3, pedido.unidadesTotales)
        assertEquals(
            "Pedido #${pedido.id} · 2 productos (3 uds.)",
            pedido.tituloResumen
        )
    }

    @Test
    fun pedidoSinPedidoItemsEnJsonUsaFallbackDeResumen() {
        json.remove("pedido_items")
        json.addProperty("nombre_oferta", "1x 4 pedazos de pizza, 2x lasana")

        val pedido = gson.fromJson(json, PedidoDto::class.java).toDomain()

        assertEquals(0, pedido.items.size)
        assertEquals(2, pedido.itemsDesglosados.size)
        assertEquals(3, pedido.unidadesTotales)
        assertEquals(
            "Pedido #${pedido.id} · 2 productos (3 uds.)",
            pedido.tituloResumen
        )
    }
}
