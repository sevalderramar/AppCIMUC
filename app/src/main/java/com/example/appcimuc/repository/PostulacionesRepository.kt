package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.net.URI
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

interface PostulacionesRepository { suspend fun crear(solicitud: CrearSolicitudDto): ResultadoPostulacion }

class PostulacionesRemotasRepository(private val apiInyectada: SolicitudesApi? = null) : PostulacionesRepository {
    private val gson = Gson()
    private val api by lazy { apiInyectada ?: ConexionParticipacion.api() }

    override suspend fun crear(solicitud: CrearSolicitudDto): ResultadoPostulacion {
        if (apiInyectada == null && ConexionParticipacion.baseUrl.isBlank()) {
            return ResultadoPostulacion.Fallo("El backend no está configurado para esta variante de la aplicación.")
        }
        return try {
            val respuesta = api.crear(solicitud)
            if (respuesta.code() == 201) {
                val dto = respuesta.body()
                val location = respuesta.headers()["Location"]
                if (dto != null && valido(dto, solicitud, location)) ResultadoPostulacion.Registrada(requireNotNull(dto.id))
                else incierto("La respuesta no confirma un registro válido.")
            } else {
                val error = runCatching {
                    respuesta.errorBody()?.charStream()?.use { gson.fromJson(it, SolicitudErrorDto::class.java) }
                }.getOrNull()
                when (respuesta.code()) {
                    400 -> ResultadoPostulacion.Fallo("Revisa los datos indicados por el servidor.", error?.campos.orEmpty())
                    422 -> ResultadoPostulacion.Fallo("El proyecto no existe o no está habilitado para postular.")
                    503 -> incierto("El servicio de Catálogo no está disponible. Intenta más tarde.")
                    else -> incierto("No se pudo confirmar el registro en el backend.")
                }
            }
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: IOException) {
            incierto("Sin conexión o tiempo de espera agotado.")
        } catch (_: Exception) {
            incierto("No se recibió una respuesta válida del backend.")
        }
    }

    private fun incierto(mensaje: String) = ResultadoPostulacion.Fallo(
        "$mensaje No se sabe si el servidor guardó la solicitud. Reintentar podría duplicarla.", registroIncierto = true)

    private fun valido(d: SolicitudRespuestaDto, r: CrearSolicitudDto, location: String?): Boolean {
        val id = d.id ?: return false
        if (runCatching { UUID.fromString(id).toString().equals(id, ignoreCase = true) }.getOrDefault(false).not()) return false
        if (location == null || runCatching { URI(location).path }.getOrNull() != "/api/v1/solicitudes/$id") return false
        return d.proyectoId == r.proyectoId && d.nombre == r.nombre.trim() && d.correo == r.correo.trim() &&
            d.institucion == r.institucion.trim() && d.motivacion == r.motivacion.trim() &&
            d.estado == "PENDIENTE" && d.version == 0L && fechaValida(d.creadaEn) && fechaValida(d.actualizadaEn)
    }

    private fun fechaValida(fecha: String?): Boolean {
        if (fecha == null || !Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z").matches(fecha)) return false
        val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).apply {
            isLenient = false; timeZone = TimeZone.getTimeZone("UTC")
        }
        val posicion = ParsePosition(0)
        return formato.parse(fecha.take(19), posicion) != null && posicion.index == 19
    }
}
