package com.example.appcimuc.model

object FuenteContextoMaterial {
    const val PROYECTO_ID = "proy-reciclaje"
    const val HOST = "es.wikipedia.org"
    const val IDIOMA = "es"
    const val ARTICULO_TITULO = "Tablero_de_fibra_de_densidad_media"
    const val BASE_URL = "https://$HOST/"
    const val ARTICULO_URL = "https://$HOST/wiki/$ARTICULO_TITULO"
    const val LICENCIA_URL = "https://creativecommons.org/licenses/by-sa/4.0/"
}

data class ContextoMaterial(val titulo: String, val extracto: String, val articuloUrl: String)

enum class ErrorContextoMaterial { CONEXION, HTTP, RESPUESTA_INVALIDA, ESPERA }

sealed interface ResultadoContextoMaterial {
    data class Exito(val contexto: ContextoMaterial) : ResultadoContextoMaterial
    data class Fallo(val tipo: ErrorContextoMaterial, val codigoHttp: Int? = null,
        val esperaMillis: Long = 0) : ResultadoContextoMaterial
}
