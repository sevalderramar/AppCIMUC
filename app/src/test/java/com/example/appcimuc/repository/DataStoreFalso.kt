package com.example.appcimuc.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException

// Doble de prueba en memoria: permite fallos y pausas deterministas sin archivos ni Android.
class DataStoreFalso(inicial: Preferences = emptyPreferences()) : DataStore<Preferences> {
    var actual: Preferences = inicial
    var fallarLectura = false
    var fallarEscritura = false
    var pausaLectura: CompletableDeferred<Unit>? = null
    var pausaEscritura: CompletableDeferred<Unit>? = null
    var lecturas = 0
    var escrituras = 0

    override val data: Flow<Preferences> = flow {
        lecturas++
        pausaLectura?.await()
        if (fallarLectura) throw IOException("lectura simulada fallida")
        emit(actual)
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        pausaEscritura?.await()
        if (fallarEscritura) throw IOException("escritura simulada fallida")
        escrituras++
        return transform(actual).also { actual = it }
    }

    // Nombres del archivo filtros_proyectos (contrato de persistencia de PreferenciasFiltrosRepository).
    companion object {
        val RECORDAR = booleanPreferencesKey("recordar_filtros_proyectos")
        val CATEGORIA = stringPreferencesKey("categoria_proyecto")
        val ANIO = intPreferencesKey("anio_proyecto")
    }
}
