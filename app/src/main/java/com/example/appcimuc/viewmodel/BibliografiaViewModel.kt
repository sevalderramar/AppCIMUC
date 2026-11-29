package com.example.appcimuc.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.appcimuc.model.ResultadoBibliografia
import com.example.appcimuc.repository.BibliografiaRepository
import com.example.appcimuc.repository.ConexionCrossref
import com.example.appcimuc.repository.sumarSinDesbordar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BibliografiaViewModel(
    private val repository: BibliografiaRepository = ConexionCrossref.repository,
    private val scope: CoroutineScope? = null,
    private val relojMonotono: () -> Long = { System.nanoTime() / 1_000_000 },
    private val relojEpoch: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val _uiState = MutableStateFlow(BibliografiaUiState())
    val uiState = _uiState.asStateFlow()
    private var iniciado = false

    fun iniciar() {
        if (iniciado) return
        iniciado = true
        consultar()
    }

    fun reintentar() { if (_uiState.value.puedeReintentar) consultar() }

    private fun consultar() {
        val s = _uiState.value
        if (s.cargando) return
        if (!_uiState.compareAndSet(s, s.copy(cargando = true, error = null, codigoHttp = null,
                esperaSegundos = 0, reintentoDesdeEpoch = null))) return
        (scope ?: viewModelScope).launch {
            when (val r = repository.consultar()) {
                is ResultadoBibliografia.Exito -> _uiState.value = BibliografiaUiState(
                    consultado = true, publicaciones = r.publicaciones)
                is ResultadoBibliografia.Fallo -> {
                    val espera = r.esperaMillis.coerceAtLeast(0)
                    val fin = sumarSinDesbordar(relojMonotono(), espera)
                    _uiState.value = BibliografiaUiState(consultado = true, error = r.tipo,
                        codigoHttp = r.codigoHttp, esperaSegundos = segundosRestantes(espera),
                        reintentoDesdeEpoch = if (espera > 0) sumarSinDesbordar(relojEpoch(), espera) else null)
                    // Solo actualiza el contador: jamás vuelve a consultar automáticamente.
                    while (true) {
                        val restante = (fin - relojMonotono()).coerceAtLeast(0)
                        if (restante == 0L) break
                        delay(minOf(1000, restante))
                        _uiState.value = _uiState.value.copy(esperaSegundos = segundosRestantes(
                            (fin - relojMonotono()).coerceAtLeast(0)))
                    }
                }
            }
        }
    }

    private fun segundosRestantes(ms: Long) = ms / 1000 + if (ms % 1000 > 0) 1 else 0

    companion object {
        val factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(BibliografiaViewModel::class.java))
                return BibliografiaViewModel() as T
            }
        }
    }
}
