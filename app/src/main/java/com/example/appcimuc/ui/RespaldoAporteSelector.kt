package com.example.appcimuc.ui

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
import com.example.appcimuc.repository.leerRespaldoLocal
import com.example.appcimuc.repository.leerRespaldoSeguro
import com.example.appcimuc.viewmodel.FormularioParticipacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                    // La selección ocurre dentro del bloque protegido, igual que antes de la extracción.
                    val respaldo = leerRespaldoSeguro {
                        withContext(Dispatchers.IO) { leerRespaldoLocal(resolver, uri) }.also { seleccionarActual(it) }
                    }
                    if (respaldo == null) errorActual("No se pudo leer el respaldo. Elige un PDF o una imagen accesible. La selección anterior se conserva.")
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

// Lectura SAF y validación: repository/RespaldoLocalRepository.kt.
