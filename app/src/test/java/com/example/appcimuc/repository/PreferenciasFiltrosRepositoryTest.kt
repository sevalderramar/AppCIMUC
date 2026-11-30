package com.example.appcimuc.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.preferencesOf
import com.example.appcimuc.model.PreferenciasFiltrosProyectos
import com.example.appcimuc.repository.DataStoreFalso.Companion.ANIO
import com.example.appcimuc.repository.DataStoreFalso.Companion.CATEGORIA
import com.example.appcimuc.repository.DataStoreFalso.Companion.RECORDAR
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class PreferenciasFiltrosRepositoryTest {
    @get:Rule val carpeta = TemporaryFolder()

    // DataStore real sobre archivo temporal; se cierra antes de abrir otra instancia del mismo archivo.
    private fun <T> conArchivo(archivo: File, bloque: suspend (PreferenciasFiltrosRepository) -> T): T {
        val trabajo = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + trabajo)
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope) { archivo }
            return runBlocking { bloque(PreferenciasFiltrosRepository(store)) }
        } finally {
            runBlocking { trabajo.cancelAndJoin() }
        }
    }

    @Test fun archivoNuevoDevuelveValoresPorDefecto() {
        val archivo = File(carpeta.root, "vacio.preferences_pb")
        assertEquals(PreferenciasFiltrosProyectos(), conArchivo(archivo) { it.leer() })
    }

    @Test fun guardarPersisteEntreInstanciasYReemplazaFiltrosAnteriores() {
        val archivo = File(carpeta.root, "filtros.preferences_pb")
        conArchivo(archivo) { it.guardar(PreferenciasFiltrosProyectos(true, "cat-materiales", 2025)) }
        assertEquals(PreferenciasFiltrosProyectos(true, "cat-materiales", 2025), conArchivo(archivo) { it.leer() })
        // Un filtro en Todos elimina el valor previo en lugar de conservarlo.
        conArchivo(archivo) { it.guardar(PreferenciasFiltrosProyectos(true, null, 2026)) }
        assertEquals(PreferenciasFiltrosProyectos(true, null, 2026), conArchivo(archivo) { it.leer() })
    }

    @Test fun desactivarRecordarBorraLosFiltrosDelArchivo() = runBlocking {
        val store = DataStoreFalso()
        val repo = PreferenciasFiltrosRepository(store)
        repo.guardar(PreferenciasFiltrosProyectos(true, "cat-procesos", 2026))
        repo.guardar(PreferenciasFiltrosProyectos(false, "cat-procesos", 2026))
        assertEquals(false, store.actual[RECORDAR])
        assertNull(store.actual[CATEGORIA]); assertNull(store.actual[ANIO])
        assertEquals(PreferenciasFiltrosProyectos(false, null, null), repo.leer())
    }

    @Test fun filtrosSinRecordarNoSeExponenAlLeer() = runBlocking {
        val store = DataStoreFalso(preferencesOf(RECORDAR to false, CATEGORIA to "cat-procesos", ANIO to 2026))
        assertEquals(PreferenciasFiltrosProyectos(false, null, null), PreferenciasFiltrosRepository(store).leer())
        val sinClave = DataStoreFalso(preferencesOf(CATEGORIA to "cat-procesos"))
        assertEquals(PreferenciasFiltrosProyectos(), PreferenciasFiltrosRepository(sinClave).leer())
    }

    @Test fun erroresDeLecturaYEscrituraSePropaganSinSimularExito() {
        val store = DataStoreFalso().apply { fallarLectura = true; fallarEscritura = true }
        val repo = PreferenciasFiltrosRepository(store)
        assertThrows(IOException::class.java) { runBlocking { repo.leer() } }
        assertThrows(IOException::class.java) { runBlocking { repo.guardar(PreferenciasFiltrosProyectos(true)) } }
        assertEquals(0, store.escrituras)
    }
}
