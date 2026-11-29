package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.util.concurrent.TimeUnit

class BibliografiaRepositoryTest {
    private lateinit var server: MockWebServer
    private var ahora = 0L
    private lateinit var repo: BibliografiaRemotaRepository
    private fun json(items: String = "[]") = """{"status":"ok","message-type":"work-list","message":{"items":$items}}"""
    private fun convertir(body: String) = convertirCrossref(JsonParser.parseString(body).asJsonObject)
    @Before fun preparar() {
        server = MockWebServer(); server.start()
        val cliente = ConexionCrossref.cliente().newBuilder().readTimeout(200, TimeUnit.MILLISECONDS)
            .callTimeout(500, TimeUnit.MILLISECONDS).build()
        repo = BibliografiaRemotaRepository(ConexionCrossref.api(server.url("/").toString(), cliente), { ahora }, { 0L })
    }
    @After fun cerrar() { server.shutdown() }
    private fun responder(body: String = json(), code: Int = 200, retry: String? = null, date: String? = null) {
        val r = MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)
        if (retry != null) r.setHeader("Retry-After", retry)
        if (date != null) r.setHeader("Date", date)
        server.enqueue(r)
    }

    @Test fun consultaExactaSoloGetSinCredencialesNiResumenes() = runBlocking {
        responder(json("""[{"title":["Cross Laminated Timber"],"DOI":"10.4324/9781003108597","published":{"date-parts":[[2021,3,1]]}}]"""))
        val r = repo.consultar() as ResultadoBibliografia.Exito
        assertEquals(PublicacionExterna("Cross Laminated Timber", 2021, "10.4324/9781003108597"), r.publicaciones.single())
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        val url = req.requestUrl!!
        assertEquals("/works", url.encodedPath())
        assertEquals(setOf("query.title", "rows", "select"), url.queryParameterNames())
        assertEquals("cross laminated timber", url.queryParameter("query.title"))
        assertEquals("5", url.queryParameter("rows"))
        assertEquals("DOI,title,published", url.queryParameter("select"))
        assertNull(req.getHeader("Authorization"))
        assertTrue(req.getHeader("User-Agent")!!.startsWith("AppCIMUC-Academic/"))
        assertEquals(0, req.bodySize)
    }

    @Test fun opcionalesAusentesNulosOVaciosNoInventanDatos() {
        val r = convertir(json("""[{}, {"title":null,"DOI":null,"published":null}, {"title":[],"published":{"date-parts":[[]]}}]""")) as ResultadoBibliografia.Exito
        assertEquals(3, r.publicaciones.size)
        r.publicaciones.forEach {
            assertEquals("Título no disponible", it.titulo); assertNull(it.anio); assertNull(it.doi); assertNull(it.enlaceDoi)
        }
    }

    @Test fun listaVaciaEsExitoNoRespuestaInvalida() {
        assertEquals(ResultadoBibliografia.Exito(emptyList()), convertir(json()))
    }

    @Test fun envolturaOElementosMalformadosNoSeConfundenConVacio() {
        for (body in listOf("{}", """{"status":"ok","message-type":"work-list","message":{}}""",
            json("null"), json("{}"), json("[null]"), json("[1]"), json("""[{"title":17}]"""),
            json("""[{"DOI":false}]"""), json("""[{"published":{"date-parts":[2021]}}]"""),
            json("""[{"published":{"date-parts":[["2021"]]}}]"""))) {
            assertEquals(ErrorBibliografia.RESPUESTA_INVALIDA, (convertir(body) as ResultadoBibliografia.Fallo).tipo)
        }
        assertTrue(convertirCrossref(null) is ResultadoBibliografia.Fallo)
    }

    @Test fun limitaACincoYNoUsaUrlsRemotasODoiInvalidos() {
        val entrada = """{"title":["  Madera  "],"published":{"date-parts":[[0]]},"DOI":"https://evil.test/","URL":"https://evil.test/"}"""
        val r = convertir(json((1..7).joinToString(",", "[", "]") { entrada })) as ResultadoBibliografia.Exito
        assertEquals(5, r.publicaciones.size)
        assertEquals("Madera", r.publicaciones.first().titulo)
        assertNull(r.publicaciones.first().anio)
        assertNull(r.publicaciones.first().enlaceDoi)
        val seguro = PublicacionExterna("Prueba", null, "10.1234/a?b#c").enlaceDoi!!
        assertEquals("https://doi.org/10.1234/a%3Fb%23c", seguro)
    }

    @Test fun separaPeticionesSinEsperarNiReintentarAutomaticamente() = runBlocking {
        responder()
        assertTrue(repo.consultar() is ResultadoBibliografia.Exito)
        assertEquals(1000, (repo.consultar() as ResultadoBibliografia.Fallo).esperaMillis)
        ahora = 999
        assertEquals(1, (repo.consultar() as ResultadoBibliografia.Fallo).esperaMillis)
        assertEquals(1, server.requestCount)
        ahora = 1000; responder()
        assertTrue(repo.consultar() is ResultadoBibliografia.Exito)
        assertEquals(2, server.requestCount)
    }

    @Test fun rechazaSolicitudesSimultaneasInclusoDeDistintosConsumidores() = runBlocking {
        val entrada = CompletableDeferred<Unit>(); val salida = CompletableDeferred<Unit>()
        var llamadas = 0
        val api = object : CrossrefApi {
            override suspend fun consultar(titulo: String, cantidad: Int, campos: String): Response<JsonObject> {
                llamadas++; entrada.complete(Unit); salida.await()
                return Response.success(JsonParser.parseString(json()).asJsonObject)
            }
        }
        val compartido = BibliografiaRemotaRepository(api, { ahora })
        val primera = async { compartido.consultar() }
        entrada.await()
        assertEquals(ErrorBibliografia.ESPERA, (compartido.consultar() as ResultadoBibliografia.Fallo).tipo)
        assertEquals(1, llamadas)
        salida.complete(Unit); assertTrue(primera.await() is ResultadoBibliografia.Exito)
    }

    @Test fun respeta429RetryAfterSegundosYExigeNuevaAccion() = runBlocking {
        responder("{}", 429, "7")
        val r = repo.consultar() as ResultadoBibliografia.Fallo
        assertEquals(ErrorBibliografia.LIMITE, r.tipo); assertEquals(429, r.codigoHttp); assertEquals(7000, r.esperaMillis)
        ahora = 6999; assertEquals(1, (repo.consultar() as ResultadoBibliografia.Fallo).esperaMillis)
        assertEquals(1, server.requestCount)
        ahora = 7000; responder()
        assertTrue(repo.consultar() is ResultadoBibliografia.Exito)
        assertEquals(2, server.requestCount)
    }

    @Test fun fechaHttpUsaDateServidorYNoRelojLocalDesfasado() = runBlocking {
        responder("{}", 429, "Sun, 29 Nov 2026 12:00:10 GMT", "Sun, 29 Nov 2026 12:00:00 GMT")
        assertEquals(10_000, (repo.consultar() as ResultadoBibliografia.Fallo).esperaMillis)
        assertEquals(1000L, esperaRetryAfter("Sun, 29 Nov 2026 12:00:01 GMT", null, 1795953600000L))
    }

    @Test fun sinRetryAfterValido429EsperaUnMinutoYEvitaDesbordes() = runBlocking {
        responder("{}", 429, "invalido")
        assertEquals(60_000, (repo.consultar() as ResultadoBibliografia.Fallo).esperaMillis)
        assertNull(esperaRetryAfter("-1", null, 0))
        assertEquals(Long.MAX_VALUE, esperaRetryAfter("999999999999999999999999", null, 0))
        assertEquals(Long.MAX_VALUE, sumarSinDesbordar(10, Long.MAX_VALUE))
        assertEquals(0L, esperaRetryAfter("Sun, 29 Nov 2026 12:00:00 GMT", "Sun, 29 Nov 2026 12:00:10 GMT", 0))
    }

    @Test fun otrosErroresHttpTambienRespetanRetryAfter() = runBlocking {
        responder("{}", 503, "3")
        val r = repo.consultar() as ResultadoBibliografia.Fallo
        assertEquals(ErrorBibliografia.HTTP, r.tipo); assertEquals(503, r.codigoHttp); assertEquals(3000, r.esperaMillis)
        assertEquals(3000, (repo.consultar() as ResultadoBibliografia.Fallo).esperaMillis)
        assertEquals(1, server.requestCount)
    }

    @Test fun jsonIncorrectoNoConfirmaExitoNiSeConfundeConVacio() = runBlocking {
        responder("no-es-json")
        assertEquals(ErrorBibliografia.RESPUESTA_INVALIDA, (repo.consultar() as ResultadoBibliografia.Fallo).tipo)
        assertEquals(1, server.requestCount)
    }

    @Test fun timeoutNoReintenta() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertEquals(ErrorBibliografia.CONEXION, (repo.consultar() as ResultadoBibliografia.Fallo).tipo)
        assertEquals(1, server.requestCount)
    }
}
