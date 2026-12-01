package com.rescatapp.core.data

import com.rescatapp.core.data.local.NotificacionDao
import com.rescatapp.core.data.local.toEntity
import com.rescatapp.core.data.remote.SupabaseApi
import com.rescatapp.core.model.Notificacion
import com.rescatapp.core.model.RolUsuario
import com.rescatapp.core.notification.RegistroNotificacionesMostradas
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RepositorioNotificaciones @Inject constructor(
    private val api: SupabaseApi,
    private val notificacionDao: NotificacionDao,
    private val autenticacion: RepositorioAutenticacion,
    private val registroMostradas: RegistroNotificacionesMostradas
) {
    fun observarPorRol(rol: RolUsuario): Flow<List<Notificacion>> =
        notificacionDao.observarPorRol(rol).map { lista -> lista.map { it.toDomain() } }

    fun contarNoLeidas(rol: RolUsuario): Flow<Int> = notificacionDao.contarNoLeidas(rol)

    suspend fun sincronizar(): List<Notificacion> {
        val token = autenticacion.token()
        val usuarioId = autenticacion.sesion()?.usuarioId
        if (token == null || usuarioId == null) {
            notificacionDao.eliminarTodas()
            return emptyList()
        }
        val remotas = api.obtenerNotificaciones(token).map { it.toDomain() }
        notificacionDao.insertarTodas(remotas.map { it.toEntity() })
        notificacionDao.eliminarExcepto(remotas.map { it.id })
        if (!registroMostradas.yaInicializado(usuarioId)) {
            registroMostradas.marcarMostradas(usuarioId, remotas.map { it.id })
            registroMostradas.marcarInicializado(usuarioId)
            return emptyList()
        }
        val nuevas = remotas.filter {
            !it.leida && !registroMostradas.fueMostrada(usuarioId, it.id)
        }
        if (nuevas.isNotEmpty()) {
            registroMostradas.marcarMostradas(usuarioId, nuevas.map { it.id })
        }
        return nuevas
    }

    suspend fun marcarComoLeida(id: String) = operar { token, usuarioId ->
        api.marcarNotificacionesLeidas(token, "eq.$usuarioId", "eq.$id")
        registroMostradas.marcarMostradas(usuarioId, listOf(id))
    }

    suspend fun marcarTodasComoLeidas() = operar { token, usuarioId ->
        api.marcarNotificacionesLeidas(token, "eq.$usuarioId", null)
    }

    suspend fun eliminar(id: String) = operar { token, usuarioId ->
        api.eliminarNotificaciones(token, "eq.$usuarioId", "eq.$id")
        registroMostradas.marcarMostradas(usuarioId, listOf(id))
        notificacionDao.eliminarPorId(id)
    }

    suspend fun eliminarTodas() = operar { token, usuarioId ->
        api.eliminarNotificaciones(token, "eq.$usuarioId", null)
        notificacionDao.eliminarTodas()
    }

    suspend fun limpiarLocal() {
        notificacionDao.eliminarTodas()
    }

    private suspend fun operar(accion: suspend (token: String, usuarioId: String) -> Unit) {
        val token = autenticacion.tokenObligatorio()
        accion(token, checkNotNull(autenticacion.sesion()).usuarioId)
        try {
            sincronizar()
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
        }
    }
}
