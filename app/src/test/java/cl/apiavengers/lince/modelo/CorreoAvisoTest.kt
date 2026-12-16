package cl.apiavengers.lince.modelo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CorreoAvisoTest {
    private val servicio = Servicio(
        id = "LIN-006",
        titulo = "Transfer aeropuerto",
        tipo = "Transfer",
        fecha = "2026-12-20",
        hora = "07:00",
        recogida = "Hotel Oriente",
        destino = "Aeropuerto Arturo Merino Benítez (SCL)",
        asignadoA = "DRV-002",
        estado = EstadoServicio.MODIFICADA,
        reserva = "RES-DEMO-6",
        codigoVuelo = "SB-2201",
        horaVueloOriginal = "07:00",
        horaVueloActualizada = "08:15",
        vueloRetrasado = true,
        motivoRetrasoVuelo = "Tráfico aéreo"
    )

    @Test
    fun destinatarioEsFicticioYNoGmail() {
        val datos = CorreoAviso.generar(servicio, emptyList())
        assertTrue(datos.destinatario.endsWith("@example.com"))
        assertFalse(datos.destinatario.endsWith("@gmail.com"))
    }

    @Test
    fun incluyeReferenciaVueloYBitacoras() {
        val registros = listOf(
            RegistroOperativo(
                servicioId = "LIN-006",
                tipo = TipoRegistro.BITACORA,
                categoria = "AEROPUERTO",
                descripcion = "Pasajeros avisados del retraso",
                estado = "ABIERTA",
                autorNombre = "Carlos Vega (Demo Transfer)",
                autorRol = "TRANSPORTISTA",
                fechaHora = "2026-12-20T06:30:00"
            )
        )
        val datos = CorreoAviso.generar(servicio, registros)
        assertTrue(datos.asunto.contains("RES-DEMO-6"))
        assertTrue(datos.cuerpo.contains("SB-2201"))
        assertTrue(datos.cuerpo.contains("08:15"))
        assertTrue(datos.cuerpo.contains("Tráfico aéreo"))
        assertTrue(datos.cuerpo.contains("Pasajeros avisados del retraso"))
    }
}
