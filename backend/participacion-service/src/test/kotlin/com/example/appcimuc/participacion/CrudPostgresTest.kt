package com.example.appcimuc.participacion

import com.example.appcimuc.participacion.client.*
import com.example.appcimuc.participacion.dto.CambiarEstadoRequest
import com.example.appcimuc.participacion.model.*
import com.example.appcimuc.participacion.repository.SolicitudRepository
import com.example.appcimuc.participacion.service.*
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.persistence.EntityManagerFactory
import jakarta.persistence.OptimisticLockException
import org.assertj.core.api.Assertions.assertThat
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.*
import org.mockito.ArgumentMatchers.anyString
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.*
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

// PostgreSQL/JPA/Flyway reales; SOLO Catálogo es doble. Sin transacción envolvente de prueba.
@Tag("postgres")
@SpringBootTest
@AutoConfigureMockMvc
class CrudPostgresTest {
    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var mapper: ObjectMapper
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var flyway: Flyway
    @Autowired lateinit var repo: SolicitudRepository
    @Autowired lateinit var service: SolicitudService
    @Autowired lateinit var emf: EntityManagerFactory
    @MockitoBean lateinit var catalogo: CatalogoClient
    private val propios = mutableListOf<UUID>()
    private val proyecto = "prueba-ficticia-${UUID.randomUUID()}"

    @BeforeEach fun preparar() {
        assertThat(jdbc.queryForObject("SELECT current_database()", String::class.java)).isEqualTo("appcimuc_participacion_test")
        given(catalogo.obtener(anyString())).willAnswer { ProyectoCatalogoDto(it.getArgument(0), true, 2) }
    }
    @AfterEach fun limpiarSoloPropios() {
        propios.forEach { id ->
            if (repo.existsById(id)) {
                var dto = service.obtener(id)
                if (dto.estado == EstadoSolicitud.PENDIENTE) dto = service.cancelar(id, CambiarEstadoRequest(EstadoSolicitud.CANCELADA, dto.version))
                service.eliminar(id, dto.version)
            }
        }
    }
    private fun crear(): UUID {
        val resultado = mvc.post("/api/v1/solicitudes") {
            contentType = MediaType.APPLICATION_JSON
            content = mapper.writeValueAsString(mapOf("proyectoId" to proyecto, "nombre" to "Persona ficticia",
                "correo" to "demo@example.test", "institucion" to "Institución ficticia", "motivacion" to "Motivo ficticio"))
        }.andExpect { status { isCreated() }; jsonPath("$.version") { value(0) }; jsonPath("$.estado") { value("PENDIENTE") } }.andReturn()
        return UUID.fromString(mapper.readTree(resultado.response.contentAsString)["id"].asText()).also {
            propios += it
            assertThat(resultado.response.getHeader("Location")).isEqualTo("/api/v1/solicitudes/$it")
        }
    }
    private fun edicion(version: Long) = mapper.writeValueAsString(mapOf("nombre" to "Persona editada ficticia",
        "correo" to "editada@example.test", "institucion" to "Ejemplo editado", "motivacion" to "Motivo editado", "version" to version))

    @Test fun `migracion CRUD completo paginacion estable y conflictos HTTP`() {
        jdbc.dataSource!!.connection.use { assertThat(it.metaData.databaseProductName).isEqualTo("PostgreSQL") }
        assertThat(flyway.info().applied().map { it.version.toString() }).containsExactly("1")
        assertThat(flyway.migrate().migrationsExecuted).isZero()
        val ids = List(3) { crear() }
        // Empate de fecha deliberado para demostrar el desempate estable por UUID.
        ids.forEach { jdbc.update("UPDATE solicitud SET creada_en=? WHERE id=?", Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")), it) }
        val ordenados = ids.map(UUID::toString).sorted()
        mvc.get("/api/v1/solicitudes?proyectoId=$proyecto&page=0&size=2").andExpect {
            status { isOk() }; jsonPath("$.items.length()") { value(2) }; jsonPath("$.totalElements") { value(3) }
            jsonPath("$.items[0].id") { value(ordenados[0]) }; jsonPath("$.items[1].id") { value(ordenados[1]) }
        }
        mvc.get("/api/v1/solicitudes?proyectoId=$proyecto&page=1&size=2").andExpect {
            status { isOk() }; jsonPath("$.items[0].id") { value(ordenados[2]) }; jsonPath("$.totalPages") { value(2) }
        }
        mvc.get("/api/v1/solicitudes?proyectoId=no-existe").andExpect { status { isOk() }; jsonPath("$.items.length()") { value(0) } }
        mvc.get("/api/v1/solicitudes?page=-1").andExpect { status { isBadRequest() } }
        mvc.get("/api/v1/solicitudes?size=101").andExpect { status { isBadRequest() } }
        mvc.get("/api/v1/solicitudes/${UUID.randomUUID()}").andExpect { status { isNotFound() } }
        val id = ids.first()
        mvc.delete("/api/v1/solicitudes/$id?version=0").andExpect { status { isConflict() } }
        mvc.get("/api/v1/solicitudes/$id").andExpect { status { isOk() }; jsonPath("$.proyectoId") { value(proyecto) } }
        mvc.put("/api/v1/solicitudes/$id") { contentType = MediaType.APPLICATION_JSON; content = edicion(0) }.andExpect {
            status { isOk() }; jsonPath("$.version") { value(1) }; jsonPath("$.nombre") { value("Persona editada ficticia") }
            jsonPath("$.proyectoId") { value(proyecto) }
        }
        mvc.put("/api/v1/solicitudes/$id") { contentType = MediaType.APPLICATION_JSON; content = edicion(0) }.andExpect { status { isConflict() } }
        mvc.patch("/api/v1/solicitudes/$id/estado") { contentType = MediaType.APPLICATION_JSON; content = """{"estado":"CANCELADA","version":0}""" }.andExpect { status { isConflict() } }
        mvc.patch("/api/v1/solicitudes/$id/estado") { contentType = MediaType.APPLICATION_JSON; content = """{"estado":"PENDIENTE","version":1}""" }.andExpect { status { isBadRequest() } }
        mvc.patch("/api/v1/solicitudes/$id/estado") { contentType = MediaType.APPLICATION_JSON; content = """{"estado":"CANCELADA","version":1}""" }.andExpect {
            status { isOk() }; jsonPath("$.estado") { value("CANCELADA") }; jsonPath("$.version") { value(2) }
        }
        mvc.put("/api/v1/solicitudes/$id") { contentType = MediaType.APPLICATION_JSON; content = edicion(2) }.andExpect { status { isConflict() } }
        mvc.delete("/api/v1/solicitudes/$id").andExpect { status { isBadRequest() } }
        mvc.delete("/api/v1/solicitudes/$id?version=1").andExpect { status { isConflict() } }
        mvc.delete("/api/v1/solicitudes/$id?version=2").andExpect { status { isNoContent() } }
        mvc.get("/api/v1/solicitudes/$id").andExpect { status { isNotFound() } }
    }

    @Test fun `dos transacciones reales detectan escritura perdida con Version`() {
        val id = crear()
        val a = emf.createEntityManager(); val b = emf.createEntityManager()
        try {
            a.transaction.begin(); b.transaction.begin()
            val uno = a.find(Solicitud::class.java, id); val dos = b.find(Solicitud::class.java, id)
            uno.nombre = "Ficticio A"; dos.nombre = "Ficticio B"
            a.transaction.commit()
            val fallo = assertThrows<Exception> { b.transaction.commit() }
            assertThat(generateSequence<Throwable>(fallo) { it.cause }.any {
                it is OptimisticLockException || it.javaClass.simpleName.contains("StaleObjectState")
            }).isTrue()
            assertThat(service.obtener(id).nombre).isEqualTo("Ficticio A")
            assertThat(service.obtener(id).version).isEqualTo(1)
        } finally {
            if (a.transaction.isActive) a.transaction.rollback()
            if (b.transaction.isActive) b.transaction.rollback()
            a.close(); b.close()
        }
    }

    @Test fun `caida y no elegibilidad no dejan filas en PostgreSQL`() {
        val antes = repo.count()
        val body = mapper.writeValueAsString(mapOf("proyectoId" to proyecto, "nombre" to "Ficticio",
            "correo" to "demo@example.test", "institucion" to "Ficticia", "motivacion" to "Ficticia"))
        given(catalogo.obtener(proyecto)).willThrow(CatalogoNoDisponible())
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = body }.andExpect { status { isServiceUnavailable() } }
        assertThat(repo.count()).isEqualTo(antes)
        org.mockito.BDDMockito.willReturn(ProyectoCatalogoDto(proyecto, null, null)).given(catalogo).obtener(proyecto)
        mvc.post("/api/v1/solicitudes") { contentType = MediaType.APPLICATION_JSON; content = body }.andExpect { status { isUnprocessableEntity() } }
        assertThat(repo.count()).isEqualTo(antes)
    }
}
