package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.RespaldoLocal

internal fun seleccionarRespaldoAporte(estado: ParticipacionUiState, respaldo: RespaldoLocal?): ParticipacionUiState {
    // null representa cancelar el selector, no quitar el respaldo anterior.
    if (estado.modal != ModalParticipacion.APORTE || respaldo == null) return estado
    return estado.copy(aporte = estado.aporte.copy(respaldo = respaldo, errorRespaldo = null))
}

internal fun quitarRespaldoAporte(estado: ParticipacionUiState): ParticipacionUiState {
    if (estado.modal != ModalParticipacion.APORTE) return estado
    return estado.copy(aporte = estado.aporte.copy(respaldo = null, errorRespaldo = null))
}

internal fun errorRespaldoAporte(estado: ParticipacionUiState, mensaje: String): ParticipacionUiState {
    if (estado.modal != ModalParticipacion.APORTE) return estado
    return estado.copy(aporte = estado.aporte.copy(errorRespaldo = mensaje))
}
