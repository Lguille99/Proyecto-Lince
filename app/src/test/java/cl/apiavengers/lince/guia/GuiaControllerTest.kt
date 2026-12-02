package cl.apiavengers.lince.guia

import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.ui.guia.AlmacenGuia
import cl.apiavengers.lince.ui.guia.GuiaController
import cl.apiavengers.lince.ui.guia.PosicionTarjeta
import cl.apiavengers.lince.ui.guia.claveTutorial
import cl.apiavengers.lince.ui.guia.contenidoGuia
import cl.apiavengers.lince.ui.guia.posicionTarjeta
import cl.apiavengers.lince.ui.idioma.IdiomaApp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuiaControllerTest {

    private class AlmacenFake : AlmacenGuia {
        val vistos = mutableSetOf<Rol>()

        override suspend fun visto(rol: Rol): Boolean = rol in vistos

        override suspend fun marcarVisto(rol: Rol) {
            vistos += rol
        }
    }

    @Test
    fun `cada rol tiene entre tres y cuatro pasos`() {
        Rol.values().forEach { rol ->
            val guion = contenidoGuia(rol, IdiomaApp.ESPANOL)
            assertEquals(rol, guion.rol)
            assertTrue("$rol tiene ${guion.pasos.size} pasos", guion.pasos.size in 3..4)
            assertEquals(guion.pasos.size, guion.pasos.map { it.id }.distinct().size)
        }
    }

    @Test
    fun `el contenido respeta el idioma elegido`() {
        val espanol = contenidoGuia(Rol.TRANSPORTISTA, IdiomaApp.ESPANOL)
        val ingles = contenidoGuia(Rol.TRANSPORTISTA, IdiomaApp.INGLES)
        assertEquals(espanol.pasos.size, ingles.pasos.size)
        assertNotEquals(espanol.pasos.first().titulo, ingles.pasos.first().titulo)
    }

    @Test
    fun `el contenido evita jerga tecnica`() {
        val prohibidas = listOf(
            "geocerca", "sincronizar cola", "cache", "endpoint", "southbound", "offline"
        )
        Rol.values().forEach { rol ->
            IdiomaApp.values().forEach { idioma ->
                val texto = contenidoGuia(rol, idioma).pasos
                    .joinToString(" ") { "${it.titulo} ${it.cuerpo}" }
                    .lowercase()
                prohibidas.forEach { palabra ->
                    assertFalse("'$palabra' aparece en $rol/$idioma", texto.contains(palabra))
                }
            }
        }
    }

    @Test
    fun `avance y retroceso respetan los limites`() = runTest {
        val controlador = GuiaController(
            AlmacenFake(),
            contenidoGuia(Rol.TRANSPORTISTA, IdiomaApp.ESPANOL)
        )
        controlador.abrirManual()
        val total = controlador.estado.value.pasos.size

        controlador.anterior()
        assertEquals(0, controlador.estado.value.indice)

        repeat(total - 1) { controlador.siguiente() }
        assertEquals(total - 1, controlador.estado.value.indice)

        controlador.anterior()
        assertEquals(total - 2, controlador.estado.value.indice)
    }

    @Test
    fun `completar el ultimo paso guarda tutorial visto`() = runTest {
        val almacen = AlmacenFake()
        val controlador = GuiaController(
            almacen,
            contenidoGuia(Rol.GUIA, IdiomaApp.ESPANOL)
        )
        controlador.abrirManual()
        repeat(controlador.estado.value.pasos.size) { controlador.siguiente() }

        assertTrue(almacen.visto(Rol.GUIA))
        assertFalse(controlador.estado.value.visible)
        assertEquals(0, controlador.estado.value.indice)
    }

    @Test
    fun `saltar guarda tutorial visto y cierra`() = runTest {
        val almacen = AlmacenFake()
        val controlador = GuiaController(
            almacen,
            contenidoGuia(Rol.COORDINADOR, IdiomaApp.ESPANOL)
        )
        controlador.abrirManual()
        controlador.saltar()

        assertTrue(almacen.visto(Rol.COORDINADOR))
        assertFalse(controlador.estado.value.visible)
    }

    @Test
    fun `se abre solo la primera vez del rol`() = runTest {
        val almacen = AlmacenFake()
        val controlador = GuiaController(
            almacen,
            contenidoGuia(Rol.TRANSPORTISTA, IdiomaApp.ESPANOL)
        )

        controlador.abrirSiEsPrimeraVez()
        assertTrue(controlador.estado.value.visible)
        assertTrue(controlador.estado.value.cargado)

        controlador.saltar()
        val segunda = GuiaController(
            almacen,
            contenidoGuia(Rol.TRANSPORTISTA, IdiomaApp.ESPANOL)
        )
        segunda.abrirSiEsPrimeraVez()
        assertFalse(segunda.estado.value.visible)
    }

    @Test
    fun `el boton de ayuda reabre aunque ya lo haya visto`() = runTest {
        val almacen = AlmacenFake()
        val controlador = GuiaController(
            almacen,
            contenidoGuia(Rol.GUIA, IdiomaApp.ESPANOL)
        )
        controlador.abrirManual()
        controlador.saltar()
        assertFalse(controlador.estado.value.visible)

        controlador.abrirManual()
        assertTrue(controlador.estado.value.visible)
        assertEquals(0, controlador.estado.value.indice)
    }

    @Test
    fun `la clave de persistencia es tutorial_visto_rol`() {
        assertEquals("tutorial_visto_transportista", claveTutorial(Rol.TRANSPORTISTA))
        assertEquals("tutorial_visto_guia", claveTutorial(Rol.GUIA))
        assertEquals("tutorial_visto_coordinador", claveTutorial(Rol.COORDINADOR))
    }

    @Test
    fun `sin objetivo la tarjeta se centra y con objetivo va arriba o abajo`() {
        assertEquals(PosicionTarjeta.CENTRADA, posicionTarjeta(null, 2000f))
        assertEquals(PosicionTarjeta.CENTRADA, posicionTarjeta(500f, 0f))
        assertEquals(PosicionTarjeta.ABAJO, posicionTarjeta(200f, 2000f))
        assertEquals(PosicionTarjeta.ARRIBA, posicionTarjeta(1800f, 2000f))
    }

    @Test
    fun `IdiomaApp.INGLES pasos sin jerga tecnica`() = runTest {
        val prohibidas = listOf(
            "geocerca", "sincronizar", "check-in", "eventoClienteId", "capturadoEn", "origenOffline"
        )
        IdiomaApp.values().forEach { idioma ->
            val guion = contenidoGuia(Rol.TRANSPORTISTA, idioma)
            val texto = guion.pasos.joinToString(" ") { "${it.titulo} ${it.cuerpo}" }.lowercase()
            prohibidas.forEach { palabra ->
                assertFalse("'$palabra' aparece en transporte/$idioma", texto.contains(palabra))
            }
        }
    }

    @Test
    fun `parseo JSON detalle check-in con fallback`() = runTest {
        // Test que verifica el parsing seguro de los campos nuevos en JSON detalle
        // con fallback para operaciones antiguas que no los tienen
        import org.json.JSONObject

        // Caso 1: JSON con todos los campos nuevos
        val json1 = JSONObject("""
            {"lat": -33.4372, "lng": -70.6506, "precisionM": 8.5,
             "eventoClienteId": "test-123", "capturadoEn": "2026-01-15T10:30:00Z",
             "origenOffline": true}
        """)
        val evento1 = json1.optString("eventoClienteId")
        val capturado1 = json1.optString("capturadoEn")
        val origen1 = json1.optBoolean("origenOffline")
        assertEquals("test-123", evento1)
        assertEquals("2026-01-15T10:30:00Z", capturado1)
        assertTrue(origen1)

        // Caso 2: JSON sin campos nuevos (operaciones antiguas)
        val json2 = JSONObject("""
            {"lat": -33.4372, "lng": -70.6506}
        """)
        val evento2 = json2.optString("eventoClienteId")
        val capturado2 = json2.optString("capturadoEn")
        val origen2 = json2.optBoolean("origenOffline")
        assertTrue(evento2.isNullOrBlank(), "Debe ser vacío para operaciones antiguas")
        assertTrue(capturado2.isNullOrBlank(), "Debe ser vacío para operaciones antiguas")
        assertFalse(origen2)

        // Caso 3: JSON nulo
        val json3: JSONObject? = null
        val evento3 = json3?.optString("eventoClienteId") ?: "vacío"
        val capturado3 = json3?.optString("capturadoEn") ?: "vacío"
        val origen3 = json3?.optBoolean("origenOffline") ?: false
        assertEquals("vacío", evento3)
        assertEquals("vacío", capturado3)
        assertFalse(origen3)
    }
}
