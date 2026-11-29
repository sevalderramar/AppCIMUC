@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.*
import com.example.appcimuc.repository.PostulacionesRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class ParticipacionRemotaViewModelTest {
    private val id = "4534e91d-2e66-4c0b-8d86-edb55eff1fa0"
    private class Repo(val accion: suspend (CrearSolicitudDto) -> ResultadoPostulacion) : PostulacionesRepository {
        val enviados = mutableListOf<CrearSolicitudDto>()
        override suspend fun crear(solicitud: CrearSolicitudDto): ResultadoPostulacion {
            enviados += solicitud
            return accion(solicitud)
        }
    }
    private fun llenar(vm: ParticipacionViewModel, tipo: TipoParticipacion = TipoParticipacion.POSTULACION) {
        vm.abrir(tipo)
        vm.cambiar(tipo, CampoParticipacion.NOMBRE, " Persona ficticia ")
        vm.cambiar(tipo, CampoParticipacion.CORREO, "demo@example.test")
        if (tipo == TipoParticipacion.POSTULACION) {
            vm.cambiar(tipo, CampoParticipacion.INSTITUCION, " Institución ficticia ")
            vm.cambiar(tipo, CampoParticipacion.MOTIVACION, " Motivo ficticio ")
        } else {
            vm.cambiar(tipo, CampoParticipacion.ASUNTO, "Asunto ficticio")
            vm.cambiar(tipo, CampoParticipacion.INFORMACION, "Información ficticia")
        }
    }

    @Test fun validaAntesDeLlamarAlRepositorio() = runTest {
        val repo = Repo { ResultadoPostulacion.Registrada(id) }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = this)
        vm.abrir(TipoParticipacion.POSTULACION)
        assertFalse(vm.enviar(TipoParticipacion.POSTULACION))
        assertEquals(4, vm.uiState.value.postulacion.errores.size)
        assertEquals(0, repo.enviados.size)
        llenar(vm)
        vm.cambiar(TipoParticipacion.POSTULACION, CampoParticipacion.NOMBRE, "a".repeat(121))
        assertFalse(vm.enviar(TipoParticipacion.POSTULACION))
        assertTrue(vm.uiState.value.postulacion.errores.containsKey(CampoParticipacion.NOMBRE))
        assertEquals(0, repo.enviados.size)
    }

    @Test fun soloConfirmaCuandoElRepositorioConfirmaRegistro() = runTest {
        val respuesta = CompletableDeferred<ResultadoPostulacion>()
        val repo = Repo { respuesta.await() }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = this)
        llenar(vm)
        assertTrue(vm.enviar(TipoParticipacion.POSTULACION))
        assertTrue(vm.uiState.value.postulacion.enviando)
        assertEquals(ModalParticipacion.POSTULACION, vm.uiState.value.modal)
        runCurrent()
        assertEquals("proy-energia", repo.enviados.single().proyectoId)
        assertEquals("Persona ficticia", repo.enviados.single().nombre)
        respuesta.complete(ResultadoPostulacion.Registrada(id)); advanceUntilIdle()
        assertEquals(ModalParticipacion.EXITO_POSTULACION, vm.uiState.value.modal)
        assertEquals(id, vm.uiState.value.solicitudRegistradaId)
        assertEquals(FormularioParticipacion(), vm.uiState.value.postulacion)
        assertEquals(2, vm.uiState.value.proyecto?.cuposDisponibles)
    }

    @Test fun bloqueaEnviosSimultaneosEdicionYCierreMientrasEspera() = runTest {
        val respuesta = CompletableDeferred<ResultadoPostulacion>()
        val repo = Repo { respuesta.await() }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = this)
        llenar(vm)
        val campos = vm.uiState.value.postulacion.valores
        assertTrue(vm.enviar(TipoParticipacion.POSTULACION))
        assertFalse(vm.enviar(TipoParticipacion.POSTULACION))
        runCurrent()
        vm.cambiar(TipoParticipacion.POSTULACION, CampoParticipacion.NOMBRE, "Otro")
        vm.cerrar()
        assertEquals(ModalParticipacion.POSTULACION, vm.uiState.value.modal)
        assertTrue(vm.uiState.value.postulacion.enviando)
        assertEquals(campos, vm.uiState.value.postulacion.valores)
        assertEquals(1, repo.enviados.size)
        respuesta.complete(ResultadoPostulacion.Registrada(id)); advanceUntilIdle()
        vm.cerrar()
        assertEquals(ModalParticipacion.CERRADO, vm.uiState.value.modal)
        assertNull(vm.uiState.value.solicitudRegistradaId)
    }

    @Test fun conservaCamposMuestraErroresDelServidorYSoloReintentaManualmente() = runTest {
        var intento = 0
        val repo = Repo {
            if (++intento == 1) ResultadoPostulacion.Fallo("Revisa los datos.", mapOf("nombre" to "Error de nombre del servidor", "desconocido" to "No aplicar"))
            else ResultadoPostulacion.Registrada(id)
        }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = this)
        llenar(vm)
        val campos = vm.uiState.value.postulacion.valores
        vm.enviar(TipoParticipacion.POSTULACION); advanceUntilIdle()
        assertEquals(campos, vm.uiState.value.postulacion.valores)
        assertFalse(vm.uiState.value.postulacion.enviando)
        assertEquals(ModalParticipacion.POSTULACION, vm.uiState.value.modal)
        assertEquals(mapOf(CampoParticipacion.NOMBRE to "Error de nombre del servidor"), vm.uiState.value.postulacion.errores)
        advanceUntilIdle(); assertEquals(1, repo.enviados.size)
        vm.enviar(TipoParticipacion.POSTULACION); advanceUntilIdle()
        assertEquals(2, repo.enviados.size)
        assertEquals(ModalParticipacion.EXITO_POSTULACION, vm.uiState.value.modal)
    }

    @Test fun excepcionNoBorraCamposNiConfirmaExito() = runTest {
        val repo = Repo { throw IOException("Fallo ficticio") }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = this)
        llenar(vm)
        val campos = vm.uiState.value.postulacion.valores
        vm.enviar(TipoParticipacion.POSTULACION); advanceUntilIdle()
        assertEquals(campos, vm.uiState.value.postulacion.valores)
        assertTrue(vm.uiState.value.postulacion.registroIncierto)
        assertFalse(vm.uiState.value.postulacion.enviando)
        assertEquals(ModalParticipacion.POSTULACION, vm.uiState.value.modal)
        assertEquals(1, repo.enviados.size)
    }

    @Test fun cancelacionDeScopeNoPrometeDeshacerRegistro() = runTest {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val repo = Repo { CompletableDeferred<ResultadoPostulacion>().await() }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = scope)
        llenar(vm); vm.enviar(TipoParticipacion.POSTULACION); runCurrent()
        scope.cancel(); runCurrent()
        assertTrue(vm.uiState.value.postulacion.registroIncierto)
        assertFalse(vm.uiState.value.postulacion.enviando)
        assertTrue(vm.uiState.value.postulacion.valores.isNotEmpty())
    }

    @Test fun aporteYSafSiguenSimuladosSinPostRemoto() = runTest {
        val repo = Repo { error("Aporte no debe llamar al backend") }
        val vm = ParticipacionViewModel("proy-energia", postulacionesRepository = repo, envioScope = this)
        llenar(vm, TipoParticipacion.APORTE)
        vm.seleccionarRespaldo(RespaldoLocal("content://ficticio/prueba", "ficticio.pdf"))
        vm.seleccionarRespaldo(null)
        assertEquals("ficticio.pdf", vm.uiState.value.aporte.respaldo?.nombre)
        assertTrue(vm.enviar(TipoParticipacion.APORTE))
        assertEquals(ModalParticipacion.EXITO_APORTE, vm.uiState.value.modal)
        assertNull(vm.uiState.value.aporte.respaldo)
        assertEquals(0, repo.enviados.size)
    }
}
