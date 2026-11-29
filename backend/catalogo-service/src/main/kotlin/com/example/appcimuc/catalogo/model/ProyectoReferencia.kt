package com.example.appcimuc.catalogo.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Entity
@Table(name = "proyecto_referencia")
open class ProyectoReferencia(
    @field:Id
    @field:Column(length = 80, nullable = false, updatable = false)
    @field:NotBlank
    @field:Size(max = 80)
    open var id: String,

    @field:Column(length = 200, nullable = false)
    @field:NotBlank
    @field:Size(max = 200)
    open var titulo: String,

    @field:Column(name = "acepta_postulaciones")
    open var aceptaPostulaciones: Boolean?,

    @field:Column(name = "cupos_disponibles")
    @field:Min(0)
    open var cuposDisponibles: Int?
) {
    fun puedePostular(): Boolean = aceptaPostulaciones == true && (cuposDisponibles ?: 0) > 0
}
