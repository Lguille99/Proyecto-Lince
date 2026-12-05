package cl.apiavengers.lince.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class EtiquetasDetalleServicioTest {
    @Test
    fun eliminaEtiquetasVisualmenteDuplicadasYConservaLasDistintas() {
        val resultado = etiquetasDetalleServicio(
            "Excursión",
            " excursión ",
            "Español",
            "Privado"
        )

        assertEquals(listOf("Excursión", "Español", "Privado"), resultado)
    }

    @Test
    fun omiteEtiquetasVaciasSinAlterarElOrden() {
        val resultado = etiquetasDetalleServicio("Transfer", null, "", "Inglés")

        assertEquals(listOf("Transfer", "Inglés"), resultado)
    }
}
