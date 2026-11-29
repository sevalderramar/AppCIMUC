package com.example.appcimuc.ui

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.example.appcimuc.model.RespaldoLocal
import com.example.appcimuc.viewmodel.FormularioParticipacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
internal fun RespaldoAporteSelector(
    formulario: FormularioParticipacion,
    onSeleccionar: (RespaldoLocal?) -> Unit,
    onQuitar: () -> Unit,
    onError: (String) -> Unit
) {
    val resolver = LocalContext.current.contentResolver
    val foco = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    // Al cerrar/finalizar la hoja se cancela también cualquier lectura pendiente.
    val scope = rememberCoroutineScope()
    var leyendo by remember { mutableStateOf(false) }
    val seleccionarActual by rememberUpdatedState(onSeleccionar)
    val errorActual by rememberUpdatedState(onError)
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            seleccionarActual(null)
        } else {
            leyendo = true
            scope.launch {
                try {
                    val respaldo = withContext(Dispatchers.IO) { leerRespaldoLocal(resolver, uri) }
                    seleccionarActual(respaldo)
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (_: Exception) {
                    errorActual("No se pudo leer el respaldo. Elige un PDF o una imagen accesible. La selección anterior se conserva.")
                } finally {
                    leyendo = false
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                teclado?.hide()
                foco.clearFocus()
                try {
                    selector.launch(arrayOf("application/pdf", "image/*"))
                } catch (_: Exception) {
                    onError("No se pudo abrir el selector de documentos. Puedes continuar sin respaldo.")
                }
            },
            enabled = !leyendo,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Seleccionar respaldo") }
        if (leyendo) Text("Comprobando respaldo…", style = MaterialTheme.typography.bodyMedium)
        formulario.respaldo?.let { respaldo ->
            Text(respaldo.nombre, style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onQuitar, enabled = !leyendo, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Quitar respaldo")
            }
        }
        Text("Opcional. El archivo solo está seleccionado localmente: no se sube ni se envía.",
            style = MaterialTheme.typography.bodyMedium)
        formulario.errorRespaldo?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// SAF: metadatos y un solo byte para comprobar acceso, nunca el archivo completo.
private fun leerRespaldoLocal(resolver: ContentResolver, uri: Uri): RespaldoLocal {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) throw IOException("URI no soportada")
    val mime = resolver.getType(uri)
    if (mime != "application/pdf" && mime?.startsWith("image/") != true) {
        throw IOException("Tipo no soportado")
    }
    val nombre = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val columna = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (columna >= 0 && cursor.moveToFirst()) cursor.getString(columna) else null
    }?.takeIf { it.isNotBlank() } ?: "Archivo sin nombre"
    val stream = resolver.openInputStream(uri) ?: throw IOException("URI inaccesible")
    stream.use { it.read() }
    return RespaldoLocal(uri.toString(), nombre)
}
