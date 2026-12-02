package com.rescatapp.features.perfil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rescatapp.core.data.RepositorioAutenticacion
import com.rescatapp.core.data.RepositorioCarrito
import com.rescatapp.core.data.RepositorioNotificaciones
import com.rescatapp.core.data.RepositorioOfertas
import com.rescatapp.core.data.RepositorioPedidos
import com.rescatapp.core.domain.CalcularImpactoUseCase
import com.rescatapp.core.model.Oferta
import com.rescatapp.core.model.Pedido
import com.rescatapp.core.model.ResultadoOperacion
import com.rescatapp.core.model.RolUsuario
import com.rescatapp.core.util.suscripcionPantalla
import com.rescatapp.features.auth.domain.model.SesionUsuario
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val repositorioPedidos: RepositorioPedidos,
    private val calcularImpacto: CalcularImpactoUseCase,
    private val repositorioAutenticacion: RepositorioAutenticacion,
    private val repositorioOfertas: RepositorioOfertas,
    private val repositorioCarrito: RepositorioCarrito,
    private val repositorioNotificaciones: RepositorioNotificaciones
) : ViewModel() {
    private val puntoElegido = MutableStateFlow<Pair<Double, Double>?>(null)
    private val eliminandoCuenta = MutableStateFlow(false)
    private val mensaje = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PerfilUiState> = combine(
        repositorioPedidos.pedidos,
        repositorioAutenticacion.sesionActual,
        repositorioOfertas.propias,
        puntoElegido,
        eliminandoCuenta,
        mensaje
    ) { valores ->
        @Suppress("UNCHECKED_CAST")
        val pedidos = valores[0] as List<Pedido>
        val sesion = valores[1] as SesionUsuario?

        @Suppress("UNCHECKED_CAST")
        val propias = valores[2] as List<Oferta>

        @Suppress("UNCHECKED_CAST")
        val punto = valores[3] as Pair<Double, Double>?
        val eliminando = valores[4] as Boolean
        val aviso = valores[5] as String?
        crearEstado(pedidos, sesion, punto ?: propias.ubicacionGuardada()).copy(
            ubicacionPendiente = punto != null,
            eliminandoCuenta = eliminando,
            mensaje = aviso
        )
    }.stateIn(
        scope = viewModelScope,
        started = suscripcionPantalla,
        initialValue = crearEstado(emptyList(), null, null)
    )

    fun cerrarSesion() {
        viewModelScope.launch {
            repositorioAutenticacion.cerrarSesion()
            limpiarDatosLocales()
        }
    }

    fun eliminarCuenta() {
        if (eliminandoCuenta.value) return
        viewModelScope.launch {
            eliminandoCuenta.value = true
            try {
                when (val resultado = repositorioAutenticacion.deleteAccount()) {
                    is ResultadoOperacion.Exito -> {
                        limpiarDatosLocales()
                        puntoElegido.value = null
                        mensaje.value = "Tu cuenta y tus datos fueron eliminados."
                    }

                    is ResultadoOperacion.Error -> mensaje.value = resultado.mensaje
                }
            } finally {
                eliminandoCuenta.value = false
            }
        }
    }

    private suspend fun limpiarDatosLocales() {
        repositorioCarrito.limpiar()
        repositorioPedidos.limpiarLocal()
        repositorioNotificaciones.limpiarLocal()
    }

    fun elegirUbicacion(latitud: Double, longitud: Double) {
        puntoElegido.value = latitud to longitud
    }

    fun guardarUbicacion() {
        val (latitud, longitud) = puntoElegido.value ?: return
        viewModelScope.launch {
            mensaje.value = try {
                repositorioOfertas.guardarUbicacion(latitud, longitud)
                puntoElegido.value = null
                "Ubicación de la tienda guardada."
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                "No se pudo guardar la ubicación. Intenta nuevamente."
            }
        }
    }

    fun limpiarMensaje() {
        mensaje.value = null
    }

    private fun List<Oferta>.ubicacionGuardada(): Pair<Double, Double>? = firstNotNullOfOrNull {
        if (it.latitud != null && it.longitud != null) it.latitud to it.longitud else null
    }

    private fun crearEstado(
        pedidos: List<Pedido>,
        sesion: SesionUsuario?,
        ubicacion: Pair<Double, Double>?
    ): PerfilUiState {
        val rol = sesion?.rol ?: RolUsuario.CLIENTE
        return PerfilUiState(
            impacto = calcularImpacto(pedidos),
            nombre = sesion?.let { it.nombreNegocio ?: it.nombre } ?: "Invitado",
            correo = sesion?.correo.orEmpty(),
            esNegocio = rol == RolUsuario.NEGOCIO,
            sesion = sesion,
            latitudTienda = ubicacion?.first,
            longitudTienda = ubicacion?.second
        )
    }
}
