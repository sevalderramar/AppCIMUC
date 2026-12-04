package com.example.appcimuc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.example.appcimuc.model.FuenteContextoMaterial
import com.example.appcimuc.viewmodel.ContextoMaterialUiState
import com.example.appcimuc.viewmodel.mensajeContextoMaterial

@Composable
internal fun ContextoMaterialCard(estado: ContextoMaterialUiState, onConsultar: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var errorEnlace by rememberSaveable { mutableStateOf(false) }
    val abrir: (String) -> Unit = { enlace ->
        errorEnlace = runCatching { uriHandler.openUri(enlace) }.isFailure
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Contexto externo: tablero de fibra de densidad media (MDF)", style = MaterialTheme.typography.titleLarge)
            Text("Wikipedia: información externa general. No confirma los materiales utilizados en este proyecto")
            Text("Contenido en español (es), tal como lo publica Wikipedia.")
            if (estado.cargando) Text("Consultando Wikipedia…")
            mensajeContextoMaterial(estado)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (estado.esperaSegundos > 0) Text("Espera ${estado.esperaSegundos} s antes de reintentar. No hay reintentos automáticos.")
            estado.contexto?.let { contexto ->
                Text(contexto.titulo, style = MaterialTheme.typography.titleMedium)
                Text(contexto.extracto)
                Text("Extracto original sin modificaciones. Sin traducción ni imágenes.")
                Text("Fuente: Wikipedia y sus colaboradores · CC BY-SA 4.0")
                TextButton(onClick = { abrir(contexto.articuloUrl) }) { Text("Artículo y colaboradores") }
                TextButton(onClick = { abrir(FuenteContextoMaterial.LICENCIA_URL) }) { Text("Licencia CC BY-SA 4.0") }
            }
            if (errorEnlace) Text("No se pudo abrir el enlace en una aplicación compatible.",
                color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onConsultar, enabled = estado.puedeConsultar) {
                Text(if (estado.error == null) "Consultar" else "Reintentar")
            }
        }
    }
}
