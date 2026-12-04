package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.io.EOFException
import java.io.IOException
import java.net.URI
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

interface ContextoMaterialApi {
    @GET("api/rest_v1/page/summary/${FuenteContextoMaterial.ARTICULO_TITULO}")
    suspend fun consultar(): Response<ResponseBody>
}

interface ContextoMaterialRepository { suspend fun consultar(): ResultadoContextoMaterial }

object ConexionContextoMaterial {
    // Compartido por proceso: cerrar/abrir el detalle no elude Retry-After ni el bloqueo.
    val repository: ContextoMaterialRepository by lazy { ContextoMaterialRemotoRepository(api()) }

    fun cliente(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS).retryOnConnectionFailure(false)
        .followRedirects(false).followSslRedirects(false)
        .addInterceptor { cadena ->
            cadena.proceed(cadena.request().newBuilder().header("User-Agent",
                "AppCIMUC/1.0 (material-context; https://github.com/sevalderramar/AppCIMUC)").build())
        }.build()

    fun api(url: String = FuenteContextoMaterial.BASE_URL, cliente: OkHttpClient = cliente()): ContextoMaterialApi =
        Retrofit.Builder().baseUrl(url).client(cliente).addConverterFactory(GsonConverterFactory.create())
            .build().create(ContextoMaterialApi::class.java)
}

class ContextoMaterialRemotoRepository(
    private val api: ContextoMaterialApi,
    private val relojMonotono: () -> Long = { System.nanoTime() / 1_000_000 },
    private val relojEpoch: () -> Long = System::currentTimeMillis
) : ContextoMaterialRepository {
    private val exclusividad = Mutex()
    private var disponibleDesde = Long.MIN_VALUE

    override suspend fun consultar(): ResultadoContextoMaterial {
        if (!exclusividad.tryLock()) return ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.ESPERA)
        try {
            val ahora = relojMonotono()
            if (disponibleDesde > ahora) return ResultadoContextoMaterial.Fallo(
                ErrorContextoMaterial.ESPERA, esperaMillis = restanteContexto(disponibleDesde, ahora))
            val respuesta = api.consultar()
            val pausa = esperaContextoRetryAfter(respuesta.headers()["Retry-After"], respuesta.headers()["Date"], relojEpoch())
                ?: if (respuesta.code() == 429) 60_000L else 0L
            disponibleDesde = sumarEsperaContexto(relojMonotono(), pausa)
            if (respuesta.code() != 200) {
                respuesta.body()?.close()
                respuesta.errorBody()?.close()
                return ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.HTTP, respuesta.code(), pausa)
            }
            return respuesta.body()?.use { cuerpo ->
                val json = JsonParser.parseString(cuerpo.string())
                if (json.isJsonObject) convertirContextoMaterial(json.asJsonObject) else invalidoContexto()
            } ?: invalidoContexto()
        } catch (e: CancellationException) { throw e }
        catch (_: JsonParseException) { return invalidoContexto() }
        catch (_: MalformedJsonException) { return invalidoContexto() }
        catch (_: EOFException) { return invalidoContexto() }
        catch (_: IllegalStateException) { return invalidoContexto() }
        catch (_: IOException) { return ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.CONEXION) }
        finally { exclusividad.unlock() }
    }
}

private fun invalidoContexto() = ResultadoContextoMaterial.Fallo(ErrorContextoMaterial.RESPUESTA_INVALIDA)

internal fun convertirContextoMaterial(raiz: JsonObject?): ResultadoContextoMaterial = try {
    fun texto(objeto: JsonObject, campo: String): String {
        val valor = objeto.get(campo)
        require(valor != null && valor.isJsonPrimitive && valor.asJsonPrimitive.isString)
        return valor.asString.also { require(it.isNotBlank()) }
    }
    require(raiz != null && texto(raiz, "type") == "standard" && texto(raiz, "lang") == FuenteContextoMaterial.IDIOMA)
    val titulo = texto(raiz, "title")
    val extracto = texto(raiz, "extract")
    val enlace = texto(raiz.getAsJsonObject("content_urls").getAsJsonObject("desktop"), "page")
    require(enlaceArticuloContextoValido(enlace))
    // No se recorta, traduce ni transforma el extracto: se presenta tal como llega en `extract`.
    ResultadoContextoMaterial.Exito(ContextoMaterial(titulo, extracto, enlace))
} catch (_: IllegalArgumentException) { invalidoContexto() }
  catch (_: IllegalStateException) { invalidoContexto() }
  catch (_: NullPointerException) { invalidoContexto() }
  catch (_: ClassCastException) { invalidoContexto() }

internal fun enlaceArticuloContextoValido(enlace: String): Boolean = try {
    val uri = URI(enlace)
    uri.scheme == "https" && uri.host == FuenteContextoMaterial.HOST && uri.port == -1 &&
        uri.userInfo == null && uri.rawPath == "/wiki/${FuenteContextoMaterial.ARTICULO_TITULO}" &&
        uri.rawQuery == null && uri.rawFragment == null
} catch (_: java.net.URISyntaxException) { false }

internal fun sumarEsperaContexto(base: Long, espera: Long): Long =
    if (base > Long.MAX_VALUE - espera) Long.MAX_VALUE else base + espera

internal fun restanteContexto(fin: Long, ahora: Long): Long =
    if (fin <= ahora) 0 else if (ahora < 0 && fin > Long.MAX_VALUE + ahora) Long.MAX_VALUE else fin - ahora

internal fun esperaContextoRetryAfter(valor: String?, fechaServidor: String?, ahora: Long): Long? {
    val texto = valor?.trim() ?: return null
    if (texto.matches(Regex("[0-9]+"))) {
        val segundos = texto.toLongOrNull() ?: return Long.MAX_VALUE
        return if (segundos > Long.MAX_VALUE / 1000) Long.MAX_VALUE else segundos * 1000
    }
    fun fecha(valorFecha: String?): Long? {
        if (valorFecha == null) return null
        val formato = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
            isLenient = false; timeZone = TimeZone.getTimeZone("GMT")
        }
        val posicion = ParsePosition(0)
        return formato.parse(valorFecha, posicion)?.time?.takeIf { posicion.index == valorFecha.length }
    }
    val destino = fecha(texto) ?: return null
    return restanteContexto(destino, fecha(fechaServidor) ?: ahora)
}
