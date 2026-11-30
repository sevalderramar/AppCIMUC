package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.ErrorBibliografia

// Extraído de ui/BibliografiaScreen.kt (etapa 4.5): textos derivados del estado, sin Compose.
internal fun mensajeErrorBibliografia(error: ErrorBibliografia, codigoHttp: Int?): String = when (error) {
    ErrorBibliografia.CONEXION -> "Sin conexión o tiempo de espera agotado. No se reintentará automáticamente."
    ErrorBibliografia.RESPUESTA_INVALIDA -> "Crossref devolvió una respuesta malformada; no equivale a una lista vacía."
    ErrorBibliografia.HTTP -> "Crossref no pudo completar la consulta (HTTP $codigoHttp)."
    ErrorBibliografia.LIMITE -> "Crossref limitó las consultas (HTTP 429)."
    ErrorBibliografia.ESPERA -> "Hay otra consulta en curso o aún no se cumple el intervalo permitido."
}

// El formato de fecha depende del dispositivo; la UI entrega el formateador.
internal fun textoEsperaBibliografia(estado: BibliografiaUiState, formatear: (Long) -> String): String? =
    if (estado.esperaSegundos > 0) {
        "Podrás reintentar en ${estado.esperaSegundos} s. A partir de: " +
            estado.reintentoDesdeEpoch?.let(formatear).orEmpty()
    } else null

internal fun sinResultadosBibliografia(estado: BibliografiaUiState): Boolean =
    estado.consultado && !estado.cargando && estado.error == null && estado.publicaciones.isEmpty()
