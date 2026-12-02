package cl.apiavengers.lince

import cl.apiavengers.lince.datos.southbound.ServicioSouthbound
import cl.apiavengers.lince.datos.southbound.estadoDe
import cl.apiavengers.lince.datos.DatosPrueba
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.LlegadaEnRevisionUi
import cl.apiavengers.lince.modelo.MotivoRevision
import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.modelo.Servicio
import cl.apiavengers.lince.ui.guia.contenidoGuia
import cl.apiavengers.lince.ui.idioma.IdiomaApp
import cl.apiavengers.lince.ui.screens.calcularBadgesCoordinador
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlineacionDemoTest {

    @Test
    fun mapeoCodigosSouthbound_CF_RQ_DI_OK() {
        fun svc(estadoServicio: String, statusPL: String?): ServicioSouthbound =
            mockk(relaxed = true) {
                every { this@mockk.estadoServicio } returns estadoServicio
                every { this@mockk.statusPL } returns statusPL
            }

        assertEquals(EstadoServicio.CONFIRMADA, estadoDe(svc("CF", "CF"), activo = true))
        assertEquals(EstadoServicio.PENDIENTE, estadoDe(svc("RQ", "RQ"), activo = true))
        assertEquals(EstadoServicio.CONFIRMADA, estadoDe(svc("DI", "DI"), activo = true))
        assertEquals(EstadoServicio.CONFIRMADA, estadoDe(svc("OK", "OK"), activo = true))
    }

    @Test
    fun badgeTarde_dinamico_alDia_vs_atrasadoSinCheckIn_y_revisionPendienteObservada() {
        val base = Servicio(
            id = "S1", titulo = "T", tipo = "Transfer", fecha = "2026-12-02", hora = "10:00",
            recogida = "A", destino = "B", asignadoA = "GUI-002", estado = EstadoServicio.CONFIRMADA
        )
        // Al día: hora futura, sin revisión
        val alDia = calcularBadgesCoordinador(
            base.copy(hora = "23:59"),
            llegadasEnRevision = emptyList(),
            ahoraFecha = LocalDate.parse("2026-12-02"),
            ahoraHora = LocalTime.parse("10:00")
        )
        assertTrue("Confirmado" in alDia)
        assertTrue("Tarde" !in alDia)
        assertTrue("Equipo" in alDia)

        // Atrasado sin check-in
        val atrasado = calcularBadgesCoordinador(
            base.copy(hora = "08:00", inicioEn = null),
            llegadasEnRevision = emptyList(),
            ahoraFecha = LocalDate.parse("2026-12-02"),
            ahoraHora = LocalTime.parse("10:30")
        )
        assertTrue("Tarde" in atrasado)

        // Revision pendiente/observada (llegada en revisión por check-in resiliente)
        val enRevision = calcularBadgesCoordinador(
            base.copy(hora = "23:59"),
            llegadasEnRevision = listOf(
                LlegadaEnRevisionUi(servicioId = "S1", nombreServicio = "T", motivo = MotivoRevision.GPS_BAJA_PRECISION)
            ),
            ahoraFecha = LocalDate.parse("2026-12-02"),
            ahoraHora = LocalTime.parse("10:00")
        )
        assertTrue("Tarde" in enRevision)
    }

    @Test
    fun rolPasajero_guiones_datosChile_sinIdsDuplicados() {
        assertTrue(Rol.values().any { it == Rol.PASAJERO })

        Rol.values().forEach { rol ->
            val es = contenidoGuia(rol, IdiomaApp.ESPANOL)
            val en = contenidoGuia(rol, IdiomaApp.INGLES)
            assertTrue("$rol ES debe tener 3-4 pasos", es.pasos.size in 3..4)
            assertTrue("$rol EN debe tener 3-4 pasos", en.pasos.size in 3..4)
        }

        val ids = DatosPrueba.usuarios.map { it.id } + DatosPrueba.servicios(java.time.LocalDate.of(2026,12,2)).map { it.id }
        assertEquals("IDs duplicados en DatosPrueba", ids.size, ids.toSet().size)

        val zonas = (DatosPrueba.usuarios.map { it.zona } + DatosPrueba.servicios(java.time.LocalDate.of(2026,12,2)).map { it.destino } + DatosPrueba.servicios(java.time.LocalDate.of(2026,12,2)).map { it.recogida })
            .joinToString(" ")
        assertTrue("DatosPrueba debe contener datos de Chile", zonas.contains("Santiago") || zonas.contains("Chile") || zonas.contains("CL"))
    }
}
