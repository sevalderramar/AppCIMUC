package com.example.appcimuc.repository

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

// Extraído de ui/BibliografiaScreen.kt (etapa 4.5). Salida externa al navegador, sin backend local.
// Lanzamiento directo: evita falsos negativos de resolveActivity por visibilidad de paquetes.
internal fun abrirDoi(context: Context, enlace: String): Boolean = intentarAbrirDoi {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)).addCategory(Intent.CATEGORY_BROWSABLE))
}

internal fun intentarAbrirDoi(abrir: () -> Unit): Boolean = try { abrir(); true }
    catch (_: ActivityNotFoundException) { false }
    catch (_: SecurityException) { false }
