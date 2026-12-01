package com.rescatapp.features.pedidos.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.rescatapp.core.designsystem.components.ContenidoDetallePedido
import com.rescatapp.core.designsystem.components.TarjetaPedido
import com.rescatapp.core.designsystem.theme.RescatAppTheme
import com.rescatapp.core.model.DetalleItemPedido
import com.rescatapp.core.model.EstadoPagoSimulado
import com.rescatapp.core.model.EstadoPedido
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w393dp-h852dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DetallePedidoTest {
    @get:Rule
    val compose = createComposeRule()

    private val pedidoMultiProducto = pedidoDePrueba.copy(
        id = 21,
        nombreOferta = "1x 4 pedazos de pizza, 2x Lasaña",
        precioPagado = 49.0,
        ahorro = 31.0,
        pesoKg = 1.4,
        codigoServidor = "#APV-21",
        items = listOf(
            DetalleItemPedido(
                ofertaId = 5,
                nombre = "4 pedazos de pizza",
                cantidad = 1,
                precioUnitario = 25.0,
                ahorroUnitario = 15.0,
                pesoKgUnitario = 0.6
            ),
            DetalleItemPedido(
                ofertaId = 8,
                nombre = "Lasaña",
                cantidad = 2,
                precioUnitario = 12.0,
                ahorroUnitario = 8.0,
                pesoKgUnitario = 0.4
            )
        )
    )

    @Test
    fun tarjetaMultiProductoMuestraResumenCompactoYDisparaOnVerDetalle() {
        var abierto = false
        compose.setContent {
            RescatAppTheme {
                TarjetaPedido(
                    pedido = pedidoMultiProducto,
                    onVerDetalle = { abierto = true }
                )
            }
        }

        compose.onNodeWithText("Pedido #21 · 2 productos (3 uds.)").assertIsDisplayed()
        compose.onNodeWithText("1x 4 pedazos de pizza, 2x Lasaña").assertIsDisplayed()
        compose.onNodeWithText("Ver especificaciones").assertIsDisplayed()
        compose.onNodeWithText("Ver especificaciones").performClick()

        assertTrue(abierto)
    }

    @Test
    fun detalleParaNegocioMuestraEspecificacionesYCompradorSinCodigoDeRescate() {
        compose.setContent {
            RescatAppTheme {
                ContenidoDetallePedido(
                    pedido = pedidoMultiProducto,
                    esNegocio = true,
                    onCerrar = {}
                )
            }
        }

        compose.onNodeWithText("Pedido #21").assertIsDisplayed()
        compose.onNodeWithText("Resumen de preparación · 3 unidades").assertIsDisplayed()
        compose.onNodeWithText("Cliente comprador").assertIsDisplayed()
        compose.onNodeWithText("Ana Pérez").assertIsDisplayed()
        compose.onNodeWithText("Especificaciones del pedido").assertIsDisplayed()
        compose.onNodeWithText("1x").assertIsDisplayed()
        compose.onNodeWithText("4 pedazos de pizza").assertIsDisplayed()
        compose.onNodeWithText("2x").assertIsDisplayed()
        compose.onNodeWithText("Lasaña").assertIsDisplayed()
        compose.onNodeWithText("Bs.25").assertIsDisplayed()
        compose.onNodeWithText("Bs.24").assertIsDisplayed()
        compose.onNodeWithText("Total del pedido").assertIsDisplayed()
        compose.onNodeWithText("Bs.49").assertIsDisplayed()

        compose.onNodeWithText("CÓDIGO DE RESCATE", substring = true).assertDoesNotExist()
        compose.onNodeWithText("#APV-21", substring = true).assertDoesNotExist()
    }

    @Test
    fun detalleParaClienteMuestraDesgloseAhorroPagoYCodigoDeRescate() {
        compose.setContent {
            RescatAppTheme {
                ContenidoDetallePedido(
                    pedido = pedidoMultiProducto.copy(
                        estado = EstadoPedido.PREPARANDO,
                        estadoPagoSimulado = EstadoPagoSimulado.APROBADO
                    ),
                    esNegocio = false,
                    onCerrar = {}
                )
            }
        }

        compose.onNodeWithText("Pedido #21").assertIsDisplayed()
        compose.onNodeWithText("Panadería La Central").assertIsDisplayed()
        compose.onNodeWithText("CÓDIGO DE RESCATE").assertIsDisplayed()
        compose.onNodeWithText("#APV-21").assertIsDisplayed()
        compose.onNodeWithText("Especificaciones del pedido").assertIsDisplayed()
        compose.onNodeWithText("4 pedazos de pizza").assertIsDisplayed()
        compose.onNodeWithText("Lasaña").assertIsDisplayed()
        compose.onNodeWithText("Bs.31").assertIsDisplayed()
        compose.onNodeWithText("Pago simulado aprobado").assertIsDisplayed()
        compose.onNodeWithText("Total pagado").assertIsDisplayed()
        compose.onNodeWithText("Bs.49").assertIsDisplayed()
        compose.onNodeWithText("Cliente comprador").assertDoesNotExist()
    }
}
