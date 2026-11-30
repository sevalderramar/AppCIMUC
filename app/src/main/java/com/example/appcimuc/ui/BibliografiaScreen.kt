package com.example.appcimuc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.appcimuc.repository.abrirDoi
import com.example.appcimuc.viewmodel.BibliografiaUiState
import com.example.appcimuc.viewmodel.mensajeErrorBibliografia
import com.example.appcimuc.viewmodel.sinResultadosBibliografia
import com.example.appcimuc.viewmodel.textoEsperaBibliografia
import java.text.DateFormat
import java.util.Date

@Composable
fun BibliografiaScreen(estado: BibliografiaUiState, onReintentar: () -> Unit, onBack: () -> Unit) {
    val contexto = LocalContext.current
    var errorEnlace by remember { mutableStateOf(false) }
    CatalogoLayout("Bibliografía externa · Crossref", onBack, aviso = "Bibliografía de fuente externa · Crossref") {
        Text("Referencias externas sobre madera laminada cruzada. No tienen afiliación ni selección institucional de CIM UC.")
        Text("Fuente: Crossref · consulta: cross laminated timber. Solo metadatos bibliográficos; sin resúmenes ni textos completos.")
        if (estado.cargando) Text("Consultando Crossref…", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        estado.error?.let { error ->
            Text(mensajeErrorBibliografia(error, estado.codigoHttp), color = MaterialTheme.colorScheme.error)
            textoEsperaBibliografia(estado) { DateFormat.getDateTimeInstance().format(Date(it)) }?.let { Text(it) }
            OutlinedButton(onClick = onReintentar, enabled = estado.puedeReintentar) { Text("Reintentar consulta") }
        }
        if (sinResultadosBibliografia(estado)) {
            Text("Crossref no encontró publicaciones para esta consulta.")
        }
        if (errorEnlace) Text("No hay una aplicación compatible disponible para abrir el DOI, o el sistema impidió abrirlo.",
            color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        estado.publicaciones.forEach { publicacion ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(publicacion.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(publicacion.anio?.let { "Año: $it" } ?: "Año no disponible")
                    Text("Fuente: Crossref")
                    publicacion.enlaceDoi?.let { enlace ->
                        Text("DOI: ${publicacion.doi}")
                        OutlinedButton(onClick = { errorEnlace = !abrirDoi(contexto, enlace) }) { Text("Abrir DOI") }
                    } ?: Text("DOI no disponible")
                }
            }
        }
    }
}
