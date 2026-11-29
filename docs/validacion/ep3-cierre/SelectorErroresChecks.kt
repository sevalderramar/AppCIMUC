import com.example.appcimuc.model.RespaldoLocal
import com.example.appcimuc.viewmodel.*
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.Closeable

// Dobles JVM para recompilar SIN CAMBIOS el cuerpo del lector Android actual.
// No son un proveedor Android ni pruebas de permisos reales. Ver EjecutarErroresSelector.ps1.
private class Uri(val scheme: String = "content") {
    override fun toString() = "$scheme://ficticio/archivo"
}
private object OpenableColumns { const val DISPLAY_NAME = "_display_name" }
private class Cursor(
    val nombre: String? = "ficticio.pdf", val columna: Int = 0, val tieneFila: Boolean = true
) : Closeable {
    var cerrado = false
    fun getColumnIndex(nombre: String) = columna
    fun moveToFirst() = tieneFila
    fun getString(columna: Int): String? = nombre
    override fun close() { cerrado = true }
}
private class Flujo(val falla: Boolean = false) : InputStream() {
    var lecturas = 0
    var cerrado = false
    override fun read(): Int {
        lecturas++
        if (falla) throw IOException("fallo ficticio de lectura")
        return 37
    }
    override fun close() { cerrado = true }
}
private class ContentResolver(
    val mime: String? = "application/pdf",
    val cursor: Cursor? = Cursor(),
    val flujo: InputStream? = Flujo(),
    val falloTipo: Exception? = null,
    val falloConsulta: Exception? = null,
    val falloAbrir: Exception? = null
) {
    companion object { const val SCHEME_CONTENT = "content" }
    fun getType(uri: Uri): String? { falloTipo?.let { throw it }; return mime }
    fun query(uri: Uri, columnas: Array<String>, seleccion: String?, args: Array<String>?, orden: String?): Cursor? {
        falloConsulta?.let { throw it }; return cursor
    }
    fun openInputStream(uri: Uri): InputStream? { falloAbrir?.let { throw it }; return flujo }
}
private var checks = 0
private fun verificar(valor: Boolean, mensaje: String) { check(valor) { mensaje }; checks++ }
private inline fun <reified E : Exception> falla(resolver: ContentResolver, uri: Uri = Uri()) {
    val error = runCatching { leerRespaldoLocal(resolver, uri) }.exceptionOrNull()
    verificar(error is E, "se esperaba ${E::class.simpleName}, no $error")
}

fun main() {
    for (cursor in listOf(null, Cursor(null), Cursor(""), Cursor("   "), Cursor(columna = -1), Cursor(tieneFila = false))) {
        val flujo = Flujo()
        val respaldo = leerRespaldoLocal(ContentResolver(cursor = cursor, flujo = flujo), Uri())
        verificar(respaldo.nombre == "Archivo sin nombre", "ausencia de nombre usa fallback")
        verificar(flujo.lecturas == 1 && flujo.cerrado, "solo un byte y cierre del stream")
        if (cursor != null) verificar(cursor.cerrado, "cursor cerrado incluso sin nombre/fila/columna")
    }
    val cursor = Cursor("imagen ficticia.png")
    val imagen = leerRespaldoLocal(ContentResolver(mime = "image/png", cursor = cursor), Uri())
    verificar(imagen.nombre == "imagen ficticia.png" && imagen.uri == "content://ficticio/archivo", "nombre y URI sin ruta física")
    falla<IOException>(ContentResolver(flujo = null))
    falla<SecurityException>(ContentResolver(falloAbrir = SecurityException("acceso denegado ficticio")))
    falla<java.io.FileNotFoundException>(ContentResolver(falloAbrir = java.io.FileNotFoundException("ausente ficticio")))
    val flujoRoto = Flujo(falla = true)
    falla<IOException>(ContentResolver(flujo = flujoRoto))
    verificar(flujoRoto.cerrado && flujoRoto.lecturas == 1, "fallo de lectura cierra stream y no reintenta")
    falla<SecurityException>(ContentResolver(falloTipo = SecurityException("tipo inaccesible ficticio")))
    falla<IOException>(ContentResolver(falloConsulta = IOException("metadatos inaccesibles ficticios")))
    falla<IOException>(ContentResolver(mime = null))
    falla<IOException>(ContentResolver(mime = "text/plain"))
    falla<IOException>(ContentResolver(), Uri("file"))

    val vm = ParticipacionViewModel("proy-energia")
    vm.abrir(TipoParticipacion.APORTE)
    vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.NOMBRE, "Persona ficticia")
    val anterior = RespaldoLocal("content://ficticio/anterior", "anterior.pdf")
    vm.seleccionarRespaldo(anterior)
    val valores = vm.uiState.value.aporte.valores
    // Misma decisión de UI: las excepciones no publican selección; solo mensaje opcional.
    for (resolver in listOf(ContentResolver(flujo = null), ContentResolver(flujo = Flujo(true)))) {
        try { vm.seleccionarRespaldo(leerRespaldoLocal(resolver, Uri())) }
        catch (_: Exception) { vm.errorRespaldo("Fallo ficticio de respaldo opcional") }
        verificar(vm.uiState.value.aporte.respaldo == anterior, "fallo no sustituye respaldo previo")
        verificar(vm.uiState.value.aporte.valores == valores, "fallo no elimina campos")
        verificar(vm.uiState.value.aporte.errores.isEmpty(), "fallo no introduce error obligatorio")
    }
    println("$checks comprobaciones de lector SAF con dobles JVM correctas; no fallos de proveedor provocados en dispositivo.")
}

// El ejecutor añade aquí el cuerpo exacto de leerRespaldoLocal de producción.
