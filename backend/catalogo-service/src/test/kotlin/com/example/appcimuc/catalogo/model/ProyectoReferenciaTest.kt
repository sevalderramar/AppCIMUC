package com.example.appcimuc.catalogo.model

import com.example.appcimuc.catalogo.dto.ProyectoReferenciaDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class ProyectoReferenciaTest {
    @ParameterizedTest
    @CsvSource(
        "true, 2, true", "true, 1, true", "false, 0, false", "true, 0, false",
        "false, 2, false", "null, 2, false", "true, null, false", "null, null, false",
        nullValues = ["null"]
    )
    fun `solo aceptacion explicita con cupos conocidos positivos habilita`(
        acepta: Boolean?, cupos: Int?, esperado: Boolean
    ) {
        val dto = ProyectoReferenciaDto.desde(ProyectoReferencia("ejemplo", "Ficticio", acepta, cupos))
        assertThat(dto.aceptaPostulaciones).isEqualTo(acepta)
        assertThat(dto.cuposDisponibles).isEqualTo(cupos)
        assertThat(dto.puedePostular).isEqualTo(esperado)
    }
}
