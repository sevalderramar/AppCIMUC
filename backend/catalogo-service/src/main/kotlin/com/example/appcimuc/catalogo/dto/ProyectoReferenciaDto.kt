package com.example.appcimuc.catalogo.dto

import com.example.appcimuc.catalogo.model.ProyectoReferencia

data class ProyectoReferenciaDto(
    val id: String,
    val titulo: String,
    val aceptaPostulaciones: Boolean?,
    val cuposDisponibles: Int?,
    val puedePostular: Boolean
) {
    companion object {
        fun desde(proyecto: ProyectoReferencia) = ProyectoReferenciaDto(
            proyecto.id, proyecto.titulo, proyecto.aceptaPostulaciones,
            proyecto.cuposDisponibles, proyecto.puedePostular()
        )
    }
}
