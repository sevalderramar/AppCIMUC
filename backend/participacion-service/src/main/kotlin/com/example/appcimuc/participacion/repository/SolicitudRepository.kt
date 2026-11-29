package com.example.appcimuc.participacion.repository

import com.example.appcimuc.participacion.model.Solicitud
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SolicitudRepository : JpaRepository<Solicitud, UUID> {
    fun findAllByProyectoId(proyectoId: String, pageable: Pageable): Page<Solicitud>
}
