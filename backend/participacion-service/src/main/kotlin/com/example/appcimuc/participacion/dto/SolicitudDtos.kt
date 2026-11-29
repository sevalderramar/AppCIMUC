package com.example.appcimuc.participacion.dto

import com.example.appcimuc.participacion.model.EstadoSolicitud
import com.example.appcimuc.participacion.model.Solicitud
import com.fasterxml.jackson.annotation.JsonInclude
import jakarta.validation.constraints.*
import java.time.Instant
import java.util.UUID

data class CrearSolicitudRequest(
    @field:NotBlank @field:Size(max = 80) val proyectoId: String,
    @field:NotBlank @field:Size(max = 120) val nombre: String,
    @field:NotBlank @field:Email @field:Size(max = 254) val correo: String,
    @field:NotBlank @field:Size(max = 120) val institucion: String,
    @field:NotBlank @field:Size(max = 2000) val motivacion: String
)

data class EditarSolicitudRequest(
    @field:NotBlank @field:Size(max = 120) val nombre: String,
    @field:NotBlank @field:Email @field:Size(max = 254) val correo: String,
    @field:NotBlank @field:Size(max = 120) val institucion: String,
    @field:NotBlank @field:Size(max = 2000) val motivacion: String,
    @field:PositiveOrZero val version: Long
)

data class CambiarEstadoRequest(val estado: EstadoSolicitud, @field:PositiveOrZero val version: Long)
data class ApiError(val codigo: String, val mensaje: String,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val campos: Map<String, String> = emptyMap())

data class SolicitudDto(
    val id: UUID, val proyectoId: String, val nombre: String, val correo: String,
    val institucion: String, val motivacion: String, val estado: EstadoSolicitud,
    val creadaEn: Instant, val actualizadaEn: Instant, val version: Long
) {
    companion object {
        fun desde(s: Solicitud) = SolicitudDto(s.id, s.proyectoId, s.nombre, s.correo, s.institucion,
            s.motivacion, s.estado, s.creadaEn, s.actualizadaEn, requireNotNull(s.version))
    }
}

data class PaginaSolicitudesDto(
    val items: List<SolicitudDto>, val page: Int, val size: Int,
    val totalElements: Long, val totalPages: Int
)
