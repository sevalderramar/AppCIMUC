package com.example.appcimuc.ui

import android.content.ActivityNotFoundException
import com.example.appcimuc.repository.intentarAbrirDoi
import org.junit.Assert.*
import org.junit.Test

class BibliografiaEnlaceTest {
    @Test fun lanzamientoCorrectoNoMuestraError() { assertTrue(intentarAbrirDoi { }) }
    @Test fun sistemaQueImpideAbrirNoDerribaLaPantalla() {
        assertFalse(intentarAbrirDoi { throw SecurityException("Doble de lanzamiento bloqueado") })
    }
    @Test fun sinAplicacionCompatibleNoDerribaLaPantalla() {
        assertFalse(intentarAbrirDoi { throw ActivityNotFoundException() })
    }
}
