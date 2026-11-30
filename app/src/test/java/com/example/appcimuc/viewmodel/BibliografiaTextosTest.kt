package com.example.appcimuc.viewmodel

import com.example.appcimuc.model.ErrorBibliografia
import com.example.appcimuc.model.PublicacionExterna
import org.junit.Assert.*
import org.junit.Test

class BibliografiaTextosTest {
    @Test fun cadaErrorTieneMensajeDistintoYHttpIncluyeElCodigo() {
        val mensajes = ErrorBibliografia.entries.associateWith { mensajeErrorBibliografia(it, 503) }
        assertEquals(ErrorBibliografia.entries.size, mensajes.values.toSet().size)
        assertTrue(mensajes.getValue(ErrorBibliografia.HTTP).contains("HTTP 503"))
        assertTrue(mensajes.getValue(ErrorBibliografia.LIMITE).contains("429"))
        assertTrue(mensajes.getValue(ErrorBibliografia.RESPUESTA_INVALIDA).contains("no equivale a una lista vacía"))
        assertTrue(mensajes.getValue(ErrorBibliografia.CONEXION).contains("No se reintentará automáticamente"))
    }

    @Test fun textoDeEsperaSoloConSegundosPendientes() {
        var formateos = 0
        val formatear: (Long) -> String = { formateos++; "fecha-$it" }
        assertNull(textoEsperaBibliografia(BibliografiaUiState(esperaSegundos = 0, reintentoDesdeEpoch = 5), formatear))
        assertEquals("Podrás reintentar en 30 s. A partir de: fecha-1000",
            textoEsperaBibliografia(BibliografiaUiState(esperaSegundos = 30, reintentoDesdeEpoch = 1000), formatear))
        assertEquals("Podrás reintentar en 5 s. A partir de: ",
            textoEsperaBibliografia(BibliografiaUiState(esperaSegundos = 5), formatear))
        assertEquals(1, formateos) // sin instante no se formatea
    }

    @Test fun sinResultadosSoloTrasConsultaExitosaVacia() {
        val vacio = BibliografiaUiState(consultado = true)
        assertTrue(sinResultadosBibliografia(vacio))
        assertFalse(sinResultadosBibliografia(BibliografiaUiState()))
        assertFalse(sinResultadosBibliografia(vacio.copy(cargando = true)))
        assertFalse(sinResultadosBibliografia(vacio.copy(error = ErrorBibliografia.CONEXION)))
        assertFalse(sinResultadosBibliografia(vacio.copy(publicaciones = listOf(PublicacionExterna("Título", 2024, null)))))
    }
}
