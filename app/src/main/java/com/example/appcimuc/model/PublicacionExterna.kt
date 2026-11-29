package com.example.appcimuc.model

import java.net.URI

data class PublicacionExterna(val titulo: String, val anio: Int?, val doi: String?) {
    // No se usan URLs suministradas por terceros: solo el resolvedor HTTPS de DOI.
    val enlaceDoi: String? get() = doi?.let {
        URI("https", null, "doi.org", -1, "/$it", null, null).toASCIIString()
    }
}

enum class ErrorBibliografia { CONEXION, RESPUESTA_INVALIDA, HTTP, LIMITE, ESPERA }

sealed interface ResultadoBibliografia {
    data class Exito(val publicaciones: List<PublicacionExterna>) : ResultadoBibliografia
    data class Fallo(val tipo: ErrorBibliografia, val codigoHttp: Int? = null,
        val esperaMillis: Long = 0) : ResultadoBibliografia
}
