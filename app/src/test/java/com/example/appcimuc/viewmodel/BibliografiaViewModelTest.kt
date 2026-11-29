@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.*
import com.example.appcimuc.repository.BibliografiaRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class BibliografiaViewModelTest {
    private class Repo(var respuesta: ResultadoBibliografia) : BibliografiaRepository {
        var llamadas = 0
        var espera: CompletableDeferred<Unit>? = null
        override suspend fun consultar(): ResultadoBibliografia {
            llamadas++; espera?.await(); return respuesta
        }
    }
    private val publicaciones = listOf(PublicacionExterna("Cross Laminated Timber", 2021, "10.4324/9781003108597"))

    @Test fun cargaSinConfirmacionPrematuraYSinConsultasPorRecomposicion() = runTest {
        val repo = Repo(ResultadoBibliografia.Exito(publicaciones)).apply { espera = CompletableDeferred() }
        val vm = BibliografiaViewModel(repo, this, { testScheduler.currentTime })
        vm.iniciar(); vm.iniciar(); vm.reintentar(); runCurrent()
        assertTrue(vm.uiState.value.cargando)
        assertFalse(vm.uiState.value.consultado)
        assertTrue(vm.uiState.value.publicaciones.isEmpty())
        assertEquals(1, repo.llamadas)
        repo.espera!!.complete(Unit); advanceUntilIdle()
        assertFalse(vm.uiState.value.cargando)
        assertEquals(publicaciones, vm.uiState.value.publicaciones)
        repeat(5) { vm.iniciar(); vm.reintentar() }; advanceUntilIdle()
        assertEquals(1, repo.llamadas)
        assertEquals(publicaciones, vm.uiState.value.publicaciones)
    }

    @Test fun vacioEsEstadoSinError() = runTest {
        val vm = BibliografiaViewModel(Repo(ResultadoBibliografia.Exito(emptyList())), this)
        vm.iniciar(); advanceUntilIdle()
        assertTrue(vm.uiState.value.consultado)
        assertFalse(vm.uiState.value.cargando)
        assertNull(vm.uiState.value.error)
        assertTrue(vm.uiState.value.publicaciones.isEmpty())
        assertFalse(vm.uiState.value.puedeReintentar)
    }

    @Test fun desconexionConservaErrorHastaReintentoManual() = runTest {
        val repo = Repo(ResultadoBibliografia.Fallo(ErrorBibliografia.CONEXION, esperaMillis = 1000))
        val vm = BibliografiaViewModel(repo, this, { testScheduler.currentTime })
        vm.iniciar(); runCurrent()
        assertEquals(ErrorBibliografia.CONEXION, vm.uiState.value.error)
        assertFalse(vm.uiState.value.puedeReintentar)
        vm.reintentar(); runCurrent(); assertEquals(1, repo.llamadas)
        repo.respuesta = ResultadoBibliografia.Exito(publicaciones)
        advanceTimeBy(1000); runCurrent()
        assertTrue(vm.uiState.value.puedeReintentar)
        vm.iniciar(); runCurrent(); assertEquals(1, repo.llamadas)
        vm.reintentar(); vm.reintentar(); advanceUntilIdle()
        assertEquals(2, repo.llamadas)
        assertEquals(publicaciones, vm.uiState.value.publicaciones)
        assertNull(vm.uiState.value.error)
    }

    @Test fun limite429CuentaEsperaEIndicaCuandoSinReintentoAutomatico() = runTest {
        val repo = Repo(ResultadoBibliografia.Fallo(ErrorBibliografia.LIMITE, 429, 2500))
        val vm = BibliografiaViewModel(repo, this, { testScheduler.currentTime }, { 10_000 })
        vm.iniciar(); runCurrent()
        assertEquals(3, vm.uiState.value.esperaSegundos)
        assertEquals(12_500L, vm.uiState.value.reintentoDesdeEpoch)
        assertEquals(429, vm.uiState.value.codigoHttp)
        advanceTimeBy(2000); runCurrent()
        assertEquals(1, vm.uiState.value.esperaSegundos)
        vm.reintentar(); runCurrent(); assertEquals(1, repo.llamadas)
        advanceTimeBy(500); runCurrent()
        assertTrue(vm.uiState.value.puedeReintentar)
        assertEquals(1, repo.llamadas)
        vm.reintentar(); runCurrent(); assertEquals(2, repo.llamadas)
        advanceUntilIdle()
    }

    @Test fun distingueHttpMalformadoYEsperaDeOtraEntrada() = runTest {
        for (tipo in listOf(ErrorBibliografia.HTTP, ErrorBibliografia.RESPUESTA_INVALIDA, ErrorBibliografia.ESPERA)) {
            val repo = Repo(ResultadoBibliografia.Fallo(tipo, if (tipo == ErrorBibliografia.HTTP) 500 else null))
            val vm = BibliografiaViewModel(repo, this)
            vm.iniciar(); advanceUntilIdle()
            assertEquals(tipo, vm.uiState.value.error)
            assertTrue(vm.uiState.value.puedeReintentar)
            assertTrue(vm.uiState.value.publicaciones.isEmpty())
        }
    }
}
