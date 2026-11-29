package com.example.appcimuc.participacion.service

import com.example.appcimuc.participacion.client.*
import com.example.appcimuc.participacion.dto.*
import com.example.appcimuc.participacion.model.*
import com.example.appcimuc.participacion.repository.SolicitudRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.ArgumentMatchers.any
import org.mockito.BDDMockito.given
import org.mockito.Mockito.*
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import java.util.Optional
import java.util.UUID

class SolicitudServiceTest {
    private val repo = mock(SolicitudRepository::class.java)
    private val catalogo = mock(CatalogoClient::class.java)
    private val service = SolicitudService(repo, catalogo)
    private val crear = CrearSolicitudRequest("proy-energia", " Persona ficticia ", "demo@example.test", " Institución ficticia ", " Motivo ficticio ")
    private fun entidad(estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE) = Solicitud(
        proyectoId = "proy-energia", nombre = "Persona ficticia", correo = "demo@example.test",
        institucion = "Institución ficticia", motivacion = "Motivo ficticio", estado = estado, version = 3)
    private fun guardarDoble() {
        given(repo.saveAndFlush(any(Solicitud::class.java))).willAnswer {
            it.getArgument<Solicitud>(0).apply { version = version?.plus(1) ?: 0 }
        }
    }
    private fun cargar(s: Solicitud) { given(repo.findById(s.id)).willReturn(Optional.of(s)) }
    private fun edicion(v: Long = 3) = EditarSolicitudRequest("Otra persona ficticia", "otra@example.test", "Otro ejemplo", "Otro motivo", v)

    @Test fun `crear consulta catalogo y controla identidad fechas estado version`() {
        given(catalogo.obtener("proy-energia")).willReturn(ProyectoCatalogoDto("proy-energia", true, 2))
        guardarDoble()
        val s = service.crear(crear)
        assertThat(s.nombre).isEqualTo("Persona ficticia")
        assertThat(s.estado).isEqualTo(EstadoSolicitud.PENDIENTE)
        assertThat(s.version).isZero()
        assertThat(s.actualizadaEn).isEqualTo(s.creadaEn)
        verify(catalogo).obtener("proy-energia")
        verifyNoMoreInteractions(catalogo) // No hay llamada para reservar/descontar cupos.
    }

    @ParameterizedTest
    @CsvSource("false,0", "false,2", "true,0", "true,-1", "true,null", "null,2", "null,null", nullValues = ["null"])
    fun `sin aceptacion explicita y cupos positivos no guarda`(acepta: Boolean?, cupos: Int?) {
        given(catalogo.obtener("proy-energia")).willReturn(ProyectoCatalogoDto("proy-energia", acepta, cupos))
        assertThrows(ProyectoNoElegible::class.java) { service.crear(crear) }
        verifyNoInteractions(repo)
    }
    @Test fun `catalogo inaccesible no guarda`() {
        given(catalogo.obtener("proy-energia")).willThrow(CatalogoNoDisponible())
        assertThrows(CatalogoNoDisponible::class.java) { service.crear(crear) }
        verifyNoInteractions(repo)
    }
    @Test fun `proyecto inexistente no guarda`() {
        given(catalogo.obtener("proy-energia")).willThrow(ProyectoNoElegible())
        assertThrows(ProyectoNoElegible::class.java) { service.crear(crear) }
        verifyNoInteractions(repo)
    }
    @Test fun `consulta inexistente`() {
        val id = UUID.randomUUID()
        given(repo.findById(id)).willReturn(Optional.empty())
        assertThrows(SolicitudNoEncontrada::class.java) { service.obtener(id) }
    }
    @Test fun `edicion completa conserva proyecto identidad fecha original`() {
        val s = entidad(); cargar(s); guardarDoble()
        val fecha = s.creadaEn
        val dto = service.editar(s.id, edicion())
        assertThat(dto.nombre).isEqualTo("Otra persona ficticia")
        assertThat(dto.proyectoId).isEqualTo("proy-energia")
        assertThat(dto.id).isEqualTo(s.id)
        assertThat(dto.creadaEn).isEqualTo(fecha)
        assertThat(dto.version).isEqualTo(4)
        verifyNoInteractions(catalogo)
    }
    @Test fun `version vieja impide editar cancelar y eliminar`() {
        val s = entidad(); cargar(s)
        assertThrows(ConflictoSolicitud::class.java) { service.editar(s.id, edicion(2)) }
        assertThrows(ConflictoSolicitud::class.java) { service.cancelar(s.id, CambiarEstadoRequest(EstadoSolicitud.CANCELADA, 2)) }
        assertThrows(ConflictoSolicitud::class.java) { service.eliminar(s.id, 2) }
        verify(repo, never()).saveAndFlush(any(Solicitud::class.java))
        verify(repo, never()).delete(any(Solicitud::class.java))
    }
    @Test fun `cancelada no se edita ni se cancela otra vez`() {
        val s = entidad(EstadoSolicitud.CANCELADA); cargar(s)
        assertThrows(ConflictoSolicitud::class.java) { service.editar(s.id, edicion()) }
        assertThrows(ConflictoSolicitud::class.java) { service.cancelar(s.id, CambiarEstadoRequest(EstadoSolicitud.CANCELADA, 3)) }
    }
    @Test fun `cancelar conserva datos y cambia version`() {
        val s = entidad(); cargar(s); guardarDoble()
        val dto = service.cancelar(s.id, CambiarEstadoRequest(EstadoSolicitud.CANCELADA, 3))
        assertThat(dto.estado).isEqualTo(EstadoSolicitud.CANCELADA)
        assertThat(dto.nombre).isEqualTo(s.nombre)
        assertThat(dto.version).isEqualTo(4)
    }
    @Test fun `no permite transicion a pendiente`() {
        assertThrows(EntradaInvalida::class.java) {
            service.cancelar(UUID.randomUUID(), CambiarEstadoRequest(EstadoSolicitud.PENDIENTE, 0))
        }
        verifyNoInteractions(repo)
    }
    @Test fun `eliminar pendiente esta bloqueado`() {
        val s = entidad(); cargar(s)
        assertThrows(ConflictoSolicitud::class.java) { service.eliminar(s.id, 3) }
        verify(repo, never()).delete(s)
    }
    @Test fun `eliminar cancelada hace delete y flush`() {
        val s = entidad(EstadoSolicitud.CANCELADA); cargar(s)
        service.eliminar(s.id, 3)
        verify(repo).delete(s); verify(repo).flush()
    }
    @Test fun `pagina usa orden estable por fecha e id y filtro`() {
        val esperado = PageRequest.of(0, 2, Sort.by("creadaEn").ascending().and(Sort.by("id").ascending()))
        given(repo.findAllByProyectoId("proy-energia", esperado)).willAnswer {
            val p = it.getArgument<Pageable>(1)
            assertThat(p.sort.map { orden -> orden.property }.toList()).containsExactly("creadaEn", "id")
            assertThat(p.pageSize).isEqualTo(2)
            PageImpl(listOf(entidad()), p, 1)
        }
        assertThat(service.listar("proy-energia", 0, 2).totalElements).isEqualTo(1)
        verify(repo).findAllByProyectoId("proy-energia", esperado)
    }
    @Test fun `parametros de pagina invalidos`() {
        for ((p, s) in listOf(-1 to 20, 0 to 0, 0 to 101)) {
            assertThrows(EntradaInvalida::class.java) { service.listar(null, p, s) }
        }
        assertThrows(EntradaInvalida::class.java) { service.listar(" ", 0, 20) }
        verifyNoInteractions(repo)
    }
}
