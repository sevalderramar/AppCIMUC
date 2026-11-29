package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class GestionSolicitudesRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: GestionSolicitudesRemotasRepository
    private val id = "4534e91d-2e66-4c0b-8d86-edb55eff1fa0"
    private fun dto(estado: String = "PENDIENTE", version: Long = 0) = """{"id":"$id","proyectoId":"proy-energia","nombre":"Persona ficticia","correo":"demo@example.test","institucion":"Demo","motivacion":"Prueba ficticia","estado":"$estado","creadaEn":"2026-11-29T10:00:00.123456Z","actualizadaEn":"2026-11-29T10:00:00.123456Z","version":$version}"""
    private fun pagina(items: String = dto()) = """{"items":[$items],"page":0,"size":20,"totalElements":1,"totalPages":1}"""
    private fun responder(body: String, code: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }
    @Before fun preparar() {
        server = MockWebServer(); server.start()
        val client = ConexionParticipacion.cliente().newBuilder().readTimeout(200, TimeUnit.MILLISECONDS)
            .callTimeout(500, TimeUnit.MILLISECONDS).build()
        repo = GestionSolicitudesRemotasRepository(ConexionParticipacion.api(server.url("/").toString(), client))
    }
    @After fun cerrar() { server.shutdown() }

    @Test fun listadoFiltraProyectoYPaginaYConsultaDetalle() = runBlocking {
        responder(pagina())
        val p = (repo.listar("proy-energia", 0) as ResultadoGestion.Exito).dato
        assertEquals(1L, p.totalElements)
        assertEquals(id, p.items!!.single().id)
        assertEquals("/api/v1/solicitudes?proyectoId=proy-energia&page=0&size=20", server.takeRequest().path)
        responder(dto())
        assertEquals(id, (repo.consultar(id) as ResultadoGestion.Exito).dato.id)
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertEquals("/api/v1/solicitudes/$id", req.path)
    }

    @Test fun paginaVaciaEsValida() = runBlocking {
        responder("""{"items":[],"page":0,"size":20,"totalElements":0,"totalPages":0}""")
        assertTrue(repo.listar("proy-energia", 0) is ResultadoGestion.Exito)
    }

    @Test fun rechazaPaginasIncompletasIncoherentesODeOtroProyecto() = runBlocking {
        for (body in listOf("{}", pagina().replace("proy-energia", "otro"),
            pagina().replace("\"page\":0", "\"page\":1"), pagina().replace("\"totalPages\":1", "\"totalPages\":2"),
            pagina().replace("\"version\":0", "\"version\":-1"), pagina("null"))) {
            responder(body)
            assertTrue(repo.listar("proy-energia", 0) is ResultadoGestion.Fallo)
        }
    }

    @Test fun putEnviaSoloDatosEditablesYVersion() = runBlocking {
        responder(dto(version = 4))
        val r = repo.editar(id, EditarSolicitudDto("Persona ficticia", "demo@example.test", "Demo", "Prueba ficticia", 3))
        assertEquals(4L, (r as ResultadoGestion.Exito).dato.version)
        val req = server.takeRequest()
        assertEquals("PUT", req.method)
        assertEquals("/api/v1/solicitudes/$id", req.path)
        val json = JsonParser.parseString(req.body.readUtf8()).asJsonObject
        assertEquals(setOf("nombre", "correo", "institucion", "motivacion", "version"), json.keySet())
        assertEquals(3L, json["version"].asLong)
    }

    @Test fun patchCanceladaYDeleteConVersionActual() = runBlocking {
        responder(dto("CANCELADA", 2))
        assertTrue(repo.cancelar(id, 1) is ResultadoGestion.Exito)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/api/v1/solicitudes/$id/estado", patch.path)
        val json = JsonParser.parseString(patch.body.readUtf8()).asJsonObject
        assertEquals(setOf("estado", "version"), json.keySet())
        assertEquals("CANCELADA", json["estado"].asString)
        assertEquals(1L, json["version"].asLong)
        responder("", 204)
        assertTrue(repo.eliminar(id, 2) is ResultadoGestion.Exito)
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v1/solicitudes/$id?version=2", delete.path)
        assertEquals(0L, delete.bodySize)
    }

    @Test fun errores404Y409ExigenConsultaY400ConservaCampos() = runBlocking {
        for (code in listOf(404, 409, 400)) {
            responder("""{"codigo":"ERROR","mensaje":"No mostrar texto arbitrario","campos":{"nombre":"Máximo 120 caracteres."}}""", code)
            val r = repo.cancelar(id, 0) as ResultadoGestion.Fallo
            assertEquals(code, r.codigo)
            assertEquals(code != 400, r.requiereConsulta)
            assertFalse(r.mensaje.contains("arbitrario"))
            if (code == 400) assertEquals("Máximo 120 caracteres.", r.campos["nombre"])
        }
        assertEquals(3, server.requestCount)
    }

    @Test fun escrituraNoConfirmaOtroEstadoVersionOCodigo() = runBlocking {
        for ((body, code) in listOf(dto() to 200, dto("CANCELADA", 1) to 201, "{}" to 200,
            dto("CANCELADA", 1).replace(id, "00000000-0000-0000-0000-000000000000") to 200)) {
            responder(body, code)
            assertTrue((repo.cancelar(id, 0) as ResultadoGestion.Fallo).requiereConsulta)
        }
        responder("", 200)
        assertTrue((repo.eliminar(id, 0) as ResultadoGestion.Fallo).requiereConsulta)
    }

    @Test fun consultaRechazaDtoIncompletoOFechaInvalida() = runBlocking {
        for (body in listOf("{}", dto().replace("2026-11-29", "2026-99-99"))) {
            responder(body)
            assertTrue(repo.consultar(id) is ResultadoGestion.Fallo)
        }
    }

    @Test fun timeoutDeEscrituraNoReintentaYExigeConsulta() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val r = repo.cancelar(id, 0) as ResultadoGestion.Fallo
        assertTrue(r.requiereConsulta)
        assertEquals(1, server.requestCount)
    }
}
