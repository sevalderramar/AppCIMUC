package com.example.appcimuc.participacion.client

import com.example.appcimuc.participacion.service.CatalogoNoDisponible
import com.example.appcimuc.participacion.service.ProyectoNoElegible
import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress

// Servidor HTTP doble local, no el microservicio Catálogo real.
class HttpCatalogoClientTest {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private fun cliente(status: Int, body: String, pausa: Long = 0): HttpCatalogoClient {
        server.createContext("/api/v1/proyectos/proy-energia") { exchange ->
            try {
                if (pausa > 0) Thread.sleep(pausa)
                val bytes = body.toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } catch (_: Exception) { exchange.close() }
        }
        server.start()
        return HttpCatalogoClient("http://127.0.0.1:${server.address.port}", 100, if (pausa > 0) 50 else 1000)
    }
    @AfterEach fun cerrar() { server.stop(0) }
    @Test fun `interpreta DTO real de catalogo ignorando campos ajenos`() {
        val dto = cliente(200, """{"id":"proy-energia","titulo":"Ficticio","aceptaPostulaciones":true,"cuposDisponibles":2,"puedePostular":true}""").obtener("proy-energia")
        assertThat(dto.aceptaPostulaciones).isTrue()
        assertThat(dto.cuposDisponibles).isEqualTo(2)
    }
    @Test fun `404 significa proyecto no elegible`() {
        assertThrows(ProyectoNoElegible::class.java) { cliente(404, "{}").obtener("proy-energia") }
    }
    @Test fun `500 no expone cuerpo remoto`() {
        assertThrows(CatalogoNoDisponible::class.java) { cliente(500, "detalle ficticio interno").obtener("proy-energia") }
    }
    @Test fun `JSON remoto invalido se trata como indisponibilidad`() {
        assertThrows(CatalogoNoDisponible::class.java) { cliente(200, "no-json").obtener("proy-energia") }
    }
    @Test fun `id distinto no se acepta`() {
        assertThrows(CatalogoNoDisponible::class.java) { cliente(200, """{"id":"otro","aceptaPostulaciones":true,"cuposDisponibles":2}""").obtener("proy-energia") }
    }
    @Test fun `tiempo de lectura acotado`() {
        assertThrows(CatalogoNoDisponible::class.java) { cliente(200, "{}", 300).obtener("proy-energia") }
    }
}
