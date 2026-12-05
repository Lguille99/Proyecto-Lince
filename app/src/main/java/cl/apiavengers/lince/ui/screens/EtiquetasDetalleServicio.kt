package cl.apiavengers.lince.ui.screens

import java.util.Locale

internal fun etiquetasDetalleServicio(vararg etiquetas: String?): List<String> =
    etiquetas.asSequence()
        .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
        .distinctBy { it.lowercase(Locale.ROOT) }
        .toList()
