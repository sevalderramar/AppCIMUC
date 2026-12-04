package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import okhttp3.ResponseBody
import okhttp3.MediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.util.concurrent.TimeUnit

class ContextoMaterialRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: ContextoMaterialRemotoRepository
    private var ahora = 0L
    private val valido = """{"type":"standard","lang":"es","title":"Tablero de fibra de densidad media","extract":"  Tablero de madera.\nSin traducción.  ","content_urls":{"desktop":{"page":"https://es.wikipedia.org/wiki/Tablero_de_fibra_de_densidad_media"}}}"""

    @Before fun preparar() {
        server = MockWebServer(); server.start()
        val cliente = ConexionContextoMaterial.cliente().newBuilder()
            .readTimeout(200, TimeUnit.MILLISECONDS).callTimeout(500, TimeUnit.MILLISECONDS).build()
        repo = ContextoMaterialRemotoRepository(ConexionContextoMaterial.api(server.url("/").toString(), cliente),
            { ahora }, { 1795953600000L })
    }
    @After fun cerrar() { server.shutdown() }
    private fun responder(body: String = valido, code: Int = 200, retry: String? = null, date: String? = null) {
        val r = MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)
        if (retry != null) r.setHeader("Retry-After", retry)
        if (date != null) r.setHeader("Date", date)
        server.enqueue(r)
    }

    @Test fun getFijoSinDatosPersonalesNiAutenticacionYExtractoIntacto() = runBlocking {
        responder()
        val r = repo.consultar() as ResultadoContextoMaterial.Exito
        assertEquals("Tablero de fibra de densidad media", r.contexto.titulo)
        assertEquals("  Tablero de madera.\nSin traducción.  ", r.contexto.extracto)
        assertEquals(FuenteContextoMaterial.ARTICULO_URL, r.contexto.articuloUrl)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/rest_v1/page/summary/Tablero_de_fibra_de_densidad_media", request.path)
        assertEquals(0, request.bodySize)
        assertNull(request.getHeader("Authorization"))
        assertEquals("AppCIMUC/1.0 (material-context; https://github.com/sevalderramar/AppCIMUC)", request.getHeader("User-Agent"))
        assertEquals("https://creativecommons.org/licenses/by-sa/4.0/", FuenteContextoMaterial.LICENCIA_URL)
        assertEquals("proy-reciclaje", FuenteContextoMaterial.PROYECTO_ID)
    }

    @Test fun rechazaCamposAusentesNulosVaciosYTiposIncorrectos() {
        val casos = listOf("{}", valido.replace("standard", "disambiguation"), valido.replace("\"es\"", "\"en\""),
            valido.replace("\"Tablero de fibra de densidad media\"", "12"), valido.replace("\"extract\":", "\"otro\":"),
            valido.replace("\"title\":\"Tablero de fibra de densidad media\"", "\"title\":null"),
            valido.replace("\"title\":\"Tablero de fibra de densidad media\"", "\"title\":\" \""),
            valido.replace("\"desktop\":{", "\"desktop\":null,\"otro\":{"),
            valido.replace("\"content_urls\":{", "\"content_urls\":null,\"otro\":{"),
            valido.replace("\"desktop\":{", "\"desktop\":[],\"otro\":{"),
            valido.replace("\"content_urls\":{", "\"content_urls\":[],\"otro\":{"))
        for (body in casos) {
            assertEquals(ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.RESPUESTA_INVALIDA),
                convertirContextoMaterial(JsonParser.parseString(body).asJsonObject))
        }
        assertTrue(convertirContextoMaterial(null) is ResultadoContextoMaterial.Fallo)
    }

    @Test fun enlacesSoloHttpsProveedorYArticuloEsperados() {
        for (enlace in listOf("http://es.wikipedia.org/wiki/Tablero_de_fibra_de_densidad_media",
            "https://es.wikipedia.org.evil.test/wiki/Tablero_de_fibra_de_densidad_media", "https://u:p@es.wikipedia.org/wiki/Tablero_de_fibra_de_densidad_media",
            "https://es.wikipedia.org:444/wiki/Tablero_de_fibra_de_densidad_media", "https://es.wikipedia.org/wiki/Other",
            "https://es.wikipedia.org/wiki/Tablero_de_fibra_de_densidad_media?q=x", "https://es.wikipedia.org/wiki/Tablero_de_fibra_de_densidad_media#x",
            "javascript:alert(1)", "https://es.wikipedia.org/wiki/%54ablero_de_fibra_de_densidad_media", "no es URI")) {
            assertFalse(enlace, enlaceArticuloContextoValido(enlace))
            assertTrue(convertirContextoMaterial(JsonParser.parseString(
                valido.replace(FuenteContextoMaterial.ARTICULO_URL, enlace)).asJsonObject) is ResultadoContextoMaterial.Fallo)
        }
    }

    @Test fun jsonMalformadoRaizNoObjetoYVacioNoSonExito() = runBlocking {
        for (body in listOf("{", "[]", "null", "", """{"type":false}""")) {
            responder(body)
            assertEquals(ErrorContextoMaterial.RESPUESTA_INVALIDA, (repo.consultar() as ResultadoContextoMaterial.Fallo).tipo)
        }
    }

    @Test fun httpYRedireccionNoConfirmanNiSiguenEnlaces() = runBlocking {
        for (status in listOf(204, 302, 404, 500, 503)) {
            server.enqueue(MockResponse().setResponseCode(status).setHeader("Location", server.url("/ajeno"))
                .setBody(if (status == 204) "" else "{}"))
            val r = repo.consultar() as ResultadoContextoMaterial.Fallo
            assertEquals(ErrorContextoMaterial.HTTP, r.tipo); assertEquals(status, r.codigoHttp)
        }
        assertEquals(5, server.requestCount)
    }

    @Test fun retryAfterSegundosBloqueaSinHacerOtraPeticion() = runBlocking {
        responder("{}", 429, "2")
        assertEquals(2000L, (repo.consultar() as ResultadoContextoMaterial.Fallo).esperaMillis)
        ahora = 1999
        assertEquals(ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.ESPERA, esperaMillis = 1), repo.consultar())
        assertEquals(1, server.requestCount)
        ahora = 2000; responder()
        assertTrue(repo.consultar() is ResultadoContextoMaterial.Exito)
        assertEquals(2, server.requestCount)
    }

    @Test fun retryAfterFechaHttpYEnJsonInvalidoTambienSeRespeta() = runBlocking {
        responder("{", 200, "Sun, 29 Nov 2026 12:00:10 GMT", "Sun, 29 Nov 2026 12:00:00 GMT")
        assertEquals(ErrorContextoMaterial.RESPUESTA_INVALIDA, (repo.consultar() as ResultadoContextoMaterial.Fallo).tipo)
        assertEquals(10_000L, (repo.consultar() as ResultadoContextoMaterial.Fallo).esperaMillis)
        assertEquals(1, server.requestCount)
        assertEquals(1000L, esperaContextoRetryAfter("Sun, 29 Nov 2026 12:00:01 GMT", null, 1795953600000L))
    }

    @Test fun retryAfterInvalido429UsaPausaYFechasInvalidasNoInventan() = runBlocking {
        responder("{}", 429, "invalido")
        assertEquals(60_000L, (repo.consultar() as ResultadoContextoMaterial.Fallo).esperaMillis)
        assertNull(esperaContextoRetryAfter(null, null, 0))
        assertNull(esperaContextoRetryAfter("-1", null, 0))
        assertNull(esperaContextoRetryAfter("fecha invalida", null, 0))
        assertNull(esperaContextoRetryAfter("Sun, 29 Nov 2026 12:00:00 GMT extra", null, 0))
        assertEquals(0L, esperaContextoRetryAfter("Sun, 29 Nov 2026 12:00:00 GMT", null, 1795953601000L))
        assertEquals(Long.MAX_VALUE, esperaContextoRetryAfter("999999999999999999999", null, 0))
        assertEquals(Long.MAX_VALUE, esperaContextoRetryAfter("9223372036854775807", null, 0))
        assertEquals(Long.MAX_VALUE, sumarEsperaContexto(1, Long.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, restanteContexto(Long.MAX_VALUE, -1))
    }

    @Test fun esperaHttpSeRespetaAunqueNoSea429() = runBlocking {
        responder("{}", 503, "3")
        val r = repo.consultar() as ResultadoContextoMaterial.Fallo
        assertEquals(3000L, r.esperaMillis); assertEquals(503, r.codigoHttp)
    }

    @Test fun timeoutYConexionRechazadaNoReintentan() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertEquals(ErrorContextoMaterial.CONEXION, (repo.consultar() as ResultadoContextoMaterial.Fallo).tipo)
        assertEquals(1, server.requestCount)
        val url = server.url("/").toString(); server.shutdown()
        val cerrado = ContextoMaterialRemotoRepository(ConexionContextoMaterial.api(url))
        assertEquals(ErrorContextoMaterial.CONEXION, (cerrado.consultar() as ResultadoContextoMaterial.Fallo).tipo)
    }

    @Test fun peticionesSimultaneasSeRechazanYCancelacionLiberaBloqueo() = runBlocking {
        val entrada = CompletableDeferred<Unit>()
        val salida = CompletableDeferred<Unit>()
        val api = object : ContextoMaterialApi {
            override suspend fun consultar(): Response<ResponseBody> {
                entrada.complete(Unit); salida.await()
                return Response.success(ResponseBody.create(MediaType.parse("application/json"), valido))
            }
        }
        val compartido = ContextoMaterialRemotoRepository(api)
        val primera = async { compartido.consultar() }; entrada.await()
        assertEquals(ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.ESPERA), compartido.consultar())
        primera.cancelAndJoin()
        salida.complete(Unit)
        assertTrue(compartido.consultar() is ResultadoContextoMaterial.Exito)
    }
}
