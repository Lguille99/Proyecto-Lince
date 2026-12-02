package cl.apiavengers.lince

import cl.apiavengers.lince.datos.AlmacenEstadoMemoria
import cl.apiavengers.lince.datos.RepositorioLince
import cl.apiavengers.lince.modelo.MotivoRevision
import cl.apiavengers.lince.modelo.Ubicacion
import cl.apiavengers.lince.modelo.radioEfectivo
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CheckInResilienteTest {
    private val reloj = Clock.fixed(Instant.parse("2026-10-19T07:30:00Z"), ZoneOffset.UTC)

    private fun nuevoRepo(): RepositorioLince = RepositorioLince(AlmacenEstadoMemoria(), reloj)

    private fun RepositorioLince.conGuia(): RepositorioLince {
        iniciarSesion("guia.demo", "Lince123")
        return this
    }

    private fun RepositorioLince.conCoordinador(): RepositorioLince {
        iniciarSesion("coordinador.demo", "Lince123")
        return this
    }

    // Geocerca de LIN-009 = Hotel Plaza (-41.4703, -72.9258), radio base 150 m.
    private val latCentro = -41.4703
    private val lngCentro = -72.9258
    private val metrosPorGradoLat = 111_194.93

    private fun puntoAlNorte(
        metros: Double,
        precision: Double?,
        simulada: Boolean = false
    ) = Ubicacion(
        latitud = latCentro + metros / metrosPorGradoLat,
        longitud = lngCentro,
        precisionMetros = precision,
        ubicacionSimulada = simulada
    )

    @Test
    fun `Caso 1 dentro de 150m con buena precision no requiere revision`() {
        val r = nuevoRepo().conGuia()
            .registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(0.0, 15.0))

        assertFalse(r.requiereRevision)
        assertTrue(r.motivosRevision.isEmpty())
        assertNotNull(r.evaluacion)
        assertTrue(r.evaluacion!!.dentro)
    }

    @Test
    fun `Caso 2 a 175m con precision 35m compensa radio efectivo 185m`() {
        val r = nuevoRepo().conGuia()
            .registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(175.0, 35.0))

        assertFalse(r.requiereRevision)
        assertNotNull(r.evaluacion)
        assertEquals(185, r.evaluacion!!.radioMetros)
        assertTrue(r.evaluacion!!.dentro)
    }

    @Test
    fun `Caso 3 a 260m con precision 45m queda fuera de geocerca efectiva`() {
        val rep = nuevoRepo().conGuia()
        val error = assertFailsWith<IllegalArgumentException> {
            rep.registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(260.0, 45.0))
        }
        assertTrue(error.message!!.contains("geocerca"))
    }

    @Test
    fun `Caso 4 precision 85m permite check-in con GPS_BAJA_PRECISION`() {
        val rep = nuevoRepo().conGuia()
        val r = rep.registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(0.0, 85.0))

        assertTrue(r.requiereRevision)
        assertEquals(setOf(MotivoRevision.GPS_BAJA_PRECISION), r.motivosRevision)
        // Evidencia persistida para auditoría posterior.
        assertEquals(85.0, rep.obtenerServicioPorId("LIN-009").precisionInicioMetros)
    }

    @Test
    fun `Caso 5 ubicacion nula permite check-in con GPS_NO_DISPONIBLE`() {
        val r = nuevoRepo().conGuia().registrarCheckIn("LIN-009", "Hotel Plaza")

        assertTrue(r.requiereRevision)
        assertEquals(setOf(MotivoRevision.GPS_NO_DISPONIBLE), r.motivosRevision)
        assertNull(r.evaluacion)
    }

    @Test
    fun `Caso 6 ubicacion simulada en el centro marca UBICACION_SIMULADA`() {
        val r = nuevoRepo().conGuia()
            .registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(0.0, 15.0, simulada = true))

        assertTrue(r.requiereRevision)
        assertEquals(setOf(MotivoRevision.UBICACION_SIMULADA), r.motivosRevision)
    }

    @Test
    fun `Caso 7 simulada mas precision 85m acumula ambos motivos`() {
        val r = nuevoRepo().conGuia()
            .registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(0.0, 85.0, simulada = true))

        assertTrue(r.requiereRevision)
        assertEquals(
            setOf(MotivoRevision.UBICACION_SIMULADA, MotivoRevision.GPS_BAJA_PRECISION),
            r.motivosRevision
        )
    }

    @Test
    fun `Caso 8 precisiones invalidas no rompen y compensan cero`() {
        assertEquals(150, radioEfectivo(150, -10.0))
        assertEquals(150, radioEfectivo(150, Double.NaN))
        assertEquals(150, radioEfectivo(150, Double.POSITIVE_INFINITY))
        assertEquals(150, radioEfectivo(150, null))
        assertEquals(185, radioEfectivo(150, 35.0))
        assertEquals(200, radioEfectivo(150, 80.0))

        val r = nuevoRepo().conGuia()
            .registrarCheckIn("LIN-009", "Hotel Plaza", "", puntoAlNorte(0.0, Double.NaN))
        assertFalse(r.requiereRevision)
    }

    @Test
    fun `Caso 9 regresiones titularidad coordinador y puntualidad`() {
        // Titularidad: guia.demo no es titular de LIN-002 (DRV-001).
        val rep = nuevoRepo().conGuia()
        assertFailsWith<IllegalArgumentException> {
            rep.registrarCheckIn("LIN-002", "Hotel Plaza")
        }

        // Coordinador no puede registrar ejecución.
        val repCoord = nuevoRepo().conCoordinador()
        assertFailsWith<IllegalArgumentException> {
            repCoord.registrarCheckIn("LIN-009", "Hotel Plaza")
        }

        // Puntualidad: a las 07:50 ya pasó el límite de 07:45.
        val relojTarde = Clock.fixed(Instant.parse("2026-10-19T07:50:00Z"), ZoneOffset.UTC)
        val repTarde = RepositorioLince(AlmacenEstadoMemoria(), relojTarde).conGuia()
        val error = assertFailsWith<IllegalArgumentException> {
            repTarde.registrarCheckIn("LIN-009", "Hotel Plaza")
        }
        assertTrue(error.message!!.contains("15 minutos"))
    }
}
