package com.example.appcimuc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appcimuc.viewmodel.*

@Composable
fun SolicitudesScreen(
    estado: SolicitudesUiState,
    onListar: (Int) -> Unit,
    onConsultar: (String) -> Unit,
    onCampo: (CampoParticipacion, String) -> Unit,
    onGuardar: () -> Unit,
    onPedirConfirmacion: (ConfirmacionSolicitud) -> Unit,
    onConfirmar: () -> Unit,
    onDescartarConfirmacion: () -> Unit,
    onBack: () -> Unit
) {
    val volver: () -> Unit = {
        if (!estado.ocupado) {
            if (estado.seleccionId != null) onListar(estado.paginaSolicitada) else onBack()
        }
    }
    BackHandler(onBack = volver)
    CatalogoLayout("Solicitudes del proyecto", volver) {
        Text("Backend académico local · sin autenticación. Solo datos ficticios; no son trámites recibidos por CIM UC.")
        estado.aviso?.let { Text(it) }
        estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (estado.ocupado) Text("Procesando… Espera antes de salir o realizar otra operación.")
        if (estado.seleccionId == null) {
            OutlinedButton(onClick = { onListar(estado.paginaSolicitada) }, enabled = !estado.ocupado) {
                Text(if (estado.error == null) "Actualizar listado" else "Reintentar consulta")
            }
            estado.pagina?.let { pagina ->
                Text("${pagina.totalElements} solicitudes · página ${requireNotNull(pagina.page) + 1} de ${maxOf(1, requireNotNull(pagina.totalPages))}")
                if (pagina.items.isNullOrEmpty()) Text("No hay solicitudes en esta página.")
                pagina.items.orEmpty().forEach { solicitud ->
                    OutlinedCard(onClick = { onConsultar(requireNotNull(solicitud.id)) }, enabled = !estado.ocupado,
                        modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(requireNotNull(solicitud.nombre), style = MaterialTheme.typography.titleMedium)
                            Text("${solicitud.estado} · versión ${solicitud.version}")
                            Text("ID: ${solicitud.id}")
                            Text("Consultar solicitud")
                        }
                    }
                }
                OutlinedButton(onClick = { onListar(requireNotNull(pagina.page) - 1) },
                    enabled = !estado.ocupado && requireNotNull(pagina.page) > 0) { Text("Página anterior") }
                OutlinedButton(onClick = { onListar(requireNotNull(pagina.page) + 1) },
                    enabled = !estado.ocupado && requireNotNull(pagina.page) + 1 < requireNotNull(pagina.totalPages)) { Text("Página siguiente") }
            }
        } else {
            Text("ID: ${estado.seleccionId}")
            OutlinedButton(onClick = { onConsultar(estado.seleccionId) }, enabled = !estado.ocupado) {
                Text("Consultar de nuevo (descarta cambios locales)")
            }
            if (estado.requiereConsulta) Text("No se permiten modificaciones hasta obtener una consulta válida.")
            estado.detalle?.let { d ->
                Text("Proyecto: ${d.proyectoId}")
                Text("Estado: ${d.estado} · versión ${d.version}")
                Text("Creada: ${d.creadaEn}\nActualizada: ${d.actualizadaEn}")
                val editable = !estado.ocupado && !estado.requiereConsulta && d.estado == "PENDIENTE"
                listOf(CampoParticipacion.NOMBRE to "Nombre completo", CampoParticipacion.CORREO to "Correo electrónico",
                    CampoParticipacion.INSTITUCION to "Institución", CampoParticipacion.MOTIVACION to "Motivación").forEach { (campo, etiqueta) ->
                    OutlinedTextField(value = estado.formulario.valores[campo].orEmpty(),
                        onValueChange = { onCampo(campo, it) }, label = { Text(etiqueta) }, enabled = editable,
                        isError = campo in estado.formulario.errores,
                        supportingText = { estado.formulario.errores[campo]?.let { Text(it) } },
                        singleLine = campo != CampoParticipacion.MOTIVACION, modifier = Modifier.fillMaxWidth())
                }
                if (d.estado == "PENDIENTE") {
                    Button(onClick = onGuardar, enabled = editable) { Text("Guardar cambios") }
                    OutlinedButton(onClick = { onPedirConfirmacion(ConfirmacionSolicitud.CANCELAR) }, enabled = editable) {
                        Text("Cancelar solicitud")
                    }
                } else {
                    Text("Cancelada: se conserva como historial hasta que decidas eliminarla.")
                    OutlinedButton(onClick = { onPedirConfirmacion(ConfirmacionSolicitud.ELIMINAR) },
                        enabled = !estado.ocupado && !estado.requiereConsulta) { Text("Eliminar solicitud") }
                }
            }
            OutlinedButton(onClick = { onListar(estado.paginaSolicitada) }, enabled = !estado.ocupado) { Text("Volver al listado") }
        }
    }
    estado.confirmacion?.let { accion ->
        AlertDialog(onDismissRequest = onDescartarConfirmacion,
            title = { Text(if (accion == ConfirmacionSolicitud.CANCELAR) "¿Cancelar solicitud?" else "¿Eliminar definitivamente?") },
            text = { Text("ID: ${estado.seleccionId}\n" + if (accion == ConfirmacionSolicitud.CANCELAR)
                "Se conservará en el historial y ya no podrá editarse. Los cambios locales sin guardar no se enviarán."
                else "Se eliminará físicamente del backend académico local. Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = onConfirmar, enabled = !estado.ocupado) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = onDescartarConfirmacion) { Text("Volver sin cambios") } })
    }
}
