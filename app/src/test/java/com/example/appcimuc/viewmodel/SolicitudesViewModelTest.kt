@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.*
import com.example.appcimuc.repository.GestionSolicitudesRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class SolicitudesViewModelTest {
    private val id = "4534e91d-2e66-4c0b-8d86-edb55eff1fa0"
    private fun dto(estado: String = "PENDIENTE", version: Long = 0) = SolicitudRespuestaDto(id, "proy-energia",
        "Persona ficticia", "demo@example.test", "Demo", "Motivo ficticio", estado,
        "2026-11-29T10:00:00Z", "2026-11-29T10:00:00Z", version)

    private inner class Repo : GestionSolicitudesRepository {
        var actual = dto()
        var fallo: ResultadoGestion.Fallo? = null
        var espera: CompletableDeferred<Unit>? = null
        var consultas = 0
        val paginas = mutableListOf<Int>()
        val editadas = mutableListOf<EditarSolicitudDto>()
        val canceladas = mutableListOf<Long>()
        val eliminadas = mutableListOf<Long>()
        override suspend fun listar(proyectoId: String, page: Int): ResultadoGestion<PaginaSolicitudesDto> {
            paginas += page
            return fallo ?: ResultadoGestion.Exito(PaginaSolicitudesDto(emptyList(), page, 20, 0, 0))
        }
        override suspend fun consultar(id: String): ResultadoGestion<SolicitudRespuestaDto> {
            consultas++
            return fallo ?: ResultadoGestion.Exito(actual)
        }
        override suspend fun editar(id: String, solicitud: EditarSolicitudDto): ResultadoGestion<SolicitudRespuestaDto> {
            editadas += solicitud
            espera?.await()
            return fallo ?: ResultadoGestion.Exito(actual.copy(nombre = solicitud.nombre, correo = solicitud.correo,
                institucion = solicitud.institucion, motivacion = solicitud.motivacion, version = solicitud.version + 1).also { actual = it })
        }
        override suspend fun cancelar(id: String, version: Long): ResultadoGestion<SolicitudRespuestaDto> {
            canceladas += version
            espera?.await()
            return fallo ?: ResultadoGestion.Exito(actual.copy(estado = "CANCELADA", version = version + 1).also { actual = it })
        }
        override suspend fun eliminar(id: String, version: Long): ResultadoGestion<Unit> {
            eliminadas += version
            espera?.await()
            return fallo ?: ResultadoGestion.Exito(Unit)
        }
    }

    @Test fun inicioUnaVezPaginacionYReintentoManual() = runTest {
        val repo = Repo()
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.iniciar(); vm.iniciar(); advanceUntilIdle()
        assertEquals(listOf(0), repo.paginas)
        repo.fallo = ResultadoGestion.Fallo("Sin conexión")
        vm.listar(1); advanceUntilIdle()
        assertNull(vm.uiState.value.pagina)
        assertEquals("Sin conexión", vm.uiState.value.error)
        repo.fallo = null; advanceUntilIdle()
        assertEquals(listOf(0, 1), repo.paginas)
        vm.listar(); advanceUntilIdle()
        assertEquals(listOf(0, 1, 1), repo.paginas)
    }

    @Test fun consultaAntesDeEditarValidaYEnviaVersionSinCambiarProyecto() = runTest {
        val repo = Repo()
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.guardar(); assertTrue(repo.editadas.isEmpty())
        vm.consultar(id); advanceUntilIdle()
        vm.cambiar(CampoParticipacion.NOMBRE, " "); vm.guardar(); advanceUntilIdle()
        assertTrue(repo.editadas.isEmpty())
        assertTrue(CampoParticipacion.NOMBRE in vm.uiState.value.formulario.errores)
        vm.cambiar(CampoParticipacion.NOMBRE, " Persona editada "); vm.guardar(); advanceUntilIdle()
        assertEquals("Persona editada", repo.editadas.single().nombre)
        assertEquals(0L, repo.editadas.single().version)
        assertEquals(1L, vm.uiState.value.detalle!!.version)
        assertEquals("proy-energia", vm.uiState.value.detalle!!.proyectoId)
    }

    @Test fun bloqueaPulsacionesEdicionConsultaYSalidaDuranteEscritura() = runTest {
        val repo = Repo().apply { espera = CompletableDeferred() }
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.consultar(id); advanceUntilIdle()
        vm.guardar(); vm.guardar(); runCurrent()
        vm.cambiar(CampoParticipacion.NOMBRE, "No debe cambiar")
        vm.listar(); vm.consultar(id); vm.pedirConfirmacion(ConfirmacionSolicitud.CANCELAR)
        assertTrue(vm.uiState.value.ocupado)
        assertEquals("Persona ficticia", vm.uiState.value.formulario.valores[CampoParticipacion.NOMBRE])
        assertNull(vm.uiState.value.confirmacion)
        assertEquals(1, repo.editadas.size)
        assertEquals(1, repo.consultas)
        assertTrue(repo.paginas.isEmpty())
        repo.espera!!.complete(Unit); advanceUntilIdle()
        assertFalse(vm.uiState.value.ocupado)
    }

    @Test fun conflictoConservaBorradorYBloqueaHastaConsultarNuevaVersion() = runTest {
        val repo = Repo()
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.consultar(id); advanceUntilIdle()
        vm.cambiar(CampoParticipacion.NOMBRE, "Borrador ficticio")
        repo.fallo = ResultadoGestion.Fallo("Conflicto", 409, requiereConsulta = true)
        vm.guardar(); advanceUntilIdle()
        assertEquals("Borrador ficticio", vm.uiState.value.formulario.valores[CampoParticipacion.NOMBRE])
        vm.guardar(); vm.pedirConfirmacion(ConfirmacionSolicitud.CANCELAR); advanceUntilIdle()
        assertEquals(1, repo.editadas.size)
        assertNull(vm.uiState.value.confirmacion)
        repo.fallo = null; repo.actual = dto(version = 5)
        vm.consultar(id); advanceUntilIdle()
        assertFalse(vm.uiState.value.requiereConsulta)
        assertEquals("Persona ficticia", vm.uiState.value.formulario.valores[CampoParticipacion.NOMBRE])
        vm.guardar(); advanceUntilIdle()
        assertEquals(5L, repo.editadas.last().version)
    }

    @Test fun error400MapeaCamposSinPerderBorradorYPermiteCorregir() = runTest {
        val repo = Repo()
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.consultar(id); advanceUntilIdle()
        repo.fallo = ResultadoGestion.Fallo("Datos inválidos", 400, mapOf("nombre" to "Revisar nombre", "ajeno" to "Ignorar"))
        vm.guardar(); advanceUntilIdle()
        assertEquals(mapOf(CampoParticipacion.NOMBRE to "Revisar nombre"), vm.uiState.value.formulario.errores)
        assertFalse(vm.uiState.value.requiereConsulta)
        assertEquals("Persona ficticia", vm.uiState.value.formulario.valores[CampoParticipacion.NOMBRE])
        repo.fallo = null; vm.cambiar(CampoParticipacion.NOMBRE, "Corrección ficticia"); vm.guardar(); advanceUntilIdle()
        assertEquals(2, repo.editadas.size)
    }

    @Test fun cancelarYEliminarRequierenConfirmacionYVersionActual() = runTest {
        val repo = Repo()
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.consultar(id); advanceUntilIdle()
        vm.confirmar(); vm.pedirConfirmacion(ConfirmacionSolicitud.ELIMINAR); vm.confirmar(); advanceUntilIdle()
        assertTrue(repo.canceladas.isEmpty()); assertTrue(repo.eliminadas.isEmpty())
        vm.pedirConfirmacion(ConfirmacionSolicitud.CANCELAR); vm.descartarConfirmacion(); vm.confirmar()
        assertTrue(repo.canceladas.isEmpty())
        vm.pedirConfirmacion(ConfirmacionSolicitud.CANCELAR); vm.confirmar(); vm.confirmar(); advanceUntilIdle()
        assertEquals(listOf(0L), repo.canceladas)
        assertEquals("CANCELADA", vm.uiState.value.detalle!!.estado)
        vm.guardar(); vm.cambiar(CampoParticipacion.NOMBRE, "No cambiar"); advanceUntilIdle()
        assertTrue(repo.editadas.isEmpty())
        vm.pedirConfirmacion(ConfirmacionSolicitud.ELIMINAR); vm.confirmar(); vm.confirmar(); advanceUntilIdle()
        assertEquals(listOf(1L), repo.eliminadas)
        assertNull(vm.uiState.value.seleccionId)
        assertEquals(listOf(0), repo.paginas)
        assertTrue(vm.uiState.value.aviso!!.contains("eliminada"))
    }

    @Test fun resultadoInciertoDeEliminarNoLoOcultaNiRepite() = runTest {
        val repo = Repo().apply { actual = dto("CANCELADA", 3) }
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.consultar(id); advanceUntilIdle()
        repo.fallo = ResultadoGestion.Fallo("Incierto", requiereConsulta = true)
        vm.pedirConfirmacion(ConfirmacionSolicitud.ELIMINAR); vm.confirmar(); advanceUntilIdle()
        assertEquals(id, vm.uiState.value.seleccionId)
        assertTrue(vm.uiState.value.requiereConsulta)
        assertNull(vm.uiState.value.aviso)
        vm.pedirConfirmacion(ConfirmacionSolicitud.ELIMINAR); vm.confirmar(); advanceUntilIdle()
        assertEquals(listOf(3L), repo.eliminadas)
    }

    @Test fun consulta404NoPermiteEscribirConDetalleAnterior() = runTest {
        val repo = Repo()
        val vm = SolicitudesViewModel("proy-energia", repo, this)
        vm.consultar(id); advanceUntilIdle()
        repo.fallo = ResultadoGestion.Fallo("Ya no existe", 404, requiereConsulta = true)
        vm.consultar(id); advanceUntilIdle()
        vm.guardar(); vm.pedirConfirmacion(ConfirmacionSolicitud.CANCELAR); vm.confirmar(); advanceUntilIdle()
        assertTrue(repo.editadas.isEmpty()); assertTrue(repo.canceladas.isEmpty())
        assertTrue(vm.uiState.value.requiereConsulta)
    }
}
