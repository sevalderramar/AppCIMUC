package com.example.appcimuc.participacion.model

import jakarta.persistence.*
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class EstadoSolicitud { PENDIENTE, CANCELADA }

@Entity
@Table(name = "solicitud")
open class Solicitud(
    @field:Id open var id: UUID = UUID.randomUUID(),
    @field:Column(name = "proyecto_id", nullable = false, length = 80, updatable = false)
    open var proyectoId: String,
    @field:Column(nullable = false, length = 120) open var nombre: String,
    @field:Column(nullable = false, length = 254) open var correo: String,
    @field:Column(nullable = false, length = 120) open var institucion: String,
    @field:Column(nullable = false, length = 2000) open var motivacion: String,
    @field:Enumerated(EnumType.STRING)
    @field:Column(nullable = false, length = 10) open var estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE,
    @field:Column(name = "creada_en", nullable = false, updatable = false)
    open var creadaEn: Instant = Instant.now().truncatedTo(ChronoUnit.MICROS),
    @field:Column(name = "actualizada_en", nullable = false) open var actualizadaEn: Instant = creadaEn,
    @field:Version @field:Column(nullable = false) open var version: Long? = null
)
