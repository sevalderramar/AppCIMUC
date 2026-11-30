package com.example.appcimuc.participacion.controller

import com.example.appcimuc.participacion.dto.*
import com.example.appcimuc.participacion.model.EstadoSolicitud
import com.example.appcimuc.participacion.service.*
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.*
import java.time.Instant
import java.util.UUID

// Etapa 4.5 Paso B: rutas de lectura/escritura y respuestas uniformes del manejador (404/405/409/415/500).
@WebMvcTest(SolicitudController::class)
class SolicitudControllerRespuestasTest {
    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var mapper: ObjectMapper
    @MockitoBean lateinit var service: SolicitudService

    private val id = UUID.fromString("4534e91d-2e66-4c0b-8d86-edb55eff1fa0")
    private val fecha = Instant.parse("2026-11-29T10:00:00Z")
    private fun dto(estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE, version: Long = 0) = SolicitudDto(id, "proy-energia",
        "Persona ficticia", "demo@example.test", "Institución ficticia", "Motivo ficticio", estado, fecha, fecha, version)
    private val edicion = EditarSolicitudRequest("Persona editada", "demo@example.test", "Institución ficticia", "Motivo ficticio", 0)
    private val valido = mapOf("proyectoId" to "proy-energia", "nombre" to "Persona ficticia",
        "correo" to "demo@example.test", "institucion" to "Institución ficticia", "motivacion" to "Motivo ficticio")

    @Test fun `listar aplica valores por defecto y filtra por proyecto`() {
        given(service.listar(null, 0, 20)).willReturn(PaginaSolicitudesDto(emptyList(), 0, 20, 0, 0))
        given(service.listar("proy-energia", 1, 5)).willReturn(PaginaSolicitudesDto(listOf(dto()), 1, 5, 6, 2))
        mvc.get("/api/v1/solicitudes").andExpect {
            status { isOk() }; jsonPath("$.items.length()") { value(0) }; jsonPath("$.size") { value(20) }
        }
        mvc.get("/api/v1/solicitudes?proyectoId=proy-energia&page=1&size=5").andExpect {
            status { isOk() }; jsonPath("$.items[0].id") { value(id.toString()) }; jsonPath("$.totalPages") { value(2) }
        }
    }

    @Test fun `obtener devuelve la solicitud y 404 uniforme si no existe`() {
        given(service.obtener(id)).willReturn(dto())
        mvc.get("/api/v1/solicitudes/$id").andExpect { status { isOk() }; jsonPath("$.estado") { value("PENDIENTE") } }
        val otro = UUID.randomUUID()
        given(service.obtener(otro)).willThrow(SolicitudNoEncontrada())
        mvc.get("/api/v1/solicitudes/$otro").andExpect {
            status { isNotFound() }; jsonPath("$.codigo") { value("SOLICITUD_NO_ENCONTRADA") }
        }
    }

    @Test fun `editar devuelve version nueva y 409 ante bloqueo optimista`() {
        given(service.editar(id, edicion)).willReturn(dto(version = 1).copy(nombre = "Persona editada"))
        mvc.put("/api/v1/solicitudes/$id") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(edicion) }
            .andExpect { status { isOk() }; jsonPath("$.version") { value(1) }; jsonPath("$.nombre") { value("Persona editada") } }
        given(service.editar(id, edicion)).willThrow(OptimisticLockingFailureException("versión obsoleta"))
        mvc.put("/api/v1/solicitudes/$id") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(edicion) }
            .andExpect {
                status { isConflict() }; jsonPath("$.codigo") { value("CONFLICTO_SOLICITUD") }
                content { string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("obsoleta"))) }
            }
    }

    @Test fun `cancelar delega el cambio de estado y conflicto de dominio es 409`() {
        val cambio = CambiarEstadoRequest(EstadoSolicitud.CANCELADA, 0)
        given(service.cancelar(id, cambio)).willReturn(dto(EstadoSolicitud.CANCELADA, 1))
        mvc.patch("/api/v1/solicitudes/$id/estado") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(cambio) }
            .andExpect { status { isOk() }; jsonPath("$.estado") { value("CANCELADA") } }
        given(service.cancelar(id, cambio)).willThrow(ConflictoSolicitud())
        mvc.patch("/api/v1/solicitudes/$id/estado") { contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(cambio) }
            .andExpect { status { isConflict() } }
    }

    @Test fun `eliminar responde 204 y rechaza version negativa o ausente`() {
        mvc.delete("/api/v1/solicitudes/$id?version=3").andExpect { status { isNoContent() }; content { string("") } }
        verify(service).eliminar(id, 3)
        mvc.delete("/api/v1/solicitudes/$id?version=-1").andExpect {
            status { isBadRequest() }; jsonPath("$.codigo") { value("ENTRADA_INVALIDA") }
        }
        mvc.delete("/api/v1/solicitudes/$id").andExpect { status { isBadRequest() } }
    }

    @Test fun `metodo no soportado es 405 uniforme`() {
        mvc.delete("/api/v1/solicitudes").andExpect {
            status { isMethodNotAllowed() }
            content { json("""{"codigo":"METODO_NO_PERMITIDO","mensaje":"Método no permitido."}""", true) }
        }
        verifyNoInteractions(service)
    }

    @Test fun `contenido no JSON es 415 sin invocar servicio`() {
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.TEXT_PLAIN; content = "nombre=Persona" }.andExpect {
            status { isUnsupportedMediaType() }
            content { json("""{"codigo":"FORMATO_NO_SOPORTADO","mensaje":"Usa contenido JSON."}""", true) }
        }
        verifyNoInteractions(service)
    }

    @Test fun `error inesperado es 500 generico sin detalle interno`() {
        given(service.obtener(id)).willThrow(IllegalStateException("detalle-interno-secreto"))
        mvc.get("/api/v1/solicitudes/$id").andExpect {
            status { isInternalServerError() }
            content { json("""{"codigo":"ERROR_INTERNO","mensaje":"No se pudo completar la operación."}""", true) }
            content { string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secreto"))) }
        }
    }

    @Test fun `mensajes por campo cubren longitud generica y restricciones sin mensaje propio`() {
        mvc.post("/api/v1/solicitudes") {
            contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(valido + ("proyectoId" to "p".repeat(81)))
        }.andExpect { status { isBadRequest() }; jsonPath("$.campos.proyectoId") { value("Revisa la longitud de este campo.") } }
        mvc.put("/api/v1/solicitudes/$id") {
            contentType = MediaType.APPLICATION_JSON; content = mapper.writeValueAsString(edicion.copy(version = -1))
        }.andExpect { status { isBadRequest() }; jsonPath("$.campos.version") { value("Revisa este campo.") } }
        verifyNoInteractions(service)
    }
}
