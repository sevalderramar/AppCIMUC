package com.example.appcimuc.catalogo

import org.assertj.core.api.Assertions.assertThat
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

// No sustituye datasource: solo se ejecuta con la tarea postgresTest y entorno explícito.
@Tag("postgres")
@SpringBootTest
@AutoConfigureMockMvc
class ProyectoPostgresTest {
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var flyway: Flyway
    @Autowired lateinit var mvc: MockMvc

    @Test
    fun `PostgreSQL real aplica ambas migraciones una sola vez`() {
        jdbc.dataSource!!.connection.use {
            assertThat(it.metaData.databaseProductName).isEqualTo("PostgreSQL")
        }
        assertThat(flyway.info().applied().map { it.version.toString() }).contains("1", "2")
        assertThat(flyway.migrate().migrationsExecuted).isZero()
        assertThat(jdbc.queryForObject("SELECT count(*) FROM proyecto_referencia", Long::class.java))
            .isEqualTo(3L)
    }

    @Test
    fun `endpoint obtiene los tres proyectos desde PostgreSQL`() {
        val proyectos = listOf(
            Triple("proy-reciclaje", "Materiales reciclados", 0),
            Triple("proy-energia", "Eficiencia de procesos", 2),
            Triple("proy-mezclas", "Diseño de mezclas", 1)
        )
        proyectos.forEach { (id, titulo, cupos) ->
            mvc.get("/api/v1/proyectos/$id").andExpect {
                status { isOk() }
                jsonPath("$.id") { value(id) }
                jsonPath("$.titulo") { value(titulo) }
                jsonPath("$.cuposDisponibles") { value(cupos) }
                jsonPath("$.aceptaPostulaciones") { value(cupos > 0) }
                jsonPath("$.puedePostular") { value(cupos > 0) }
            }
        }
        mvc.get("/api/v1/proyectos/no-existe").andExpect {
            status { isNotFound() }
            jsonPath("$.codigo") { value("PROYECTO_NO_ENCONTRADO") }
        }
    }
}
