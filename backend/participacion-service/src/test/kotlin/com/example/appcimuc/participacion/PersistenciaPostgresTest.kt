package com.example.appcimuc.participacion

import com.example.appcimuc.participacion.dto.CambiarEstadoRequest
import com.example.appcimuc.participacion.model.*
import com.example.appcimuc.participacion.repository.SolicitudRepository
import com.example.appcimuc.participacion.service.SolicitudService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.jdbc.core.JdbcTemplate
import java.util.UUID

@Tag("postgres")
class PersistenciaPostgresTest {
    private fun arrancar() = SpringApplicationBuilder(ParticipacionApplication::class.java)
        .web(WebApplicationType.NONE).profiles("postgres-test").run()

    @Test fun `fila confirmada permanece tras cerrar y volver a arrancar contexto de servicio`() {
        val id = UUID.randomUUID()
        arrancar().use { app ->
            assertThat(app.getBean(JdbcTemplate::class.java).queryForObject("SELECT current_database()", String::class.java))
                .isEqualTo("appcimuc_participacion_test")
            // Fixture persistente propia, no POST: no simula verificación real de Catálogo.
            app.getBean(SolicitudRepository::class.java).saveAndFlush(Solicitud(id = id, proyectoId = "proy-energia",
                nombre = "Persistencia ficticia", correo = "demo@example.test", institucion = "Ficticia", motivacion = "Test de reinicio"))
        }
        arrancar().use { app ->
            val service = app.getBean(SolicitudService::class.java)
            val dto = service.obtener(id)
            assertThat(dto.nombre).isEqualTo("Persistencia ficticia")
            assertThat(dto.estado).isEqualTo(EstadoSolicitud.PENDIENTE)
            assertThat(dto.version).isZero()
            val cancelada = service.cancelar(id, CambiarEstadoRequest(EstadoSolicitud.CANCELADA, dto.version))
            service.eliminar(id, cancelada.version)
            assertThat(app.getBean(SolicitudRepository::class.java).existsById(id)).isFalse()
        }
    }
}
