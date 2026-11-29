package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.io.EOFException
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

interface CrossrefApi {
    @GET("works")
    suspend fun consultar(@Query("query.title") titulo: String = "cross laminated timber",
        @Query("rows") cantidad: Int = 5,
        @Query("select") campos: String = "DOI,title,published"): Response<JsonObject>
}

interface BibliografiaRepository { suspend fun consultar(): ResultadoBibliografia }

object ConexionCrossref {
    // Una instancia por proceso: salir/entrar a la ruta no evade el límite del proveedor.
    val repository: BibliografiaRepository by lazy { BibliografiaRemotaRepository(api()) }

    fun api(url: String = "https://api.crossref.org/", cliente: OkHttpClient = cliente()): CrossrefApi =
        Retrofit.Builder().baseUrl(url).client(cliente).addConverterFactory(GsonConverterFactory.create())
            .build().create(CrossrefApi::class.java)

    fun cliente(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS).retryOnConnectionFailure(false)
        .followRedirects(false).followSslRedirects(false)
        .addInterceptor { cadena -> cadena.proceed(cadena.request().newBuilder()
            .header("User-Agent", "AppCIMUC-Academic/1.0 (bibliography; public Crossref API)").build()) }
        .build()
}

class BibliografiaRemotaRepository(
    private val api: CrossrefApi,
    private val relojMonotono: () -> Long = { System.nanoTime() / 1_000_000 },
    private val relojEpoch: () -> Long = System::currentTimeMillis
) : BibliografiaRepository {
    private val exclusividad = Mutex()
    @Volatile private var disponibleDesde: Long? = null

    override suspend fun consultar(): ResultadoBibliografia {
        if (!exclusividad.tryLock()) return ResultadoBibliografia.Fallo(ErrorBibliografia.ESPERA, esperaMillis = 1000)
        var peticionIniciada = false
        try {
            val espera = disponibleDesde?.let { (it - relojMonotono()).coerceAtLeast(0) } ?: 0L
            if (espera > 0) return ResultadoBibliografia.Fallo(ErrorBibliografia.ESPERA, esperaMillis = espera)
            peticionIniciada = true
            val r = api.consultar()
            val retry = esperaRetryAfter(r.headers()["Retry-After"], r.headers()["Date"], relojEpoch())
            val pausa = maxOf(1000L, retry ?: if (r.code() == 429) 60_000L else 0L)
            disponibleDesde = sumarSinDesbordar(relojMonotono(), pausa)
            return when {
                r.code() == 429 -> ResultadoBibliografia.Fallo(ErrorBibliografia.LIMITE, 429, pausa)
                r.code() != 200 -> ResultadoBibliografia.Fallo(ErrorBibliografia.HTTP, r.code(), pausa)
                else -> convertirCrossref(r.body())
            }
        } catch (e: CancellationException) { throw e }
        catch (_: JsonParseException) { return ResultadoBibliografia.Fallo(ErrorBibliografia.RESPUESTA_INVALIDA, esperaMillis = 1000) }
        catch (_: MalformedJsonException) { return ResultadoBibliografia.Fallo(ErrorBibliografia.RESPUESTA_INVALIDA, esperaMillis = 1000) }
        catch (_: EOFException) { return ResultadoBibliografia.Fallo(ErrorBibliografia.RESPUESTA_INVALIDA, esperaMillis = 1000) }
        catch (_: IOException) { return ResultadoBibliografia.Fallo(ErrorBibliografia.CONEXION, esperaMillis = 1000) }
        catch (_: IllegalStateException) { return ResultadoBibliografia.Fallo(ErrorBibliografia.RESPUESTA_INVALIDA, esperaMillis = 1000) }
        finally {
            if (peticionIniciada) disponibleDesde = maxOf(disponibleDesde ?: Long.MIN_VALUE, sumarSinDesbordar(relojMonotono(), 1000))
            exclusividad.unlock()
        }
    }
}

internal fun sumarSinDesbordar(base: Long, incremento: Long): Long =
    if (base > Long.MAX_VALUE - incremento) Long.MAX_VALUE else base + incremento

// Retry-After admite delta-seconds o HTTP-date. Date del servidor evita adelantar por desfase local.
internal fun esperaRetryAfter(valor: String?, fechaServidor: String?, ahora: Long): Long? {
    val texto = valor?.trim() ?: return null
    if (texto.matches(Regex("[0-9]+"))) {
        val segundos = texto.toLongOrNull() ?: return Long.MAX_VALUE
        return if (segundos > Long.MAX_VALUE / 1000) Long.MAX_VALUE else segundos * 1000
    }
    fun fecha(s: String?): Long? {
        if (s == null) return null
        val formato = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
            isLenient = false; timeZone = TimeZone.getTimeZone("GMT")
        }
        val posicion = ParsePosition(0)
        return formato.parse(s, posicion)?.time?.takeIf { posicion.index == s.length }
    }
    val destino = fecha(texto) ?: return null
    return (destino - (fecha(fechaServidor) ?: ahora)).coerceAtLeast(0)
}

// JsonObject conserva tipos: Gson no debe convertir silenciosamente números en títulos o DOI.
internal fun convertirCrossref(raiz: JsonObject?): ResultadoBibliografia {
    fun invalida() = ResultadoBibliografia.Fallo(ErrorBibliografia.RESPUESTA_INVALIDA, esperaMillis = 1000)
    return try {
        require(raiz != null && cadenaOpcional(raiz.get("status")) == "ok")
        require(cadenaOpcional(raiz.get("message-type")) == "work-list")
        val mensaje = raiz.get("message")
        require(mensaje != null && mensaje.isJsonObject)
        val items = mensaje.asJsonObject.get("items")
        require(items != null && items.isJsonArray)
        val publicaciones = items.asJsonArray.map { item ->
            require(item.isJsonObject)
            val objeto = item.asJsonObject
            val titulos = objeto.get("title")
            require(titulos == null || titulos.isJsonNull || titulos.isJsonArray)
            val titulo = titulos?.takeUnless { it.isJsonNull }?.asJsonArray
                ?.mapNotNull { cadenaOpcional(it)?.trim()?.takeIf(String::isNotEmpty) }
                ?.firstOrNull() ?: "Título no disponible"
            val doi = cadenaOpcional(objeto.get("DOI"))?.trim()?.takeIf {
                Regex("10\\.[0-9]{4,9}/\\S+", RegexOption.IGNORE_CASE).matches(it)
            }
            val fecha = objeto.get("published")
            require(fecha == null || fecha.isJsonNull || fecha.isJsonObject)
            val partes = fecha?.takeUnless { it.isJsonNull }?.asJsonObject?.get("date-parts")
            require(partes == null || partes.isJsonNull || partes.isJsonArray)
            val primera = partes?.takeUnless { it.isJsonNull }?.asJsonArray?.firstOrNull()
            require(primera == null || primera.isJsonNull || primera.isJsonArray)
            val anioJson = primera?.takeUnless { it.isJsonNull }?.asJsonArray?.firstOrNull()
            require(anioJson == null || anioJson.isJsonNull ||
                (anioJson.isJsonPrimitive && anioJson.asJsonPrimitive.isNumber))
            val anio = anioJson?.takeUnless { it.isJsonNull }?.asString?.toIntOrNull()?.takeIf { it in 1..9999 }
            PublicacionExterna(titulo, anio, doi)
        }
        ResultadoBibliografia.Exito(publicaciones.take(5))
    } catch (_: IllegalArgumentException) { invalida() }
      catch (_: IllegalStateException) { invalida() }
}

private fun cadenaOpcional(elemento: JsonElement?): String? {
    if (elemento == null || elemento.isJsonNull) return null
    require(elemento.isJsonPrimitive && elemento.asJsonPrimitive.isString)
    return elemento.asString
}
