package com.example.appcimuc.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import com.example.appcimuc.model.ErrorBibliografia
import com.example.appcimuc.viewmodel.BibliografiaUiState
import java.text.DateFormat
import java.util.Date

// Lanzamiento directo: evita falsos negativos de resolveActivity por visibilidad de paquetes.
internal fun abrirDoi(context: Context, enlace: String): Boolean = intentarAbrirDoi {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)).addCategory(Intent.CATEGORY_BROWSABLE))
}

internal fun intentarAbrirDoi(abrir: () -> Unit): Boolean = try { abrir(); true }
    catch (_: ActivityNotFoundException) { false }
    catch (_: SecurityException) { false }

@Composable
fun BibliografiaScreen(estado: BibliografiaUiState, onReintentar: () -> Unit, onBack: () -> Unit) {
    val contexto = LocalContext.current
    var errorEnlace by remember { mutableStateOf(false) }
    CatalogoLayout("Bibliografía externa · Crossref", onBack, aviso = "Bibliografía de fuente externa · Crossref") {
        Text("Referencias externas sobre madera laminada cruzada. No tienen afiliación ni selección institucional de CIM UC.")
        Text("Fuente: Crossref · consulta: cross laminated timber. Solo metadatos bibliográficos; sin resúmenes ni textos completos.")
        if (estado.cargando) Text("Consultando Crossref…", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        estado.error?.let { error ->
            Text(when (error) {
                ErrorBibliografia.CONEXION -> "Sin conexión o tiempo de espera agotado. No se reintentará automáticamente."
                ErrorBibliografia.RESPUESTA_INVALIDA -> "Crossref devolvió una respuesta malformada; no equivale a una lista vacía."
                ErrorBibliografia.HTTP -> "Crossref no pudo completar la consulta (HTTP ${estado.codigoHttp})."
                ErrorBibliografia.LIMITE -> "Crossref limitó las consultas (HTTP 429)."
                ErrorBibliografia.ESPERA -> "Hay otra consulta en curso o aún no se cumple el intervalo permitido."
            }, color = MaterialTheme.colorScheme.error)
            if (estado.esperaSegundos > 0) {
                Text("Podrás reintentar en ${estado.esperaSegundos} s. A partir de: " +
                    estado.reintentoDesdeEpoch?.let { DateFormat.getDateTimeInstance().format(Date(it)) }.orEmpty())
            }
            OutlinedButton(onClick = onReintentar, enabled = estado.puedeReintentar) { Text("Reintentar consulta") }
        }
        if (estado.consultado && !estado.cargando && estado.error == null && estado.publicaciones.isEmpty()) {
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
