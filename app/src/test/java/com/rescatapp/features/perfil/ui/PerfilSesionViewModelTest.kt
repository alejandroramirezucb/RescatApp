package com.rescatapp.features.perfil.ui

import com.rescatapp.ReglaDispatcherPrincipal
import com.rescatapp.core.data.RepositorioAutenticacion
import com.rescatapp.core.data.RepositorioCarrito
import com.rescatapp.core.data.SupabaseApiFalsa
import com.rescatapp.core.data.crearRepositorioNotificaciones
import com.rescatapp.core.data.crearRepositorioOfertas
import com.rescatapp.core.data.crearRepositorioPedidos
import com.rescatapp.core.data.local.FakeSesionDao
import com.rescatapp.core.data.ofertasDeEjemplo
import com.rescatapp.core.data.pedidosDeEjemplo
import com.rescatapp.core.data.sesionDePrueba
import com.rescatapp.core.domain.CalcularImpactoUseCase
import com.rescatapp.observarDuranteLaPrueba
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PerfilSesionViewModelTest {
    @get:Rule
    val reglaDispatcher = ReglaDispatcherPrincipal()

    private val api = SupabaseApiFalsa(pedidos = pedidosDeEjemplo)
    private val repositorioPedidos = crearRepositorioPedidos(api = api)

    private val fakeSesionDao = FakeSesionDao()
    private val repositorioAutenticacion = RepositorioAutenticacion(api, fakeSesionDao)
    private val repositorioCarrito = RepositorioCarrito()
    private val repositorioNotificaciones =
        crearRepositorioNotificaciones(api = api, autenticacion = repositorioAutenticacion)

    @Test
    fun cerrarSesionLimpiaLaSesionEnPerfil() = runTest {
        val viewModel = crearViewModel()
        observarDuranteLaPrueba(viewModel.uiState)
        repositorioCarrito.agregar(ofertasDeEjemplo.first())

        fakeSesionDao.guardarSesion(sesionDePrueba())
        assertTrue(viewModel.uiState.value.estaAutenticado)

        viewModel.cerrarSesion()

        assertFalse(viewModel.uiState.value.estaAutenticado)
        assertNull(viewModel.uiState.value.sesion)
        assertTrue(repositorioCarrito.carrito.value.items.isEmpty())
        assertTrue(repositorioPedidos.pedidos.first().isEmpty())
    }

    @Test
    fun eliminarCuentaLlamaAlServidorYLimpiaTodosLosDatosLocales() = runTest {
        val viewModel = crearViewModel()
        observarDuranteLaPrueba(viewModel.uiState)
        repositorioCarrito.agregar(ofertasDeEjemplo.first())
        fakeSesionDao.guardarSesion(sesionDePrueba())
        assertTrue(viewModel.uiState.value.estaAutenticado)

        viewModel.eliminarCuenta()

        assertEquals(1, api.cuentasEliminadas)
        assertFalse(viewModel.uiState.value.estaAutenticado)
        assertNull(viewModel.uiState.value.sesion)
        assertTrue(repositorioCarrito.carrito.value.items.isEmpty())
        assertTrue(repositorioPedidos.pedidos.first().isEmpty())
        assertEquals(
            "Tu cuenta y tus datos fueron eliminados.",
            viewModel.uiState.value.mensaje
        )
    }

    private fun crearViewModel() = PerfilViewModel(
        repositorioPedidos,
        CalcularImpactoUseCase(),
        repositorioAutenticacion,
        crearRepositorioOfertas(api = api, autenticacion = repositorioAutenticacion),
        repositorioCarrito,
        repositorioNotificaciones
    )
}
