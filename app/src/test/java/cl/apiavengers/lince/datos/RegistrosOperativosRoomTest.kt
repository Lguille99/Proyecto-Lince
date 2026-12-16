package cl.apiavengers.lince.datos

import androidx.room.Room
import cl.apiavengers.lince.datos.local.EstadoServicioEntity
import cl.apiavengers.lince.datos.local.LinceDatabase
import cl.apiavengers.lince.datos.local.RepositorioRegistros
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Idioma
import cl.apiavengers.lince.modelo.PasajeroFicticio
import cl.apiavengers.lince.modelo.TipoRegistro
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RegistrosOperativosRoomTest {
    private val contexto get() = RuntimeEnvironment.getApplication()
    private lateinit var db: LinceDatabase

    @Before fun preparar() {
        db = Room.inMemoryDatabaseBuilder(contexto, LinceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun limpiar() {
        db.close()
    }

    @Test fun persisteBitacoraYListaPorServicio() {
        val repo = RepositorioRegistros(db.registroOperativoDao())
        repo.registrar(
            servicioId = "LIN-006",
            tipo = TipoRegistro.BITACORA,
            categoria = "AEROPUERTO",
            descripcion = "Pasajeros avisados del retraso",
            estado = "ABIERTA",
            autorId = "DRV-002",
            autorNombre = "Diego Ruta (Demo Transfer 2)",
            autorRol = "TRANSPORTISTA",
            fechaHora = "2026-12-20T06:30:00"
        )
        repo.registrar(
            servicioId = "LIN-001",
            tipo = TipoRegistro.BITACORA,
            categoria = "REPORTE_VIAJE",
            descripcion = "Servicio sin novedades",
            estado = "RESUELTA",
            autorId = "DRV-001",
            autorNombre = "Carlos Vega (Demo Transfer)",
            autorRol = "TRANSPORTISTA",
            fechaHora = "2026-12-20T09:00:00"
        )
        assertEquals(2, repo.listar().size)
        val deServicio = repo.listarDe("LIN-006")
        assertEquals(1, deServicio.size)
        assertEquals("AEROPUERTO", deServicio.first().categoria)
    }

    @Test fun persistePasajerosFicticiosYVuelo() {
        val cambio = CambioServicio(
            estado = EstadoServicio.MODIFICADA,
            asignadoA = "DRV-002",
            pasajerosDetalle = listOf(
                PasajeroFicticio("Ana Ríos (Demo)", listOf(Idioma.ESPANOL, Idioma.INGLES)),
                PasajeroFicticio("Luis Marín (Demo)", listOf(Idioma.ESPANOL))
            ),
            codigoVuelo = "SB-2201",
            horaVueloOriginal = "07:00",
            horaVueloActualizada = "08:15",
            vueloRetrasado = true,
            motivoRetrasoVuelo = "Tráfico aéreo"
        )
        db.estadoDao().reemplazar(
            listOf(EstadoServicioEntity.desde("LIN-006", cambio)),
            emptyList()
        )
        val leido = db.estadoDao().consultarServicios().first().aModelo()
        assertEquals(cambio.pasajerosDetalle, leido.pasajerosDetalle)
        assertEquals("SB-2201", leido.codigoVuelo)
        assertEquals("08:15", leido.horaVueloActualizada)
        assertTrue(leido.vueloRetrasado)
        assertEquals("Tráfico aéreo", leido.motivoRetrasoVuelo)
    }
}
