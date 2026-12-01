package com.rescatapp.features.pedidos.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.rescatapp.core.designsystem.theme.RescatAppTheme
import com.rescatapp.core.model.EstadoPedido
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class DialogoConfirmarAvanceTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun dialogoReservadoPideConfirmacionAntesDeComenzarAPreparar() {
        var confirmaciones = 0
        compose.setContent {
            RescatAppTheme {
                DialogoConfirmarAvance(
                    pedido = pedidoDePrueba.copy(estado = EstadoPedido.RESERVADO),
                    onConfirmar = { confirmaciones++ },
                    onDescartar = {},
                    antesDeHorario = false
                )
            }
        }

        compose.onNodeWithText("¿Comenzar a preparar el pedido?").assertIsDisplayed()
        compose.onNodeWithText("Horario de retiro anticipado").assertDoesNotExist()
        assertEquals(0, confirmaciones)

        compose.onNodeWithText("Sí, comenzar").performClick()
        assertEquals(1, confirmaciones)
    }

    @Test
    fun dialogoPreparandoMuestraAvisoCuandoEsAntesDelHorarioDeRetiro() {
        compose.setContent {
            RescatAppTheme {
                DialogoConfirmarAvance(
                    pedido = pedidoDePrueba.copy(estado = EstadoPedido.PREPARANDO),
                    onConfirmar = {},
                    onDescartar = {},
                    antesDeHorario = true
                )
            }
        }

        compose.onNodeWithText("¿Marcar pedido como listo?").assertIsDisplayed()
        compose.onNodeWithText("Horario de retiro anticipado").assertIsDisplayed()
        compose.onNodeWithText("Sí, está listo").assertIsDisplayed()
    }

    @Test
    fun avisoHorarioAnticipadoMuestraAdvertenciaYHorarioProgramado() {
        val pedido = pedidoDePrueba.copy(
            fechaRetiro = LocalDate.of(2026, 12, 31),
            horaRetiroDesde = "18:00",
            horaRetiroHasta = "20:00"
        )
        compose.setContent {
            RescatAppTheme {
                AvisoHorarioAnticipado(pedido)
            }
        }

        compose.onNodeWithText("Horario de retiro anticipado").assertIsDisplayed()
        compose.onNodeWithText("18:00–20:00", substring = true).assertIsDisplayed()
    }

    @Test
    fun esAntesDelHorarioDeRetiroDetectaFechaFuturaYHorarioIniciado() {
        val zona = ZoneId.of("America/La_Paz")
        val hoy = LocalDate.of(2026, 12, 1)
        val pedido = pedidoDePrueba.copy(
            fechaRetiro = LocalDate.of(2026, 12, 31),
            horaRetiroDesde = "18:00",
            horaRetiroHasta = "20:00"
        )

        val antes = hoy.atTime(10, 0).atZone(zona).toInstant()
        val despues = LocalDate.of(2026, 12, 31).atTime(18, 30).atZone(zona).toInstant()

        assertTrue(pedido.esAntesDelHorarioDeRetiro(antes))
        assertFalse(pedido.esAntesDelHorarioDeRetiro(despues))
    }
}
