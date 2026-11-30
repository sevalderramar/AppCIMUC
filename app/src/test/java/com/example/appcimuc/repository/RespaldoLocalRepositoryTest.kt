package com.example.appcimuc.repository

import com.example.appcimuc.model.RespaldoLocal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.io.InputStream

class RespaldoLocalRepositoryTest {
    private val uri = "content://docs/respaldo-ficticio"

    // Cuenta lecturas y cierre: el respaldo nunca se lee completo.
    private class Flujo(private val fallar: Boolean = false) : InputStream() {
        var lecturas = 0
        var cerrado = false
        override fun read(): Int { lecturas++; if (fallar) throw IOException("sin permiso"); return 1 }
        override fun close() { cerrado = true }
    }

    private fun comprobar(esquema: String? = "content", mime: String? = "application/pdf", nombre: String? = "informe.pdf",
        flujo: Flujo? = Flujo(), consultas: MutableList<String> = mutableListOf()) =
        comprobarRespaldo(uri, esquema,
            tipo = { consultas += "tipo"; mime },
            nombre = { consultas += "nombre"; nombre },
            abrir = { consultas += "abrir"; flujo })

    private fun mensaje(bloque: () -> Unit) = assertThrows(IOException::class.java, bloque).message

    @Test fun pdfEImagenAccesiblesSeAceptanLeyendoUnSoloByte() {
        val flujo = Flujo()
        assertEquals(RespaldoLocal(uri, "informe.pdf"), comprobar(flujo = flujo))
        assertEquals(1, flujo.lecturas); assertTrue(flujo.cerrado)
        assertEquals(RespaldoLocal(uri, "foto.png"), comprobar(mime = "image/png", nombre = "foto.png"))
    }

    @Test fun esquemaNoContentSeRechazaSinConsultarAlProveedor() {
        val consultas = mutableListOf<String>()
        assertEquals("URI no soportada", mensaje { comprobar(esquema = "file", consultas = consultas) })
        assertEquals("URI no soportada", mensaje { comprobar(esquema = null) })
        assertTrue(consultas.isEmpty())
    }

    @Test fun tipoNoPermitidoOAusenteSeRechazaAntesDeLeerNombreOAbrir() {
        for (mime in listOf(null, "text/plain", "application/zip", "video/mp4")) {
            val consultas = mutableListOf<String>()
            assertEquals("Tipo no soportado", mensaje { comprobar(mime = mime, consultas = consultas) })
            assertEquals(listOf("tipo"), consultas)
        }
    }

    @Test fun nombreAusenteOEnBlancoUsaTextoNeutro() {
        assertEquals("Archivo sin nombre", comprobar(nombre = null).nombre)
        assertEquals("Archivo sin nombre", comprobar(nombre = "   ").nombre)
    }

    @Test fun flujoInaccesibleOIlegibleFallaYSeCierra() {
        assertEquals("URI inaccesible", mensaje { comprobar(flujo = null) })
        val ilegible = Flujo(fallar = true)
        assertEquals("sin permiso", mensaje { comprobar(flujo = ilegible) })
        assertTrue(ilegible.cerrado)
    }

    @Test fun lecturaSeguraConvierteFallosEnNullYPropagaCancelacion() = runBlocking {
        val ok = RespaldoLocal(uri, "a.pdf")
        assertEquals(ok, leerRespaldoSeguro { ok })
        assertNull(leerRespaldoSeguro { throw IOException("Tipo no soportado") })
        assertNull(leerRespaldoSeguro { throw SecurityException("permiso revocado") })
        assertThrows(CancellationException::class.java) {
            runBlocking { leerRespaldoSeguro { throw CancellationException("hoja cerrada") } }
        }
        Unit
    }
}
