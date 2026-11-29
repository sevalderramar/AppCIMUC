package com.example.appcimuc.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.appcimuc.repository.AppRepository
import com.example.appcimuc.repository.PostulacionesRepository
import com.example.appcimuc.repository.PostulacionesRemotasRepository
import com.example.appcimuc.model.RespaldoLocal
import com.example.appcimuc.model.CrearSolicitudDto
import com.example.appcimuc.model.ResultadoPostulacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ParticipacionViewModel(
    proyectoId: String, repository: AppRepository = AppRepository(),
    private val postulacionesRepository: PostulacionesRepository = PostulacionesRemotasRepository(),
    // Igual que otros scopes de prueba del proyecto: producción usa viewModelScope.
    private val envioScope: CoroutineScope? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(ParticipacionUiState(proyecto = repository.getProyecto(proyectoId)))
    val uiState: StateFlow<ParticipacionUiState> = _uiState.asStateFlow()

    fun abrir(tipo: TipoParticipacion) { _uiState.update { abrirParticipacion(it, tipo) } }
    fun cerrar() {
        _uiState.update { estado ->
            if (estado.postulacion.enviando) estado.copy(postulacion = estado.postulacion.copy(
                errorEnvio = "El envío está en curso. Espera el resultado antes de cerrar. Interrumpir la conexión no garantiza que no se haya registrado."))
            else cerrarParticipacion(estado)
        }
    }
    fun cambiar(tipo: TipoParticipacion, campo: CampoParticipacion, valor: String) {
        if (tipo == TipoParticipacion.POSTULACION && _uiState.value.postulacion.enviando) return
        _uiState.update { cambiarCampoParticipacion(it, tipo, campo, valor) }
    }
    fun seleccionarRespaldo(respaldo: RespaldoLocal?) {
        _uiState.update { seleccionarRespaldoAporte(it, respaldo) }
    }
    fun quitarRespaldo() { _uiState.update(::quitarRespaldoAporte) }
    fun errorRespaldo(mensaje: String) { _uiState.update { errorRespaldoAporte(it, mensaje) } }
    fun enviar(tipo: TipoParticipacion): Boolean {
        if (tipo == TipoParticipacion.POSTULACION) return enviarPostulacion()
        val actual = _uiState.value
        val siguiente = enviarParticipacion(actual, tipo)
        return _uiState.compareAndSet(actual, siguiente) && actual.modal != siguiente.modal &&
            (siguiente.modal == ModalParticipacion.EXITO_POSTULACION || siguiente.modal == ModalParticipacion.EXITO_APORTE)
    }

    private fun enviarPostulacion(): Boolean {
        val actual = _uiState.value
        if (actual.modal != ModalParticipacion.POSTULACION || actual.postulacion.enviando || actual.proyecto?.puedePostular != true) return false
        val errores = validarFormularioParticipacion(actual.postulacion, TipoParticipacion.POSTULACION)
        if (errores.isNotEmpty()) {
            _uiState.compareAndSet(actual, actual.copy(postulacion = actual.postulacion.copy(
                errores = errores, intento = actual.postulacion.intento + 1)))
            return false
        }
        val campos = actual.postulacion.valores
        val request = CrearSolicitudDto(actual.proyecto.id, campos.getValue(CampoParticipacion.NOMBRE).trim(),
            campos.getValue(CampoParticipacion.CORREO).trim(), campos.getValue(CampoParticipacion.INSTITUCION).trim(),
            campos.getValue(CampoParticipacion.MOTIVACION).trim())
        if (!_uiState.compareAndSet(actual, actual.copy(postulacion = actual.postulacion.copy(
                enviando = true, errores = emptyMap(), errorEnvio = null)))) return false
        (envioScope ?: viewModelScope).launch {
            try {
                when (val resultado = postulacionesRepository.crear(request)) {
                    is ResultadoPostulacion.Registrada -> _uiState.update { it.copy(
                        modal = ModalParticipacion.EXITO_POSTULACION, postulacion = FormularioParticipacion(),
                        solicitudRegistradaId = resultado.id) }
                    is ResultadoPostulacion.Fallo -> falloEnvio(resultado)
                }
            } catch (cancelacion: CancellationException) {
                falloEnvio(ResultadoPostulacion.Fallo("Envío interrumpido. El servidor podría haber guardado la solicitud; reintentar podría duplicarla.", registroIncierto = true))
                throw cancelacion
            } catch (_: Exception) {
                falloEnvio(ResultadoPostulacion.Fallo("No se pudo confirmar el registro. El servidor podría haberlo guardado; reintentar podría duplicarlo.", registroIncierto = true))
            }
        }
        return true // Aceptado para enviar, NO confirmación de éxito; la UI observa el estado.
    }

    private fun falloEnvio(resultado: ResultadoPostulacion.Fallo) {
        val correspondencia = mapOf("nombre" to CampoParticipacion.NOMBRE, "correo" to CampoParticipacion.CORREO,
            "institucion" to CampoParticipacion.INSTITUCION, "motivacion" to CampoParticipacion.MOTIVACION)
        val errores = resultado.campos.mapNotNull { (nombre, mensaje) ->
            correspondencia[nombre]?.let { it to mensaje }
        }.toMap()
        _uiState.update { estado -> estado.copy(postulacion = estado.postulacion.copy(
            enviando = false, errorEnvio = resultado.mensaje, registroIncierto = resultado.registroIncierto,
            errores = errores, intento = estado.postulacion.intento + if (errores.isEmpty()) 0 else 1)) }
    }

    companion object {
        fun factory(proyectoId: String): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(ParticipacionViewModel::class.java))
                return ParticipacionViewModel(proyectoId) as T
            }
        }
    }
}
