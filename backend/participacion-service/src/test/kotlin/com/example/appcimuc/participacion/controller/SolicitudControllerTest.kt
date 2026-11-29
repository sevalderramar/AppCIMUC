package com.example.appcimuc.participacion.controller

import com.example.appcimuc.participacion.dto.*
import com.example.appcimuc.participacion.model.EstadoSolicitud
import com.example.appcimuc.participacion.service.*
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.Instant
import java.util.UUID

@WebMvcTest(SolicitudController::class)
class SolicitudControllerTest {
    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var mapper: ObjectMapper
    @MockitoBean lateinit var service: SolicitudService
    private fun request() = CrearSolicitudRequest("proy-energia", "Persona ficticia", "demo@example.test", "Institución ficticia", "Motivo ficticio")

    companion object {
        private val valido = mapOf("proyectoId" to "proy-energia", "nombre" to "Persona ficticia",
            "correo" to "demo@example.test", "institucion" to "Institución ficticia", "motivacion" to "Motivo ficticio")
        @JvmStatic fun invalidos(): List<Map<String, Any?>> = listOf(
            valido + ("nombre" to " "), valido + ("institucion" to ""), valido + ("motivacion" to "\t"),
            valido + ("correo" to "invalido"), valido + ("nombre" to "a".repeat(121)),
            valido + ("institucion" to "a".repeat(121)), valido + ("motivacion" to "a".repeat(2001)),
            valido + ("correo" to ("a".repeat(243) + "@example.test")), valido + ("proyectoId" to " "),
            valido - "correo", valido + ("correo" to null), valido + ("estado" to "CANCELADA"),
            valido + ("id" to UUID.randomUUID().toString()), valido + ("version" to 9),
            valido + ("creadaEn" to "2020-01-01T00:00:00Z")
        )
    }
    @Test fun `POST valido devuelve 201 y Location`() {
        val id = UUID.randomUUID(); val fecha = Instant.parse("2026-11-29T00:00:00Z")
        given(service.crear(request())).willReturn(SolicitudDto(id, "proy-energia",
            "Persona ficticia", "demo@example.test", "Institución ficticia", "Motivo ficticio", EstadoSolicitud.PENDIENTE, fecha, fecha, 0))
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(valido) }.andExpect {
            status { isCreated() }; header { string("Location", "/api/v1/solicitudes/$id") }
            jsonPath("$.estado") { value("PENDIENTE") }; jsonPath("$.version") { value(0) }
        }
    }
    @ParameterizedTest @MethodSource("invalidos")
    fun `entrada invalida devuelve 400 sin reflejar datos`(body: Map<String, Any?>) {
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(body) }.andExpect {
            status { isBadRequest() }; content { json("""{"codigo":"ENTRADA_INVALIDA","mensaje":"Revisa los campos y parámetros de la solicitud."}""") }
        }
        verifyNoInteractions(service)
    }
    @Test fun `error de catalogo es uniforme 503`() {
        given(service.crear(request())).willThrow(CatalogoNoDisponible())
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(valido) }.andExpect {
            status { isServiceUnavailable() }; jsonPath("$.codigo") { value("CATALOGO_NO_DISPONIBLE") }
            jsonPath("$.trace") { doesNotExist() }
        }
    }
    @Test fun `no elegible es 422`() {
        given(service.crear(request())).willThrow(ProyectoNoElegible())
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(valido) }.andExpect {
            status { isUnprocessableEntity() }; jsonPath("$.codigo") { value("PROYECTO_NO_ELEGIBLE") }
        }
    }
    @Test fun `UUID incorrecto es 400`() {
        mvc.get("/api/v1/solicitudes/no-uuid").andExpect { status { isBadRequest() } }
    }
    @Test fun `errores por campo no reflejan valores ni trazas`() {
        val body = valido + mapOf("nombre" to " ", "correo" to "dato-ficticio-invalido")
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(body) }.andExpect {
            status { isBadRequest() }
            jsonPath("$.campos.nombre") { value("Completa este campo.") }
            jsonPath("$.campos.correo") { value("Ingresa un correo válido.") }
            jsonPath("$.trace") { doesNotExist() }
            jsonPath("$.rejectedValue") { doesNotExist() }
        }
        verifyNoInteractions(service)
    }
    @Test fun `editar rechaza proyecto extra y version ausente nula o negativa`() {
        val datos = valido - "proyectoId"
        for (body in listOf(datos, datos + ("version" to null), datos + ("version" to -1),
            datos + mapOf("version" to 0, "proyectoId" to "otro"))) {
            mvc.put("/api/v1/solicitudes/${UUID.randomUUID()}") {
                contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(body)
            }.andExpect { status { isBadRequest() } }
        }
        verifyNoInteractions(service)
    }
}
