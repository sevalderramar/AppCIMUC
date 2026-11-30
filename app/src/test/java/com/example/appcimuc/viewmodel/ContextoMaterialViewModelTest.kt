@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.appcimuc.viewmodel

import androidx.lifecycle.ViewModel
import com.example.appcimuc.model.*
import com.example.appcimuc.repository.ContextoMaterialRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class ContextoMaterialViewModelTest {
    private val contexto = ContextoMaterial("Particle board", "Wood chips.", FuenteContextoMaterial.ARTICULO_URL)
    private class Repo(var resultado: ResultadoContextoMaterial) : ContextoMaterialRepository {
        var llamadas = 0
        var pausa: CompletableDeferred<Unit>? = null
        override suspend fun consultar(): ResultadoContextoMaterial {
            llamadas++; pausa?.await(); return resultado
        }
    }

    @Test fun inicioNoConsultaYSoloPulsacionCargaSinDuplicados() = runTest {
        val repo = Repo(ResultadoContextoMaterial.Exito(contexto)).apply { pausa = CompletableDeferred() }
        val vm = ContextoMaterialViewModel(repo, this)
        runCurrent(); assertEquals(0, repo.llamadas); assertTrue(vm.uiState.value.puedeConsultar)
        vm.consultar(); vm.consultar()
        assertTrue(vm.uiState.value.cargando); assertFalse(vm.uiState.value.puedeConsultar)
        runCurrent(); assertEquals(1, repo.llamadas)
        repo.pausa!!.complete(Unit); advanceUntilIdle()
        assertEquals(contexto, vm.uiState.value.contexto); assertNull(vm.uiState.value.error)
        repeat(3) { vm.uiState.value }; runCurrent()
        assertEquals(1, repo.llamadas)
    }

    @Test fun conexionConservaErrorHastaReintentoManualYLimpiaResultadoAlConsultar() = runTest {
        val repo = Repo(ResultadoContextoMaterial.Exito(contexto))
        val vm = ContextoMaterialViewModel(repo, this)
        vm.consultar(); advanceUntilIdle()
        repo.resultado = ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.CONEXION)
        vm.consultar(); assertNull(vm.uiState.value.contexto); advanceUntilIdle()
        assertEquals(ErrorContextoMaterial.CONEXION, vm.uiState.value.error)
        repo.resultado = ResultadoContextoMaterial.Exito(contexto)
        advanceTimeBy(10_000); runCurrent()
        assertEquals(2, repo.llamadas); assertEquals(ErrorContextoMaterial.CONEXION, vm.uiState.value.error)
        vm.consultar(); advanceUntilIdle()
        assertEquals(3, repo.llamadas); assertEquals(contexto, vm.uiState.value.contexto)
    }

    @Test fun retryAfterCuentaEsperaSinReintentarAlVencer() = runTest {
        val repo = Repo(ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.HTTP, 429, 2500))
        val vm = ContextoMaterialViewModel(repo, this, { testScheduler.currentTime })
        vm.consultar(); runCurrent()
        assertEquals(3L, vm.uiState.value.esperaSegundos)
        assertFalse(vm.uiState.value.puedeConsultar)
        vm.consultar(); advanceTimeBy(2000); runCurrent()
        assertEquals(1, repo.llamadas); assertEquals(1L, vm.uiState.value.esperaSegundos)
        advanceTimeBy(500); runCurrent()
        assertTrue(vm.uiState.value.puedeConsultar); assertEquals(1, repo.llamadas)
        repo.resultado = ResultadoContextoMaterial.Exito(contexto)
        vm.consultar(); advanceUntilIdle(); assertEquals(2, repo.llamadas)
    }

    @Test fun erroresDiferenciadosYMensajesDerivadosNoConfirmanExito() = runTest {
        assertNull(mensajeContextoMaterial(ContextoMaterialUiState()))
        val mensajes = mutableSetOf<String>()
        for (tipo in ErrorContextoMaterial.entries) {
            val vm = ContextoMaterialViewModel(Repo(ResultadoContextoMaterial.Fallo(tipo, 503, -1)), this)
            vm.consultar(); advanceUntilIdle()
            assertNull(vm.uiState.value.contexto); assertEquals(tipo, vm.uiState.value.error)
            mensajes += requireNotNull(mensajeContextoMaterial(vm.uiState.value))
            assertTrue(vm.uiState.value.puedeConsultar)
        }
        assertEquals(4, mensajes.size)
        assertEquals(0L, segundosContexto(0))
        assertEquals(1L, segundosContexto(1))
        assertEquals(2L, segundosContexto(2000))
        assertEquals(Long.MAX_VALUE / 1000 + 1, segundosContexto(Long.MAX_VALUE))
    }

    @Test fun cancelacionRestauraEstadoYSePropaga() = runTest {
        val tarea = Job()
        val repo = Repo(ResultadoContextoMaterial.Exito(contexto)).apply { pausa = CompletableDeferred() }
        val vm = ContextoMaterialViewModel(repo, CoroutineScope(backgroundScope.coroutineContext + tarea))
        vm.consultar(); runCurrent(); assertTrue(vm.uiState.value.cargando)
        tarea.cancel(); runCurrent()
        assertEquals(ContextoMaterialUiState(), vm.uiState.value)
    }

    @Test fun fabricaSoloCreaViewModelEsperadoSinConsulta() {
        assertNotNull(ContextoMaterialViewModel.factory.create(ContextoMaterialViewModel::class.java))
        class Otro : ViewModel()
        assertThrows(IllegalArgumentException::class.java) { ContextoMaterialViewModel.factory.create(Otro::class.java) }
    }
}
