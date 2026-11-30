package com.example.appcimuc.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.appcimuc.model.*
import com.example.appcimuc.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ContextoMaterialUiState(
    val cargando: Boolean = false,
    val contexto: ContextoMaterial? = null,
    val error: ErrorContextoMaterial? = null,
    val codigoHttp: Int? = null,
    val esperaSegundos: Long = 0
) {
    val puedeConsultar: Boolean get() = !cargando && esperaSegundos == 0L
}

class ContextoMaterialViewModel(
    private val repository: ContextoMaterialRepository = ConexionContextoMaterial.repository,
    private val scope: CoroutineScope? = null,
    private val relojMonotono: () -> Long = { System.nanoTime() / 1_000_000 }
) : ViewModel() {
    private val _uiState = MutableStateFlow(ContextoMaterialUiState())
    val uiState = _uiState.asStateFlow()

    // No se consulta en init, LaunchedEffect, recomposición ni al recuperar conectividad.
    fun consultar() {
        val previo = _uiState.value
        if (!previo.puedeConsultar || !_uiState.compareAndSet(previo, ContextoMaterialUiState(cargando = true))) return
        (scope ?: viewModelScope).launch {
            try {
                when (val r = repository.consultar()) {
                    is ResultadoContextoMaterial.Exito -> _uiState.value = ContextoMaterialUiState(contexto = r.contexto)
                    is ResultadoContextoMaterial.Fallo -> {
                        val espera = r.esperaMillis.coerceAtLeast(0)
                        val fin = sumarEsperaContexto(relojMonotono(), espera)
                        _uiState.value = ContextoMaterialUiState(error = r.tipo, codigoHttp = r.codigoHttp,
                            esperaSegundos = segundosContexto(espera))
                        // El temporizador solo habilita el botón; nunca genera otra petición.
                        while (true) {
                            val restante = restanteContexto(fin, relojMonotono())
                            if (restante == 0L) break
                            delay(minOf(1000L, restante))
                            _uiState.value = _uiState.value.copy(
                                esperaSegundos = segundosContexto(restanteContexto(fin, relojMonotono())))
                        }
                    }
                }
            } catch (e: CancellationException) {
                _uiState.value = previo
                throw e
            }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(ContextoMaterialViewModel::class.java))
                return ContextoMaterialViewModel() as T
            }
        }
    }
}

internal fun segundosContexto(millis: Long): Long = millis / 1000 + if (millis % 1000 > 0) 1 else 0

internal fun mensajeContextoMaterial(estado: ContextoMaterialUiState): String? = when (estado.error) {
    null -> null
    ErrorContextoMaterial.CONEXION -> "Sin conexión o tiempo de espera agotado. Reintenta manualmente."
    ErrorContextoMaterial.RESPUESTA_INVALIDA -> "Wikipedia devolvió una respuesta inválida. No se muestra contenido sin validar."
    ErrorContextoMaterial.HTTP -> "Wikipedia no pudo completar la consulta (HTTP ${estado.codigoHttp})."
    ErrorContextoMaterial.ESPERA -> "Hay una consulta en curso o una espera indicada por Wikipedia."
}
