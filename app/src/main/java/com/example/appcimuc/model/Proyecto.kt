package com.example.appcimuc.model

// Relaciones provisionales por ID; pendientes de contraste con el diagrama del equipo.
data class Proyecto @JvmOverloads constructor(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val categoriaId: String,
    val anio: Int,
    val integranteIds: List<String>,
    val capacidadIds: List<String>,
    val estado: String = "En desarrollo",
    // Recurso drawable local opcional; null cuando aún no se dispone de fotografía.
    val imagenRes: Int? = null,
    // null significa información desconocida, no cero ni rechazo de postulaciones.
    val cuposDisponibles: Int? = null,
    val aceptaPostulaciones: Boolean? = null,
    // La descripción anterior se conserva como resumen. No se persiste ninguna entidad.
    val descripcionCompleta: String = descripcion
) {
    val puedePostular: Boolean get() = aceptaPostulaciones == true && (cuposDisponibles ?: 0) > 0
}
