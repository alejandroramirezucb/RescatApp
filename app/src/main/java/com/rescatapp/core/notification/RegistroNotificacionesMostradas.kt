package com.rescatapp.core.notification

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

interface RegistroNotificacionesMostradas {
    fun yaInicializado(usuarioId: String): Boolean

    fun marcarInicializado(usuarioId: String)

    fun fueMostrada(usuarioId: String, notificacionId: String): Boolean

    fun marcarMostradas(usuarioId: String, ids: Collection<String>)
}

@Singleton
class RegistroNotificacionesPreferencias @Inject constructor(
    @param:ApplicationContext private val contexto: Context
) : RegistroNotificacionesMostradas {

    private val preferencias by lazy {
        contexto.getSharedPreferences(NOMBRE_PREFERENCIAS, Context.MODE_PRIVATE)
    }

    override fun yaInicializado(usuarioId: String): Boolean =
        preferencias.getBoolean(claveInit(usuarioId), false)

    override fun marcarInicializado(usuarioId: String) {
        preferencias.edit().putBoolean(claveInit(usuarioId), true).apply()
    }

    override fun fueMostrada(usuarioId: String, notificacionId: String): Boolean =
        obtenerIds(usuarioId).contains(notificacionId)

    override fun marcarMostradas(usuarioId: String, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val actualizadas = obtenerIds(usuarioId).toMutableSet().apply { addAll(ids) }
        preferencias.edit().putStringSet(claveIds(usuarioId), actualizadas).apply()
    }

    private fun obtenerIds(usuarioId: String): Set<String> =
        preferencias.getStringSet(claveIds(usuarioId), emptySet()).orEmpty()

    private fun claveInit(usuarioId: String) = "init_$usuarioId"

    private fun claveIds(usuarioId: String) = "ids_$usuarioId"

    private companion object {
        const val NOMBRE_PREFERENCIAS = "rescatapp_notificaciones_mostradas"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloNotificaciones {
    @Binds
    @Singleton
    abstract fun enlazarRegistroNotificaciones(
        implementacion: RegistroNotificacionesPreferencias
    ): RegistroNotificacionesMostradas
}
