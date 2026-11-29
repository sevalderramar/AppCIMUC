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

class PostulacionesRemotasRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: PostulacionesRemotasRepository
    private val request = CrearSolicitudDto("proy-energia", "Persona ficticia", "demo@example.test", "Institución ficticia", "Motivo ficticio")
    private val id = "4534e91d-2e66-4c0b-8d86-edb55eff1fa0"
    private fun dto(proyecto: String = "proy-energia") = """{"id":"$id","proyectoId":"$proyecto","nombre":"Persona ficticia","correo":"demo@example.test","institucion":"Institución ficticia","motivacion":"Motivo ficticio","estado":"PENDIENTE","creadaEn":"2026-11-29T10:00:00.123456Z","actualizadaEn":"2026-11-29T10:00:00.123456Z","version":0}"""
    @Before fun preparar() {
        server = MockWebServer(); server.start()
        val client = ConexionParticipacion.cliente().newBuilder().readTimeout(200, TimeUnit.MILLISECONDS).callTimeout(500, TimeUnit.MILLISECONDS).build()
        repo = PostulacionesRemotasRepository(ConexionParticipacion.api(server.url("/").toString(), client))
    }
    @After fun cerrar() { server.shutdown() }
    private fun respuesta(codigo: Int, body: String) = MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(body)

    @Test fun postSoloEnviaCincoCamposY201ValidoConfirma() = runBlocking {
        server.enqueue(respuesta(201, dto()).setHeader("Location", "/api/v1/solicitudes/$id"))
        assertEquals(ResultadoPostulacion.Registrada(id), repo.crear(request))
        val peticion = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", peticion.method)
        assertEquals("/api/v1/solicitudes", peticion.path)
        val json = JsonParser.parseString(peticion.body.readUtf8()).asJsonObject
        assertEquals(setOf("proyectoId", "nombre", "correo", "institucion", "motivacion"), json.keySet())
        assertEquals("proy-energia", json["proyectoId"].asString)
    }
    @Test fun otroCodigoO201InvalidoNoConfirmanRegistro() = runBlocking {
        for (res in listOf(respuesta(200, dto()), respuesta(201, "{}"), respuesta(201, dto()),
            respuesta(201, dto("otro")).setHeader("Location", "/api/v1/solicitudes/$id"),
            respuesta(201, dto().replace("2026-11-29", "2026-99-99")).setHeader("Location", "/api/v1/solicitudes/$id"))) {
            server.enqueue(res)
            val fallo = repo.crear(request) as ResultadoPostulacion.Fallo
            assertTrue(fallo.registroIncierto)
        }
    }
    @Test fun errores400PorCampoSeConservan() = runBlocking {
        server.enqueue(respuesta(400, """{"codigo":"ENTRADA_INVALIDA","mensaje":"Revisa los datos","campos":{"nombre":"Máximo 120 caracteres."}}"""))
        val fallo = repo.crear(request) as ResultadoPostulacion.Fallo
        assertEquals(mapOf("nombre" to "Máximo 120 caracteres."), fallo.campos)
        assertFalse(fallo.registroIncierto)
    }
    @Test fun maneja422Y503SinReintentosAutomaticos() = runBlocking {
        for (status in listOf(422, 503)) {
            server.enqueue(respuesta(status, """{"codigo":"ERROR","mensaje":"Detalle no mostrado"}"""))
            val fallo = repo.crear(request) as ResultadoPostulacion.Fallo
            assertTrue(fallo.mensaje.isNotBlank())
            assertEquals(status == 503, fallo.registroIncierto)
        }
        assertEquals(2, server.requestCount)
    }
    @Test fun timeoutEsInciertoYNoReenviaPost() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val fallo = repo.crear(request) as ResultadoPostulacion.Fallo
        assertTrue(fallo.registroIncierto)
        assertEquals(1, server.requestCount)
    }
    @Test fun conexionRechazadaNoConfirmaRegistro() = runBlocking {
        val url = server.url("/").toString()
        server.shutdown()
        val sinServidor = PostulacionesRemotasRepository(ConexionParticipacion.api(url))
        val fallo = sinServidor.crear(request) as ResultadoPostulacion.Fallo
        assertTrue(fallo.registroIncierto)
    }
}
