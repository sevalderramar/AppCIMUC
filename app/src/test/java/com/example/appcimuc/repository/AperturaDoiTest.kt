package com.example.appcimuc.repository

import org.junit.Assert.assertThrows
import org.junit.Test

// Complementa ui/BibliografiaEnlaceTest: solo se absorben "sin app" y "bloqueado por el sistema".
class AperturaDoiTest {
    @Test fun otrosErroresNoSeOcultanComoEnlaceNoDisponible() {
        assertThrows(IllegalStateException::class.java) { intentarAbrirDoi { throw IllegalStateException("defecto") } }
    }
}
