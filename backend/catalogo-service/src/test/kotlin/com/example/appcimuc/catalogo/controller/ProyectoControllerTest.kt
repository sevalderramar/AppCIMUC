package com.example.appcimuc.catalogo.controller

import com.example.appcimuc.catalogo.dto.ProyectoReferenciaDto
import com.example.appcimuc.catalogo.service.ProyectoNoEncontradoException
import com.example.appcimuc.catalogo.service.ProyectoService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.hamcrest.Matchers.nullValue

// Slice MVC: servicio doble, sin conexión ni garantía de persistencia PostgreSQL.
@WebMvcTest(ProyectoController::class)
class ProyectoControllerTest {
    @Autowired lateinit var mvc: MockMvc
    @MockitoBean lateinit var service: ProyectoService

    @Test
    fun `proyecto existente devuelve DTO`() {
        given(service.obtener("proy-energia")).willReturn(
            ProyectoReferenciaDto("proy-energia", "Eficiencia de procesos", true, 2, true)
        )
        mvc.get("/api/v1/proyectos/proy-energia").andExpect {
            status { isOk() }
            content { contentTypeCompatibleWith("application/json") }
            jsonPath("$.id") { value("proy-energia") }
            jsonPath("$.titulo") { value("Eficiencia de procesos") }
            jsonPath("$.aceptaPostulaciones") { value(true) }
            jsonPath("$.cuposDisponibles") { value(2) }
            jsonPath("$.puedePostular") { value(true) }
        }
    }

    @Test
    fun `proyecto inexistente devuelve error uniforme sin detalles internos`() {
        given(service.obtener("no-existe")).willThrow(ProyectoNoEncontradoException())
        mvc.get("/api/v1/proyectos/no-existe").andExpect {
            status { isNotFound() }
            content { json("""{"codigo":"PROYECTO_NO_ENCONTRADO","mensaje":"No existe el proyecto solicitado."}""") }
            jsonPath("$.trace") { doesNotExist() }
        }
    }

    @Test
    fun `condiciones desconocidas se representan como null y no habilitan`() {
        given(service.obtener("desconocido")).willReturn(
            ProyectoReferenciaDto("desconocido", "Ejemplo ficticio", null, null, false)
        )
        mvc.get("/api/v1/proyectos/desconocido").andExpect {
            status { isOk() }
            jsonPath("$.aceptaPostulaciones") { value(nullValue()) }
            jsonPath("$.cuposDisponibles") { value(nullValue()) }
            jsonPath("$.puedePostular") { value(false) }
        }
    }
}
