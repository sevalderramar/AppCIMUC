package com.example.appcimuc.model

import com.google.gson.annotations.SerializedName

data class CrearSolicitudDto(
    @SerializedName("proyectoId") val proyectoId: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("correo") val correo: String,
    @SerializedName("institucion") val institucion: String,
    @SerializedName("motivacion") val motivacion: String
)

// Nullable de forma deliberada: Gson no impone los contratos de no-null de Kotlin.
data class SolicitudRespuestaDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("proyectoId") val proyectoId: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("institucion") val institucion: String? = null,
    @SerializedName("motivacion") val motivacion: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("creadaEn") val creadaEn: String? = null,
    @SerializedName("actualizadaEn") val actualizadaEn: String? = null,
    @SerializedName("version") val version: Long? = null
)

data class SolicitudErrorDto(
    @SerializedName("codigo") val codigo: String? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("campos") val campos: Map<String, String>? = null
)

sealed interface ResultadoPostulacion {
    data class Registrada(val id: String) : ResultadoPostulacion
    data class Fallo(val mensaje: String, val campos: Map<String, String> = emptyMap(),
        val registroIncierto: Boolean = false) : ResultadoPostulacion
}

data class EditarSolicitudDto(
    val nombre: String, val correo: String, val institucion: String,
    val motivacion: String, val version: Long
)

data class CancelarSolicitudDto(val estado: String = "CANCELADA", val version: Long)

data class PaginaSolicitudesDto(
    val items: List<SolicitudRespuestaDto>? = null,
    val page: Int? = null, val size: Int? = null,
    val totalElements: Long? = null, val totalPages: Int? = null
)

sealed interface ResultadoGestion<out T> {
    data class Exito<T>(val dato: T) : ResultadoGestion<T>
    data class Fallo(val mensaje: String, val codigo: Int? = null,
        val campos: Map<String, String> = emptyMap(), val requiereConsulta: Boolean = false) : ResultadoGestion<Nothing>
}
