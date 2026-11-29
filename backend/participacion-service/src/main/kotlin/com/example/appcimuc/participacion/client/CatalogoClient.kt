package com.example.appcimuc.participacion.client

import com.example.appcimuc.participacion.service.CatalogoNoDisponible
import com.example.appcimuc.participacion.service.ProyectoNoElegible
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import java.time.Duration

data class ProyectoCatalogoDto(
    val id: String,
    val aceptaPostulaciones: Boolean?,
    val cuposDisponibles: Int?
)

interface CatalogoClient { fun obtener(id: String): ProyectoCatalogoDto }

@Component
class HttpCatalogoClient(
    @Value("\${catalogo.base-url}") baseUrl: String,
    @Value("\${catalogo.connect-timeout-ms}") connectTimeoutMs: Int,
    @Value("\${catalogo.read-timeout-ms}") readTimeoutMs: Int
) : CatalogoClient {
    private val http: RestClient

    init {
        require(connectTimeoutMs in 1..10000 && readTimeoutMs in 1..30000) { "Tiempos límite de Catálogo fuera de rango." }
        val factory = SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(Duration.ofMillis(connectTimeoutMs.toLong()))
            setReadTimeout(Duration.ofMillis(readTimeoutMs.toLong()))
        }
        http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build()
    }

    override fun obtener(id: String): ProyectoCatalogoDto {
        try {
            val proyecto = http.get().uri("/api/v1/proyectos/{id}", id).retrieve()
                .body(ProyectoCatalogoDto::class.java) ?: throw CatalogoNoDisponible()
            if (proyecto.id != id) throw CatalogoNoDisponible()
            return proyecto
        } catch (error: RestClientResponseException) {
            if (error.statusCode.value() == 404) throw ProyectoNoElegible()
            throw CatalogoNoDisponible()
        } catch (_: Exception) {
            // Sin copiar cuerpos HTTP, IDs o datos privados al error público.
            throw CatalogoNoDisponible()
        }
    }
}
