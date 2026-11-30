package com.example.appcimuc.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.appcimuc.model.RespaldoLocal
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.io.InputStream

// Extraído de ui/RespaldoAporteSelector.kt (etapa 4.5). Mismo orden de comprobaciones y mensajes.

// SAF: metadatos y un solo byte para comprobar acceso, nunca el archivo completo.
internal fun leerRespaldoLocal(resolver: ContentResolver, uri: Uri): RespaldoLocal = comprobarRespaldo(
    uri = uri.toString(),
    esquema = uri.scheme,
    tipo = { resolver.getType(uri) },
    nombre = {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val columna = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (columna >= 0 && cursor.moveToFirst()) cursor.getString(columna) else null
        }
    },
    abrir = { resolver.openInputStream(uri) }
)

// Núcleo sin Android: cada consulta se invoca solo si la comprobación anterior pasó.
internal fun comprobarRespaldo(
    uri: String,
    esquema: String?,
    tipo: () -> String?,
    nombre: () -> String?,
    abrir: () -> InputStream?
): RespaldoLocal {
    if (esquema != ContentResolver.SCHEME_CONTENT) throw IOException("URI no soportada")
    val mime = tipo()
    if (mime != "application/pdf" && mime?.startsWith("image/") != true) {
        throw IOException("Tipo no soportado")
    }
    val nombreVisible = nombre()?.takeIf { it.isNotBlank() } ?: "Archivo sin nombre"
    val stream = abrir() ?: throw IOException("URI inaccesible")
    stream.use { it.read() }
    return RespaldoLocal(uri, nombreVisible)
}

// null = fallo de lectura (la UI conserva la selección anterior); la cancelación se propaga.
internal suspend fun leerRespaldoSeguro(leer: suspend () -> RespaldoLocal): RespaldoLocal? = try {
    leer()
} catch (cancelacion: CancellationException) {
    throw cancelacion
} catch (_: Exception) {
    null
}
