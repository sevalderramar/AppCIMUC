package com.example.appcimuc.catalogo.service

import com.example.appcimuc.catalogo.model.ProyectoReferencia
import com.example.appcimuc.catalogo.repository.ProyectoReferenciaRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import java.util.Optional

class ProyectoServiceTest {
    private val repository = mock(ProyectoReferenciaRepository::class.java)
    private val service = ProyectoService(repository)

    @Test
    fun `mapea entidad sin exponer JPA`() {
        given(repository.findById("proy-mezclas")).willReturn(Optional.of(
            ProyectoReferencia("proy-mezclas", "Diseño de mezclas", true, 1)
        ))
        val dto = service.obtener("proy-mezclas")
        assertThat(dto.id).isEqualTo("proy-mezclas")
        assertThat(dto.titulo).isEqualTo("Diseño de mezclas")
        assertThat(dto.aceptaPostulaciones).isTrue()
        assertThat(dto.cuposDisponibles).isEqualTo(1)
        assertThat(dto.puedePostular).isTrue()
    }

    @Test
    fun `ausencia en repositorio produce error de dominio`() {
        given(repository.findById("no-existe")).willReturn(Optional.empty())
        assertThrows(ProyectoNoEncontradoException::class.java) { service.obtener("no-existe") }
    }
}
