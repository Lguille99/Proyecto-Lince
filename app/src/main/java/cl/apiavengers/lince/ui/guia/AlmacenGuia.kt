package cl.apiavengers.lince.ui.guia

import cl.apiavengers.lince.datos.preferencias.PreferenciasDataStore
import cl.apiavengers.lince.modelo.Rol
import java.util.Locale

interface AlmacenGuia {
    suspend fun visto(rol: Rol): Boolean
    suspend fun marcarVisto(rol: Rol)
}

fun claveTutorial(rol: Rol): String = "tutorial_visto_${rol.name.lowercase(Locale.ROOT)}"

class AlmacenGuiaDataStore(
    private val preferencias: PreferenciasDataStore
) : AlmacenGuia {
    override suspend fun visto(rol: Rol): Boolean =
        preferencias.tutorialVisto(claveTutorial(rol))

    override suspend fun marcarVisto(rol: Rol) {
        preferencias.fijarTutorialVisto(claveTutorial(rol), true)
    }
}
