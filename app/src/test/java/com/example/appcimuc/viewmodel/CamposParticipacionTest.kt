package com.example.appcimuc.viewmodel

import com.example.appcimuc.viewmodel.CampoParticipacion.*
import org.junit.Assert.*
import org.junit.Test

class CamposParticipacionTest {
    @Test fun cadaHojaTieneSusCamposEnOrdenYSoloTextosLargosSonMultilinea() {
        val postulacion = camposModal(TipoParticipacion.POSTULACION)
        assertEquals(listOf(NOMBRE, CORREO, INSTITUCION, MOTIVACION), postulacion.map { it.campo })
        assertEquals(listOf(MOTIVACION), postulacion.filter { it.multilinea }.map { it.campo })
        val aporte = camposModal(TipoParticipacion.APORTE)
        assertEquals(listOf(NOMBRE, CORREO, ASUNTO, INFORMACION, FUENTE), aporte.map { it.campo })
        assertEquals(listOf(INFORMACION, FUENTE), aporte.filter { it.multilinea }.map { it.campo })
        assertTrue(aporte.single { it.campo == FUENTE }.etiqueta.contains("opcional"))
        // Ningún campo de una hoja se filtra a la otra.
        assertTrue(postulacion.none { it.campo in setOf(ASUNTO, INFORMACION, FUENTE) })
        assertTrue(aporte.none { it.campo in setOf(INSTITUCION, MOTIVACION) })
    }

    @Test fun focoVaAlPrimerErrorEnOrdenVisualNoDelMapa() {
        val campos = camposModal(TipoParticipacion.POSTULACION)
        val errores = linkedMapOf(MOTIVACION to "x", CORREO to "y")
        assertEquals(CORREO, primerCampoConError(campos, errores))
        assertNull(primerCampoConError(campos, emptyMap()))
        // Un error de un campo ajeno a la hoja no mueve el foco.
        assertNull(primerCampoConError(campos, mapOf(ASUNTO to "z")))
    }

    @Test fun textoDelBotonSegunEnvioErrorYTipo() {
        val base = FormularioParticipacion()
        val conError = base.copy(errorEnvio = "Sin conexión")
        assertEquals("Enviando…", textoBotonParticipacion(TipoParticipacion.POSTULACION, conError.copy(enviando = true)))
        assertEquals("Enviando…", textoBotonParticipacion(TipoParticipacion.APORTE, base.copy(enviando = true)))
        assertEquals("Reintentar solicitud", textoBotonParticipacion(TipoParticipacion.POSTULACION, conError))
        assertEquals("Enviar solicitud", textoBotonParticipacion(TipoParticipacion.POSTULACION, base))
        // El aporte simulado no ofrece reintento remoto.
        assertEquals("Enviar información", textoBotonParticipacion(TipoParticipacion.APORTE, conError))
    }
}
