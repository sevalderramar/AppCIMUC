package com.example.appcimuc.repository

import com.example.appcimuc.model.*
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

interface GestionSolicitudesRepository {
    suspend fun listar(proyectoId: String, page: Int): ResultadoGestion<PaginaSolicitudesDto>
    suspend fun consultar(id: String): ResultadoGestion<SolicitudRespuestaDto>
    suspend fun editar(id: String, solicitud: EditarSolicitudDto): ResultadoGestion<SolicitudRespuestaDto>
    suspend fun cancelar(id: String, version: Long): ResultadoGestion<SolicitudRespuestaDto>
    suspend fun eliminar(id: String, version: Long): ResultadoGestion<Unit>
}

class GestionSolicitudesRemotasRepository(private val apiInyectada: SolicitudesApi? = null) : GestionSolicitudesRepository {
    private val api by lazy { apiInyectada ?: ConexionParticipacion.api() }
    private val gson = Gson()

    override suspend fun listar(proyectoId: String, page: Int) = ejecutar(false) {
        val r = api.listar(proyectoId, page, 20)
        val p = r.body()
        if (r.code() != 200) error(r, false)
        else if (p == null || p.page != page || p.size != 20 || p.totalElements == null || p.totalElements < 0 ||
            p.totalPages == null || p.totalPages < 0 || p.items == null || p.items.size > 20 ||
            p.totalPages.toLong() != (p.totalElements + 19) / 20 ||
            p.items.size.toLong() != (p.totalElements - page.toLong() * 20).coerceIn(0, 20) ||
            p.items.any { !valida(it) || it.proyectoId != proyectoId } || p.items.map { it.id }.distinct().size != p.items.size)
            invalida(false)
        else ResultadoGestion.Exito(p)
    }

    override suspend fun consultar(id: String) = recibir(id, false) { api.consultar(id) }

    override suspend fun editar(id: String, solicitud: EditarSolicitudDto) = recibir(id, true, {
        it.estado == "PENDIENTE" && it.version == solicitud.version + 1 &&
            it.nombre == solicitud.nombre.trim() && it.correo == solicitud.correo.trim() &&
            it.institucion == solicitud.institucion.trim() && it.motivacion == solicitud.motivacion.trim()
    }) { api.editar(id, solicitud) }

    override suspend fun cancelar(id: String, version: Long) = recibir(id, true, {
        it.estado == "CANCELADA" && it.version == version + 1
    }) { api.cancelar(id, CancelarSolicitudDto(version = version)) }

    override suspend fun eliminar(id: String, version: Long) = ejecutar(true) {
        val r = api.eliminar(id, version)
        if (r.code() == 204) ResultadoGestion.Exito(Unit) else error(r, true)
    }

    private suspend fun recibir(id: String, escritura: Boolean,
        extra: (SolicitudRespuestaDto) -> Boolean = { true },
        peticion: suspend () -> Response<SolicitudRespuestaDto>): ResultadoGestion<SolicitudRespuestaDto> = ejecutar(escritura) {
        val r = peticion()
        val d = r.body()
        if (r.code() != 200) error(r, escritura)
        else if (d == null || !valida(d) || d.id != id || !extra(d)) invalida(escritura)
        else ResultadoGestion.Exito(d)
    }

    private suspend fun <T> ejecutar(escritura: Boolean, accion: suspend () -> ResultadoGestion<T>): ResultadoGestion<T> {
        if (apiInyectada == null && ConexionParticipacion.baseUrl.isBlank())
            return ResultadoGestion.Fallo("El backend no está configurado para esta variante.")
        return try { accion() }
        catch (e: CancellationException) { throw e }
        catch (_: IOException) { incierto("Sin conexión o tiempo de espera agotado.", escritura) }
        catch (_: Exception) { invalida(escritura) }
    }

    private fun error(r: Response<*>, escritura: Boolean): ResultadoGestion.Fallo {
        val campos = if (r.code() == 400) runCatching {
            r.errorBody()?.charStream()?.use { gson.fromJson(it, SolicitudErrorDto::class.java) }?.campos.orEmpty()
        }.getOrDefault(emptyMap()) else emptyMap()
        return when (r.code()) {
            400 -> ResultadoGestion.Fallo("Revisa los datos indicados.", 400, campos)
            404 -> ResultadoGestion.Fallo("La solicitud ya no existe. Actualiza el listado.", 404, requiereConsulta = true)
            409 -> ResultadoGestion.Fallo("La versión o el estado cambió. Consulta de nuevo antes de modificar.", 409, requiereConsulta = true)
            else -> incierto("El backend no confirmó la operación (HTTP ${r.code()}).", escritura)
        }
    }

    private fun invalida(escritura: Boolean) = incierto("Respuesta inválida del backend.", escritura)
    private fun incierto(texto: String, escritura: Boolean) = ResultadoGestion.Fallo(
        texto + if (escritura) " El resultado es incierto. Consulta de nuevo antes de intentar otra modificación." else " Puedes reintentar la consulta.",
        requiereConsulta = escritura)

    private fun valida(d: SolicitudRespuestaDto): Boolean =
        d.id != null && runCatching { UUID.fromString(d.id).toString().equals(d.id, true) }.getOrDefault(false) &&
            !d.proyectoId.isNullOrBlank() && d.proyectoId.length <= 80 &&
            !d.nombre.isNullOrBlank() && d.nombre.length <= 120 &&
            !d.correo.isNullOrBlank() && d.correo.length <= 254 &&
            !d.institucion.isNullOrBlank() && d.institucion.length <= 120 &&
            !d.motivacion.isNullOrBlank() && d.motivacion.length <= 2000 &&
            d.estado in listOf("PENDIENTE", "CANCELADA") && d.version != null && d.version >= 0 &&
            fechaValida(d.creadaEn) && fechaValida(d.actualizadaEn)

    private fun fechaValida(fecha: String?): Boolean {
        if (fecha == null || !Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z").matches(fecha)) return false
        val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).apply {
            isLenient = false; timeZone = TimeZone.getTimeZone("UTC")
        }
        val posicion = ParsePosition(0)
        return formato.parse(fecha.take(19), posicion) != null && posicion.index == 19
    }
}
