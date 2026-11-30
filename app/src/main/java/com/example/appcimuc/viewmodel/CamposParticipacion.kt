package com.example.appcimuc.viewmodel

// Extraído de ui/ParticipacionModales.kt (etapa 4.5): definición y reglas no visuales de las hojas.
internal data class CampoModal(val campo: CampoParticipacion, val etiqueta: String,
    val placeholder: String, val multilinea: Boolean = false)

internal fun camposModal(tipo: TipoParticipacion): List<CampoModal> = if (tipo == TipoParticipacion.POSTULACION) listOf(
    CampoModal(CampoParticipacion.NOMBRE, "Nombre completo", "Ej: Juan Pérez González"),
    CampoModal(CampoParticipacion.CORREO, "Correo electrónico", "correo@uc.cl"),
    CampoModal(CampoParticipacion.INSTITUCION, "Institución / Universidad", "Ej: Pontificia Universidad Católica"),
    CampoModal(CampoParticipacion.MOTIVACION, "Motivación y competencias relevantes",
        "Describe brevemente tu experiencia y por qué quieres unirte a este proyecto…", true)
) else listOf(
    CampoModal(CampoParticipacion.NOMBRE, "Tu nombre", "Nombre y apellido"),
    CampoModal(CampoParticipacion.CORREO, "Correo de contacto", "correo@ejemplo.com"),
    CampoModal(CampoParticipacion.ASUNTO, "Asunto / Tipo de información", "Ej: Datos de ensayo, Referencia bibliográfica…"),
    CampoModal(CampoParticipacion.INFORMACION, "Información / Aporte",
        "Describe la información que deseas entregar al equipo del proyecto…", true),
    CampoModal(CampoParticipacion.FUENTE, "Fuente o respaldo (opcional)", "URL, referencia bibliográfica, institución…", true)
)

// Orden visual de la hoja, no orden del mapa de errores.
internal fun primerCampoConError(campos: List<CampoModal>, errores: Map<CampoParticipacion, String>): CampoParticipacion? =
    campos.firstOrNull { it.campo in errores }?.campo

internal fun textoBotonParticipacion(tipo: TipoParticipacion, formulario: FormularioParticipacion): String {
    val esPostulacion = tipo == TipoParticipacion.POSTULACION
    return when {
        formulario.enviando -> "Enviando…"
        esPostulacion && formulario.errorEnvio != null -> "Reintentar solicitud"
        esPostulacion -> "Enviar solicitud"
        else -> "Enviar información"
    }
}
