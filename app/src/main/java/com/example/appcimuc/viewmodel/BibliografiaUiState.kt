package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.ErrorBibliografia
import com.example.appcimuc.model.PublicacionExterna

data class BibliografiaUiState(
    val cargando: Boolean = false,
    val consultado: Boolean = false,
    val publicaciones: List<PublicacionExterna> = emptyList(),
    val error: ErrorBibliografia? = null,
    val codigoHttp: Int? = null,
    val esperaSegundos: Long = 0,
    val reintentoDesdeEpoch: Long? = null
) {
    val puedeReintentar: Boolean get() = error != null && !cargando && esperaSegundos == 0L
}
