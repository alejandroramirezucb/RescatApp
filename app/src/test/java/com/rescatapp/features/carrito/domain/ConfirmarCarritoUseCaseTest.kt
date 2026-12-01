package com.rescatapp.features.carrito.domain

import com.rescatapp.core.data.RepositorioCarrito
import com.rescatapp.core.data.SupabaseApiFalsa
import com.rescatapp.core.data.crearRepositorioOfertas
import com.rescatapp.core.data.crearRepositorioPedidos
import com.rescatapp.core.data.ofertasDeEjemplo
import com.rescatapp.core.model.Pedido
import com.rescatapp.core.model.ResultadoOperacion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmarCarritoUseCaseTest {
    private val api = SupabaseApiFalsa()
    private val repositorioCarrito = RepositorioCarrito()
    private val repositorioOfertas = crearRepositorioOfertas(api = api)
    private val repositorioPedidos = crearRepositorioPedidos(api = api)
    private val confirmarCarrito =
        ConfirmarCarritoUseCase(repositorioCarrito, repositorioOfertas, repositorioPedidos)

    @Test
    fun reservaTodoEnUnUnicoPedidoConsolidadoDescuentaStockYVaciaElCarrito() = runTest {
        repositorioCarrito.cambiarCantidad(ofertasDeEjemplo.first { it.id == 13 }, 2)
        repositorioCarrito.agregar(ofertasDeEjemplo.first { it.id == 14 })

        val resultado = confirmarCarrito()

        assertTrue(resultado is ResultadoOperacion.Exito)
        val pedidos = repositorioPedidos.pedidos.first()
        assertEquals(1, pedidos.size)
        val pedido = pedidos.single() as Pedido
        assertEquals("2x Pack Croissants, 1x Pack Sorpresa", pedido.nombreOferta)
        assertEquals(55.0, pedido.precioPagado, 0.001)
        assertEquals(50.0, pedido.ahorro, 0.001)
        assertEquals(2.2, pedido.pesoKg, 0.001)
        assertEquals(1, repositorioOfertas.obtenerPorId(13).first()?.cantidadDisponible)
        assertEquals(4, repositorioOfertas.obtenerPorId(14).first()?.cantidadDisponible)
        assertTrue(repositorioCarrito.carrito.value.items.isEmpty())
    }

    @Test
    fun noReservaNadaSiFaltaStock() = runTest {
        repositorioCarrito.cambiarCantidad(ofertasDeEjemplo.first { it.id == 13 }, 3)
        api.ofertas.replaceAll { if (it.id == 13) it.copy(cantidadDisponible = 1) else it }

        val resultado = confirmarCarrito()

        assertEquals(
            ResultadoOperacion.Error("No hay stock suficiente de Pack Croissants (quedan 1)."),
            resultado
        )
        assertTrue(repositorioPedidos.pedidos.first().isEmpty())
        assertEquals(3, repositorioCarrito.carrito.value.cantidadDe(13))
    }
}
