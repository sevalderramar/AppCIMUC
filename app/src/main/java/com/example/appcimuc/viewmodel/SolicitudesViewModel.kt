package com.example.appcimuc.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.appcimuc.model.*
import com.example.appcimuc.repository.GestionSolicitudesRepository
import com.example.appcimuc.repository.GestionSolicitudesRemotasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ConfirmacionSolicitud { CANCELAR, ELIMINAR }

data class SolicitudesUiState(
    val pagina: PaginaSolicitudesDto? = null,
    val paginaSolicitada: Int = 0,
    val seleccionId: String? = null,
    val detalle: SolicitudRespuestaDto? = null,
    val formulario: FormularioParticipacion = FormularioParticipacion(),
    val ocupado: Boolean = false,
    val requiereConsulta: Boolean = false,
    val error: String? = null,
    val aviso: String? = null,
    val confirmacion: ConfirmacionSolicitud? = null
)

class SolicitudesViewModel(
    private val proyectoId: String,
    private val repository: GestionSolicitudesRepository = GestionSolicitudesRemotasRepository(),
    private val scope: CoroutineScope? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(SolicitudesUiState())
    val uiState = _uiState.asStateFlow()
    private var iniciado = false

    fun iniciar() { if (!iniciado) { iniciado = true; listar(0) } }

    fun listar(page: Int = _uiState.value.paginaSolicitada) {
        val s = _uiState.value
        if (s.ocupado || page < 0) return
        _uiState.value = s.copy(ocupado = true, paginaSolicitada = page, pagina = null,
            seleccionId = null, detalle = null, formulario = FormularioParticipacion(),
            error = null, requiereConsulta = false, confirmacion = null)
        (scope ?: viewModelScope).launch {
            when (val r = repository.listar(proyectoId, page)) {
                is ResultadoGestion.Exito -> _uiState.value = _uiState.value.copy(pagina = r.dato, ocupado = false)
                is ResultadoGestion.Fallo -> fallo(r)
            }
        }
    }

    fun consultar(id: String) {
        val s = _uiState.value
        if (s.ocupado) return
        _uiState.value = s.copy(seleccionId = id, ocupado = true, error = null, aviso = null,
            requiereConsulta = true, confirmacion = null,
            detalle = if (s.seleccionId == id) s.detalle else null,
            formulario = if (s.seleccionId == id) s.formulario else FormularioParticipacion())
        (scope ?: viewModelScope).launch {
            when (val r = repository.consultar(id)) {
                is ResultadoGestion.Exito -> aceptarDetalle(r.dato)
                is ResultadoGestion.Fallo -> fallo(r)
            }
        }
    }

    fun cambiar(campo: CampoParticipacion, valor: String) {
        val s = _uiState.value
        if (!editable(s) || campo !in camposParticipacion(TipoParticipacion.POSTULACION)) return
        _uiState.value = s.copy(formulario = s.formulario.copy(valores = s.formulario.valores + (campo to valor),
            errores = s.formulario.errores - campo), error = null, aviso = null)
    }

    fun guardar() {
        val s = _uiState.value
        if (!editable(s)) return
        val errores = validarFormularioParticipacion(s.formulario, TipoParticipacion.POSTULACION)
        if (errores.isNotEmpty()) {
            _uiState.value = s.copy(formulario = s.formulario.copy(errores = errores)); return
        }
        val v = s.formulario.valores
        val d = requireNotNull(s.detalle)
        val request = EditarSolicitudDto(v.getValue(CampoParticipacion.NOMBRE).trim(),
            v.getValue(CampoParticipacion.CORREO).trim(), v.getValue(CampoParticipacion.INSTITUCION).trim(),
            v.getValue(CampoParticipacion.MOTIVACION).trim(), requireNotNull(d.version))
        escribir { repository.editar(requireNotNull(d.id), request) }
    }

    fun pedirConfirmacion(accion: ConfirmacionSolicitud) {
        val s = _uiState.value
        if (s.ocupado || s.requiereConsulta || s.detalle == null) return
        if (accion == ConfirmacionSolicitud.CANCELAR && s.detalle.estado != "PENDIENTE") return
        if (accion == ConfirmacionSolicitud.ELIMINAR && s.detalle.estado != "CANCELADA") return
        _uiState.value = s.copy(confirmacion = accion)
    }

    fun descartarConfirmacion() {
        if (!_uiState.value.ocupado) _uiState.value = _uiState.value.copy(confirmacion = null)
    }

    fun confirmar() {
        val s = _uiState.value
        val d = s.detalle ?: return
        if (s.ocupado || s.requiereConsulta) return
        when (s.confirmacion) {
            ConfirmacionSolicitud.CANCELAR -> if (d.estado == "PENDIENTE") escribir {
                repository.cancelar(requireNotNull(d.id), requireNotNull(d.version))
            }
            ConfirmacionSolicitud.ELIMINAR -> if (d.estado == "CANCELADA") {
                _uiState.value = s.copy(ocupado = true, confirmacion = null, error = null, aviso = null)
                (scope ?: viewModelScope).launch {
                    when (val r = repository.eliminar(requireNotNull(d.id), requireNotNull(d.version))) {
                        is ResultadoGestion.Exito -> {
                            _uiState.value = SolicitudesUiState(aviso = "Solicitud eliminada del backend académico local.")
                            listar(0)
                        }
                        is ResultadoGestion.Fallo -> fallo(r)
                    }
                }
            }
            null -> Unit
        }
    }

    private fun escribir(accion: suspend () -> ResultadoGestion<SolicitudRespuestaDto>) {
        _uiState.value = _uiState.value.copy(ocupado = true, error = null, aviso = null, confirmacion = null)
        (scope ?: viewModelScope).launch {
            when (val r = accion()) {
                is ResultadoGestion.Exito -> aceptarDetalle(r.dato, "Cambio confirmado por el backend académico local.")
                is ResultadoGestion.Fallo -> fallo(r)
            }
        }
    }

    private fun aceptarDetalle(d: SolicitudRespuestaDto, aviso: String? = null) {
        if (d.proyectoId != proyectoId) {
            fallo(ResultadoGestion.Fallo("La respuesta no corresponde a este proyecto.", requiereConsulta = true)); return
        }
        _uiState.value = _uiState.value.copy(detalle = d, ocupado = false, requiereConsulta = false,
            error = null, aviso = aviso, formulario = FormularioParticipacion(valores = mapOf(
                CampoParticipacion.NOMBRE to requireNotNull(d.nombre), CampoParticipacion.CORREO to requireNotNull(d.correo),
                CampoParticipacion.INSTITUCION to requireNotNull(d.institucion), CampoParticipacion.MOTIVACION to requireNotNull(d.motivacion))))
    }

    private fun fallo(r: ResultadoGestion.Fallo) {
        val s = _uiState.value
        val campos = camposParticipacion(TipoParticipacion.POSTULACION).mapNotNull { campo ->
            r.campos[campo.name.lowercase(java.util.Locale.ROOT)]?.let { campo to it }
        }.toMap()
        _uiState.value = s.copy(ocupado = false, error = r.mensaje,
            requiereConsulta = s.requiereConsulta || r.requiereConsulta,
            formulario = s.formulario.copy(errores = campos), confirmacion = null)
    }

    private fun editable(s: SolicitudesUiState) = !s.ocupado && !s.requiereConsulta &&
        s.detalle?.estado == "PENDIENTE" && s.confirmacion == null

    companion object {
        fun factory(proyectoId: String): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(SolicitudesViewModel::class.java))
                return SolicitudesViewModel(proyectoId) as T
            }
        }
    }
}
