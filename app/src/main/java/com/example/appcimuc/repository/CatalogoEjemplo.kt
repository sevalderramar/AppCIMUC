package com.example.appcimuc.repository

import com.example.appcimuc.model.Capacidad
import com.example.appcimuc.model.Categoria
import com.example.appcimuc.model.Integrante
import com.example.appcimuc.model.Proyecto
import com.example.appcimuc.model.Recurso
import com.example.appcimuc.R

// Muestra completamente sintética; no representa proyectos ni personas reales de CIM UC.
internal object CatalogoEjemplo {
    val categorias = listOf(
        Categoria("cat-materiales", "Materiales"),
        Categoria("cat-procesos", "Procesos")
    )
    val integrantes = listOf(
        Integrante("int-ana", "Ana Ejemplo", "Integrante ficticia dedicada al estudio de materiales."),
        Integrante("int-luis", "Luis Ejemplo", "Integrante ficticio dedicado al análisis de procesos.")
    )
    val capacidades = listOf(
        Capacidad("cap-ensayos", "Ensayos de materiales", "Capacidad de ejemplo para caracterizar propiedades de materiales."),
        Capacidad("cap-modelado", "Modelado de procesos", "Capacidad de ejemplo para comparar escenarios de un proceso.")
    )
    val proyectos = listOf(
        Proyecto("proy-reciclaje", "Materiales reciclados", "Estudio sintético de mezclas recicladas y sus propiedades.",
            "cat-materiales", 2025, listOf("int-ana", "int-luis"), listOf("cap-ensayos"), estado = "Finalizado",
            imagenRes = R.drawable.ilustracion_reciclaje, cuposDisponibles = 0, aceptaPostulaciones = false,
            descripcionCompleta = "Ejemplo académico para explorar la reutilización de partículas de madera en mezclas de estudio. " +
                "Se organiza una comparación de muestras mediante ensayos de materiales, sin presentar mediciones ni resultados reales.\n\n" +
                "La ficha se marca como finalizada únicamente para probar estados del catálogo. Su equipo y relaciones son ficticios; " +
                "no describe un proyecto ejecutado por CIM UC."),
        Proyecto("proy-energia", "Eficiencia de procesos", "Simulación sintética de alternativas para reducir el uso de energía.",
            "cat-procesos", 2026, listOf("int-luis"), listOf("cap-modelado"), estado = "En desarrollo",
            imagenRes = R.drawable.ilustracion_procesos, cuposDisponibles = 2, aceptaPostulaciones = true,
            descripcionCompleta = "Ejercicio sintético de modelado de escenarios de un proceso de transformación de madera. " +
                "Permite discutir cómo comparar alternativas operativas y consumo de energía antes de realizar mediciones.\n\n" +
                "Los dos cupos son datos de demostración para el formulario simulado. No representan una convocatoria, " +
                "ahorro energético comprobado ni actividad institucional."),
        Proyecto("proy-mezclas", "Diseño de mezclas", "Comparación sintética de formulaciones mediante ensayos y modelado.",
            "cat-materiales", 2026, listOf("int-ana"), listOf("cap-ensayos", "cap-modelado"), estado = "En desarrollo",
            cuposDisponibles = 1, aceptaPostulaciones = true,
            descripcionCompleta = "Caso académico de comparación de formulaciones de estudio que combina la planificación de " +
                "ensayos de materiales con el modelado de procesos.\n\nSe plantea registrar qué características se compararían " +
                "entre muestras, sin definir composiciones, propiedades certificadas o resultados experimentales. " +
                "El equipo, el cupo y la aceptación de postulaciones son ficticios.")
    )
    val recursos = listOf(
        Recurso("rec-reciclaje", "proy-reciclaje", "Nota de materiales · demostración", R.raw.nota_reciclaje),
        Recurso("rec-energia", "proy-energia", "Escenarios de energía · demostración", R.raw.nota_energia)
    )
}
