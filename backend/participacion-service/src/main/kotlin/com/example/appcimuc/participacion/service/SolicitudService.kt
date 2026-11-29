package com.example.appcimuc.participacion.service

import com.example.appcimuc.participacion.client.CatalogoClient
import com.example.appcimuc.participacion.dto.*
import com.example.appcimuc.participacion.model.EstadoSolicitud
import com.example.appcimuc.participacion.model.Solicitud
import com.example.appcimuc.participacion.repository.SolicitudRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class SolicitudService(private val repository: SolicitudRepository, private val catalogo: CatalogoClient) {
    @Transactional
    fun crear(r: CrearSolicitudRequest): SolicitudDto {
        val proyectoId = r.proyectoId.trim()
        val proyecto = catalogo.obtener(proyectoId)
        if (proyecto.aceptaPostulaciones != true || (proyecto.cuposDisponibles ?: 0) <= 0) throw ProyectoNoElegible()
        // Consultar no reserva/descuenta cupos ni implica aceptación de una solicitud.
        return SolicitudDto.desde(repository.saveAndFlush(Solicitud(proyectoId = proyectoId,
            nombre = r.nombre.trim(), correo = r.correo.trim(), institucion = r.institucion.trim(), motivacion = r.motivacion.trim())))
    }

    @Transactional(readOnly = true)
    fun obtener(id: UUID): SolicitudDto = SolicitudDto.desde(entidad(id))

    @Transactional(readOnly = true)
    fun listar(proyectoId: String?, page: Int, size: Int): PaginaSolicitudesDto {
        if (page < 0 || size !in 1..100 || (proyectoId != null && (proyectoId.isBlank() || proyectoId.length > 80))) throw EntradaInvalida()
        val pageable = PageRequest.of(page, size, Sort.by("creadaEn").ascending().and(Sort.by("id").ascending()))
        val pagina = if (proyectoId == null) repository.findAll(pageable)
            else repository.findAllByProyectoId(proyectoId.trim(), pageable)
        return PaginaSolicitudesDto(pagina.content.map(SolicitudDto::desde), page, size, pagina.totalElements, pagina.totalPages)
    }

    @Transactional
    fun editar(id: UUID, r: EditarSolicitudRequest): SolicitudDto {
        val s = entidad(id)
        comprobarVersion(s, r.version)
        if (s.estado != EstadoSolicitud.PENDIENTE) throw ConflictoSolicitud()
        s.nombre = r.nombre.trim(); s.correo = r.correo.trim()
        s.institucion = r.institucion.trim(); s.motivacion = r.motivacion.trim()
        s.actualizadaEn = Instant.now().truncatedTo(ChronoUnit.MICROS)
        return SolicitudDto.desde(repository.saveAndFlush(s))
    }

    @Transactional
    fun cancelar(id: UUID, r: CambiarEstadoRequest): SolicitudDto {
        if (r.estado != EstadoSolicitud.CANCELADA) throw EntradaInvalida()
        val s = entidad(id)
        comprobarVersion(s, r.version)
        if (s.estado != EstadoSolicitud.PENDIENTE) throw ConflictoSolicitud()
        s.estado = EstadoSolicitud.CANCELADA
        s.actualizadaEn = Instant.now().truncatedTo(ChronoUnit.MICROS)
        return SolicitudDto.desde(repository.saveAndFlush(s))
    }

    @Transactional
    fun eliminar(id: UUID, version: Long) {
        val s = entidad(id)
        comprobarVersion(s, version)
        if (s.estado != EstadoSolicitud.CANCELADA) throw ConflictoSolicitud()
        repository.delete(s)
        repository.flush() // DELETE con @Version: una carrera real también produce conflicto.
    }

    private fun entidad(id: UUID): Solicitud = repository.findById(id).orElseThrow { SolicitudNoEncontrada() }
    private fun comprobarVersion(s: Solicitud, esperada: Long) {
        if (esperada < 0) throw EntradaInvalida()
        if (s.version != esperada) throw ConflictoSolicitud()
    }
}
