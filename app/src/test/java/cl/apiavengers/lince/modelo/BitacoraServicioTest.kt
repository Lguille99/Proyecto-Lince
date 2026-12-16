package cl.apiavengers.lince.modelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BitacoraServicioTest {
    @Test
    fun validaDescripcionObligatoriaYExtension() {
        assertThrows(IllegalArgumentException::class.java) {
            BitacoraServicio("LIN-001", CategoriaBitacora.INCIDENCIA, "  ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BitacoraServicio("LIN-001", CategoriaBitacora.INCIDENCIA, "x".repeat(601))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BitacoraServicio("LIN-001", CategoriaBitacora.INCIDENCIA, "Texto válido", "y".repeat(301))
        }
    }

    @Test
    fun aceptaBitacoraValida() {
        val bitacora = BitacoraServicio(
            "LIN-001",
            CategoriaBitacora.REPORTE_VIAJE,
            "Recogida completada sin novedades",
            "foto-demo.jpg"
        )
        assertEquals("LIN-001", bitacora.servicioId)
        assertEquals(CategoriaBitacora.REPORTE_VIAJE, bitacora.categoria)
    }
}
