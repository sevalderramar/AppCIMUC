package com.example.appcimuc.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.appcimuc.model.PreferenciasFiltrosProyectos
import com.example.appcimuc.repository.AppRepository
import org.junit.Assert.*
import org.junit.Test

class ExplorarLogicaTest {
    private val repo = AppRepository()
    private val base = ExplorarUiState(categorias = repo.getCategorias(), anios = listOf(2026, 2025))
    private fun filtrar(estado: ExplorarUiState) =
        filtrarExplorar(estado, repo.getProyectos(), repo.getCapacidades(), repo.getIntegrantes())

    @Test fun filtrosSeCombinanConYYLaBusquedaNormalizaEspaciosYMayusculas() {
        assertEquals(listOf("proy-mezclas"),
            filtrar(base.copy(categoriaId = "cat-materiales", anio = 2026)).proyectos.map { it.id })
        assertEquals(listOf("proy-energia"), filtrar(base.copy(textoProyectos = "  ENERGÍA ")).proyectos.map { it.id })
        assertEquals(listOf("proy-reciclaje"),
            filtrar(base.copy(textoProyectos = "mezclas\t  recicladas")).proyectos.map { it.id }) // descripción
        val sinCoincidencias = filtrar(base.copy(textoProyectos = "inexistente", categoriaId = "cat-procesos"))
        assertEquals(0, sinCoincidencias.cantidadResultados)
        assertEquals(3, sinCoincidencias.totalProyectos)
        assertFalse(sinCoincidencias.catalogoVacio)
        assertTrue(sinCoincidencias.tieneBusquedaOFiltros)
    }

    @Test fun propiedadesDerivadasDependenDelTipoActivo() {
        val estado = filtrar(base.copy(textoProyectos = "x", categoriaId = "cat-procesos",
            textoCapacidades = "ensayos", textoIntegrantes = ""))
        val capacidades = estado.copy(tipo = TipoContenido.CAPACIDADES)
        assertEquals("ensayos", capacidades.texto)
        assertEquals(1, capacidades.cantidadResultados)
        val integrantes = estado.copy(tipo = TipoContenido.INTEGRANTES)
        assertEquals(2, integrantes.cantidadResultados)
        // Los filtros de proyecto no cuentan como filtros en otra pestaña.
        assertFalse(integrantes.tieneBusquedaOFiltros)
        assertTrue(estado.copy(textoProyectos = "", anio = 2026).tieneBusquedaOFiltros)
    }

    @Test fun catalogoVacioSeDistingueDeSinResultados() {
        val vacio = filtrarExplorar(base, emptyList(), emptyList(), emptyList())
        for (tipo in TipoContenido.entries) assertTrue(tipo.name, vacio.copy(tipo = tipo).catalogoVacio)
        val conDatos = filtrar(base.copy(textoIntegrantes = "zzz", tipo = TipoContenido.INTEGRANTES))
        assertFalse(conDatos.catalogoVacio)
        assertEquals(0, conDatos.cantidadResultados)
    }

    @Test fun sinMarcaDeGuardadoSeUsaLaBase() {
        val handle = SavedStateHandle(mapOf(ClavesExplorarGuardado.TIPO to "INTEGRANTES"))
        assertFalse(tieneExplorarGuardado(handle))
        assertSame(base, leerExplorarGuardado(handle, base))
    }

    @Test fun guardarYLeerConservaEntradasPequenasSinResultados() {
        val handle = SavedStateHandle()
        val estado = filtrar(base.copy(tipo = TipoContenido.CAPACIDADES, textoProyectos = "a",
            textoCapacidades = "b", textoIntegrantes = "c", categoriaId = "cat-procesos", anio = 2026))
        guardarExplorar(handle, estado)
        assertTrue(tieneExplorarGuardado(handle))
        assertEquals(estado.copy(proyectos = emptyList(), capacidades = emptyList(), integrantes = emptyList(),
            totalProyectos = 0, totalCapacidades = 0, totalIntegrantes = 0), leerExplorarGuardado(handle, base))
        assertFalse(handle.keys().any { it.contains("resultado") || it.contains("proyectos_") })
    }

    @Test fun entradasRestauradasInvalidasOManipuladasSeSanean() {
        val handle = SavedStateHandle(mapOf(
            ClavesExplorarGuardado.PRESENTE to true,
            ClavesExplorarGuardado.TIPO to "DESCONOCIDO",
            ClavesExplorarGuardado.PROYECTOS to "p".repeat(700),
            ClavesExplorarGuardado.CAPACIDADES to 42,
            ClavesExplorarGuardado.CATEGORIA to "cat-borrada",
            ClavesExplorarGuardado.ANIO to "2026"))
        val leido = leerExplorarGuardado(handle, base)
        assertEquals(TipoContenido.PROYECTOS, leido.tipo)
        assertEquals(ClavesExplorarGuardado.MAX_CONSULTA, leido.textoProyectos.length)
        assertEquals("", leido.textoCapacidades)
        assertEquals("", leido.textoIntegrantes)
        assertNull(leido.categoriaId)
        assertNull(leido.anio)
        handle[ClavesExplorarGuardado.ANIO] = 1999
        assertNull(leerExplorarGuardado(handle, base).anio)
        handle[ClavesExplorarGuardado.PRESENTE] = "true" // solo el booleano true marca una tarea guardada
        assertFalse(tieneExplorarGuardado(handle))
    }

    @Test fun restaurarPreferenciasRespetaPrioridadYValidez() {
        val actual = base.copy(textoProyectos = "consulta", categoriaId = "cat-procesos")
        val guardadas = PreferenciasFiltrosProyectos(true, "cat-materiales", 2025)
        assertSame(actual, restaurarFiltrosProyectos(actual, guardadas, conservarEstadoActual = true))
        val restaurado = restaurarFiltrosProyectos(actual, guardadas, conservarEstadoActual = false)
        assertEquals("cat-materiales", restaurado.categoriaId)
        assertEquals(2025, restaurado.anio)
        assertEquals("consulta", restaurado.textoProyectos) // la búsqueda nunca se persiste ni se pisa
        val sinRecordar = restaurarFiltrosProyectos(actual, guardadas.copy(recordar = false), false)
        assertNull(sinRecordar.categoriaId); assertNull(sinRecordar.anio)
        val obsoletas = restaurarFiltrosProyectos(actual, PreferenciasFiltrosProyectos(true, "cat-x", 1990), false)
        assertNull(obsoletas.categoriaId); assertNull(obsoletas.anio)
    }
}
