@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.appcimuc.viewmodel

import androidx.datastore.preferences.core.preferencesOf
import androidx.lifecycle.SavedStateHandle
import com.example.appcimuc.repository.DataStoreFalso
import com.example.appcimuc.repository.DataStoreFalso.Companion.ANIO
import com.example.appcimuc.repository.DataStoreFalso.Companion.CATEGORIA
import com.example.appcimuc.repository.DataStoreFalso.Companion.RECORDAR
import com.example.appcimuc.repository.PreferenciasFiltrosRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class MainViewModelTest {
    private fun TestScope.vm(store: DataStoreFalso?, handle: SavedStateHandle = SavedStateHandle()) =
        MainViewModel(preferenciasRepository = store?.let(::PreferenciasFiltrosRepository),
            preferenciasScope = this, savedStateHandle = handle)

    private fun MainViewModel.ids() = explorarUiState.value.proyectos.map { it.id }

    @Test fun estadoInicialDerivadoDelCatalogoSinPreferencias() = runTest {
        val vm = vm(null)
        assertEquals(listOf("proy-energia", "proy-mezclas"), vm.destacados.map { it.id })
        assertEquals(listOf(2026, 2025), vm.explorarUiState.value.anios)
        assertEquals(listOf("cat-materiales", "cat-procesos"), vm.explorarUiState.value.categorias.map { it.id })
        assertEquals(3, vm.explorarUiState.value.cantidadResultados)
        val pref = vm.preferenciasFiltrosUiState.value
        assertFalse(pref.cargando); assertFalse(pref.disponible)
        assertTrue(pref.error!!.contains("solo en esta sesión"))
        // Sin repositorio no hay escritura ni recarga posible; los filtros de sesión siguen funcionando.
        vm.cambiarRecordarFiltros(true); vm.reintentarPreferencias()
        assertFalse(vm.preferenciasFiltrosUiState.value.recordar)
        vm.seleccionarAnio(2025)
        assertEquals(listOf("proy-reciclaje"), vm.ids())
    }

    @Test fun restauraFiltrosRecordadosValidosSinEscribirAlCargar() = runTest {
        val store = DataStoreFalso(preferencesOf(RECORDAR to true, CATEGORIA to "cat-materiales", ANIO to 2026))
        val vm = vm(store)
        assertTrue(vm.preferenciasFiltrosUiState.value.cargando)
        advanceUntilIdle()
        assertEquals(listOf("proy-mezclas"), vm.ids())
        assertEquals(PreferenciasFiltrosUiState(recordar = true, cargando = false, disponible = true),
            vm.preferenciasFiltrosUiState.value)
        assertEquals(0, store.escrituras)
    }

    @Test fun filtrosGuardadosObsoletosVuelvenATodos() = runTest {
        val store = DataStoreFalso(preferencesOf(RECORDAR to true, CATEGORIA to "cat-inexistente", ANIO to 1999))
        val vm = vm(store); advanceUntilIdle()
        assertNull(vm.explorarUiState.value.categoriaId)
        assertNull(vm.explorarUiState.value.anio)
        assertEquals(3, vm.ids().size)
    }

    @Test fun tareaRestauradaPrevaleceSobrePreferenciaPersistente() = runTest {
        val handle = SavedStateHandle()
        val primera = vm(null, handle)
        primera.seleccionarTipo(TipoContenido.CAPACIDADES); primera.buscar("modelado")
        // Tarea restaurada con filtros de proyecto en Todos: el disco no debe imponer cat-procesos.
        val store = DataStoreFalso(preferencesOf(RECORDAR to true, CATEGORIA to "cat-procesos"))
        val restaurada = vm(store, handle); advanceUntilIdle()
        val estado = restaurada.explorarUiState.value
        assertEquals(TipoContenido.CAPACIDADES, estado.tipo)
        assertEquals("modelado", estado.texto)
        assertEquals(listOf("cap-modelado"), estado.capacidades.map { it.id })
        assertNull(estado.categoriaId)
        assertTrue(restaurada.preferenciasFiltrosUiState.value.recordar)
    }

    @Test fun edicionAntesDeLeerConservaSesionYPersisteSiRecordar() = runTest {
        val store = DataStoreFalso(preferencesOf(RECORDAR to true, CATEGORIA to "cat-materiales"))
            .apply { pausaLectura = CompletableDeferred() }
        val vm = vm(store); runCurrent()
        vm.seleccionarCategoria("cat-procesos")
        store.pausaLectura!!.complete(Unit); advanceUntilIdle()
        assertEquals("cat-procesos", vm.explorarUiState.value.categoriaId)
        assertEquals(1, store.escrituras)
        assertEquals("cat-procesos", store.actual[CATEGORIA])
    }

    @Test fun errorDeLecturaSePuedeReintentar() = runTest {
        val store = DataStoreFalso(preferencesOf(RECORDAR to true, ANIO to 2025)).apply { fallarLectura = true }
        val vm = vm(store); advanceUntilIdle()
        val conError = vm.preferenciasFiltrosUiState.value
        assertFalse(conError.cargando); assertFalse(conError.disponible)
        assertTrue(conError.error!!.contains("No se pudieron leer"))
        // No disponible: activar recordar no intenta escribir.
        vm.cambiarRecordarFiltros(true); advanceUntilIdle()
        assertEquals(0, store.escrituras)
        store.fallarLectura = false
        vm.reintentarPreferencias(); advanceUntilIdle()
        assertNull(vm.preferenciasFiltrosUiState.value.error)
        assertEquals(listOf("proy-reciclaje"), vm.ids())
    }

    @Test fun activarRecordarPersisteYLosCambiosSeGuardanHastaDesactivar() = runTest {
        val store = DataStoreFalso()
        val vm = vm(store); advanceUntilIdle()
        vm.seleccionarCategoria("cat-materiales"); advanceUntilIdle()
        assertEquals(0, store.escrituras) // recordar desactivado: solo sesión
        vm.cambiarRecordarFiltros(true); advanceUntilIdle()
        assertEquals(true, store.actual[RECORDAR]); assertEquals("cat-materiales", store.actual[CATEGORIA])
        vm.seleccionarAnio(2025); advanceUntilIdle()
        assertEquals(2025, store.actual[ANIO])
        vm.cambiarRecordarFiltros(false); advanceUntilIdle()
        assertEquals(false, store.actual[RECORDAR]); assertNull(store.actual[CATEGORIA]); assertNull(store.actual[ANIO])
        assertFalse(vm.preferenciasFiltrosUiState.value.recordar)
        // La sesión conserva los filtros aunque ya no se recuerden.
        assertEquals(listOf("proy-reciclaje"), vm.ids())
    }

    @Test fun falloDeGuardadoNoConfirmaYReintentoUsaFiltrosActuales() = runTest {
        val store = DataStoreFalso().apply { fallarEscritura = true }
        val vm = vm(store); advanceUntilIdle()
        vm.cambiarRecordarFiltros(true); advanceUntilIdle()
        val estado = vm.preferenciasFiltrosUiState.value
        assertFalse(estado.recordar); assertFalse(estado.guardando)
        assertTrue(estado.error!!.contains("No se pudieron guardar"))
        // Sin confirmación previa no hay escrituras implícitas al cambiar filtros.
        store.fallarEscritura = false
        vm.seleccionarAnio(2026); advanceUntilIdle()
        assertEquals(0, store.escrituras)
        vm.reintentarPreferencias(); advanceUntilIdle()
        assertEquals(1, store.escrituras)
        assertEquals(2026, store.actual[ANIO])
        assertTrue(vm.preferenciasFiltrosUiState.value.recordar)
        assertNull(vm.preferenciasFiltrosUiState.value.error)
    }

    @Test fun duranteGuardadoSeBloqueanFiltrosDeProyectosPeroNoOtrasBusquedas() = runTest {
        val store = DataStoreFalso().apply { pausaEscritura = CompletableDeferred() }
        val vm = vm(store); advanceUntilIdle()
        vm.cambiarRecordarFiltros(true); runCurrent()
        assertTrue(vm.preferenciasFiltrosUiState.value.guardando)
        vm.seleccionarCategoria("cat-procesos"); vm.seleccionarAnio(2025); vm.limpiarExplorar()
        vm.reintentarPreferencias(); vm.cambiarRecordarFiltros(false)
        assertNull(vm.explorarUiState.value.categoriaId); assertNull(vm.explorarUiState.value.anio)
        vm.seleccionarTipo(TipoContenido.INTEGRANTES); vm.buscar("ana"); vm.limpiarExplorar()
        assertEquals("", vm.explorarUiState.value.texto)
        store.pausaEscritura!!.complete(Unit); advanceUntilIdle()
        assertEquals(1, store.escrituras)
        assertTrue(vm.preferenciasFiltrosUiState.value.recordar)
    }

    @Test fun busquedaPorTipoFiltrosInvalidosYLimpiezaAislada() = runTest {
        val vm = vm(null)
        vm.buscar("  MATERIALES   reciclados ")
        assertEquals(listOf("proy-reciclaje"), vm.ids())
        vm.seleccionarTipo(TipoContenido.CAPACIDADES)
        vm.seleccionarCategoria("cat-procesos"); vm.seleccionarAnio(2026) // ignorados fuera de Proyectos
        vm.buscar("x".repeat(600))
        assertEquals(ClavesExplorarGuardado.MAX_CONSULTA, vm.explorarUiState.value.texto.length)
        assertEquals(0, vm.explorarUiState.value.cantidadResultados)
        assertFalse(vm.explorarUiState.value.catalogoVacio)
        vm.limpiarExplorar()
        assertEquals("", vm.explorarUiState.value.textoCapacidades)
        vm.seleccionarTipo(TipoContenido.PROYECTOS)
        assertNull(vm.explorarUiState.value.categoriaId)
        assertEquals("  MATERIALES   reciclados ", vm.explorarUiState.value.texto) // otra pestaña intacta
        vm.seleccionarCategoria("cat-inexistente"); vm.seleccionarAnio(1990)
        assertNull(vm.explorarUiState.value.categoriaId); assertNull(vm.explorarUiState.value.anio)
        vm.seleccionarCategoria("cat-materiales"); vm.seleccionarAnio(2025)
        assertTrue(vm.explorarUiState.value.tieneBusquedaOFiltros)
        vm.limpiarExplorar()
        val limpio = vm.explorarUiState.value
        assertFalse(limpio.tieneBusquedaOFiltros)
        assertEquals(3, limpio.cantidadResultados)
    }

    @Test fun consultasDelCatalogoToleranIdsDesconocidos() = runTest {
        val vm = vm(null)
        assertEquals("cat-procesos", vm.proyecto("proy-energia")!!.categoriaId)
        assertEquals("Procesos", vm.categoria("cat-procesos")!!.nombre)
        assertEquals(listOf("int-ana", "int-luis"), vm.integrantes("proy-reciclaje").map { it.id })
        assertEquals(listOf("cap-ensayos", "cap-modelado"), vm.capacidades("proy-mezclas").map { it.id })
        assertEquals(listOf("proy-reciclaje", "proy-energia"), vm.proyectosDeIntegrante("int-luis").map { it.id })
        assertEquals(listOf("proy-energia", "proy-mezclas"), vm.proyectosDeCapacidad("cap-modelado").map { it.id })
        assertNull(vm.proyecto("nope")); assertNull(vm.integrante("nope")); assertNull(vm.capacidad("nope"))
        assertTrue(vm.integrantes("nope").isEmpty()); assertTrue(vm.capacidades("nope").isEmpty())
        assertTrue(vm.recursos("nope").isEmpty())
        assertEquals("int-ana", vm.integrante("int-ana")!!.id)
        assertEquals("cap-ensayos", vm.capacidad("cap-ensayos")!!.id)
    }
}
