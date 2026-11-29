package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.Proyecto
import com.example.appcimuc.model.RespaldoLocal

enum class TipoParticipacion { POSTULACION, APORTE }
enum class CampoParticipacion { NOMBRE, CORREO, INSTITUCION, MOTIVACION, ASUNTO, INFORMACION, FUENTE }
enum class ModalParticipacion { CERRADO, POSTULACION, APORTE, EXITO_POSTULACION, EXITO_APORTE }

data class FormularioParticipacion @JvmOverloads constructor(
    val valores: Map<CampoParticipacion, String> = emptyMap(),
    val errores: Map<CampoParticipacion, String> = emptyMap(),
    val intento: Int = 0,
    val respaldo: RespaldoLocal? = null,
    val errorRespaldo: String? = null,
    val enviando: Boolean = false,
    val errorEnvio: String? = null,
    val registroIncierto: Boolean = false
)

data class ParticipacionUiState(
    val proyecto: Proyecto? = null,
    val modal: ModalParticipacion = ModalParticipacion.CERRADO,
    val postulacion: FormularioParticipacion = FormularioParticipacion(),
    val aporte: FormularioParticipacion = FormularioParticipacion(),
    val solicitudRegistradaId: String? = null
)

internal fun camposParticipacion(tipo: TipoParticipacion): List<CampoParticipacion> = when (tipo) {
    TipoParticipacion.POSTULACION -> listOf(CampoParticipacion.NOMBRE, CampoParticipacion.CORREO,
        CampoParticipacion.INSTITUCION, CampoParticipacion.MOTIVACION)
    TipoParticipacion.APORTE -> listOf(CampoParticipacion.NOMBRE, CampoParticipacion.CORREO,
        CampoParticipacion.ASUNTO, CampoParticipacion.INFORMACION, CampoParticipacion.FUENTE)
}

private fun modalFormulario(tipo: TipoParticipacion) = if (tipo == TipoParticipacion.POSTULACION)
    ModalParticipacion.POSTULACION else ModalParticipacion.APORTE

internal fun abrirParticipacion(estado: ParticipacionUiState, tipo: TipoParticipacion): ParticipacionUiState {
    if (estado.modal != ModalParticipacion.CERRADO || estado.proyecto == null) return estado
    if (tipo == TipoParticipacion.POSTULACION && !estado.proyecto.puedePostular) return estado
    return if (tipo == TipoParticipacion.POSTULACION) estado.copy(modal = modalFormulario(tipo),
        postulacion = FormularioParticipacion()) else estado.copy(modal = modalFormulario(tipo), aporte = FormularioParticipacion())
}

internal fun cerrarParticipacion(estado: ParticipacionUiState) = estado.copy(
    modal = ModalParticipacion.CERRADO, postulacion = FormularioParticipacion(), aporte = FormularioParticipacion(),
    solicitudRegistradaId = null)

private fun errorCampo(campo: CampoParticipacion, valor: String): String? = when {
    campo == CampoParticipacion.FUENTE -> null // Respaldo libre, no exige URL.
    campo == CampoParticipacion.CORREO -> errorCorreo(valor)
    valor.isNotBlank() -> null
    else -> when (campo) {
        CampoParticipacion.NOMBRE -> "Ingresa tu nombre."
        CampoParticipacion.INSTITUCION -> "Indica tu institución o universidad."
        CampoParticipacion.MOTIVACION -> "Describe tu motivación y competencias relevantes."
        CampoParticipacion.ASUNTO -> "Indica el asunto o tipo de información."
        else -> "Describe la información que deseas entregar."
    }
}

internal fun cambiarCampoParticipacion(estado: ParticipacionUiState, tipo: TipoParticipacion,
    campo: CampoParticipacion, valor: String): ParticipacionUiState {
    if (estado.modal != modalFormulario(tipo) || campo !in camposParticipacion(tipo)) return estado
    val formulario = if (tipo == TipoParticipacion.POSTULACION) estado.postulacion else estado.aporte
    val errores = formulario.errores.toMutableMap()
    if (campo in errores) {
        val error = errorCampo(campo, valor)
        if (error == null) errores.remove(campo) else errores[campo] = error
    }
    val nuevo = formulario.copy(valores = formulario.valores + (campo to valor), errores = errores.toMap())
    return if (tipo == TipoParticipacion.POSTULACION) estado.copy(postulacion = nuevo) else estado.copy(aporte = nuevo)
}

internal fun enviarParticipacion(estado: ParticipacionUiState, tipo: TipoParticipacion): ParticipacionUiState {
    if (estado.modal != modalFormulario(tipo) || estado.proyecto == null) return estado
    if (tipo == TipoParticipacion.POSTULACION && !estado.proyecto.puedePostular) return cerrarParticipacion(estado)
    val formulario = if (tipo == TipoParticipacion.POSTULACION) estado.postulacion else estado.aporte
    val errores = validarFormularioParticipacion(formulario, tipo)
    if (errores.isNotEmpty()) {
        val invalido = formulario.copy(errores = errores, intento = formulario.intento + 1)
        return if (tipo == TipoParticipacion.POSTULACION) estado.copy(postulacion = invalido) else estado.copy(aporte = invalido)
    }
    // Registro exclusivamente simulado: sin envíos, almacenamiento de datos ni modificación de cupos/equipo.
    return if (tipo == TipoParticipacion.POSTULACION) estado.copy(modal = ModalParticipacion.EXITO_POSTULACION,
        postulacion = FormularioParticipacion()) else estado.copy(modal = ModalParticipacion.EXITO_APORTE,
        aporte = FormularioParticipacion())
}

internal fun validarFormularioParticipacion(formulario: FormularioParticipacion, tipo: TipoParticipacion): Map<CampoParticipacion, String> =
    camposParticipacion(tipo).mapNotNull { campo ->
        val valor = formulario.valores[campo].orEmpty()
        val maximo = if (tipo == TipoParticipacion.POSTULACION) when (campo) {
            CampoParticipacion.NOMBRE, CampoParticipacion.INSTITUCION -> 120
            CampoParticipacion.CORREO -> 254
            CampoParticipacion.MOTIVACION -> 2000
            else -> null
        } else null
        val error = errorCampo(campo, valor) ?: if (maximo != null && valor.length > maximo) "Máximo $maximo caracteres." else null
        error?.let { campo to it }
    }.toMap()
