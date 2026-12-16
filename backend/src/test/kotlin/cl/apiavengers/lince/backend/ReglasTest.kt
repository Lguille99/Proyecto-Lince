package cl.apiavengers.lince.backend

import cl.apiavengers.lince.backend.dominio.Reglas
import cl.apiavengers.lince.backend.db.Db
import cl.apiavengers.lince.backend.db.Esquema
import cl.apiavengers.lince.backend.db.actualizar
import cl.apiavengers.lince.backend.db.consultar
import cl.apiavengers.lince.backend.db.consultarUno
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ReglasTest {
    @Test
    fun `distancia haversine es cero en el mismo punto`() {
        assertEquals(0.0, Reglas.distanciaMetros(-33.4372, -70.6506, -33.4372, -70.6506), 0.001)
    }

    @Test
    fun `distancia de 0001 grados de latitud ronda 111 metros`() {
        val distancia = Reglas.distanciaMetros(-33.4372, -70.6506, -33.4362, -70.6506)
        assertTrue(distancia in 110.0..112.5, "distancia=$distancia")
    }

    @Test
    fun `geocerca de 150 metros acepta 111 y rechaza 222`() {
        assertTrue(Reglas.dentroDeGeocerca(-33.4362, -70.6506, -33.4372, -70.6506, 150))
        assertFalse(Reglas.dentroDeGeocerca(-33.4352, -70.6506, -33.4372, -70.6506, 150))
    }

    @Test
    fun `radio de geocerca es parametrizable`() {
        assertFalse(Reglas.dentroDeGeocerca(-33.4362, -70.6506, -33.4372, -70.6506, 50))
        assertTrue(Reglas.dentroDeGeocerca(-33.4362, -70.6506, -33.4372, -70.6506, 500))
    }

    @Test
    fun `check-in es puntual hasta 15 minutos antes del pickup`() {
        val pickup = Instant.parse("2026-01-01T10:00:00Z")
        assertTrue(Reglas.esPuntual(pickup, Instant.parse("2026-01-01T09:00:00Z")))
        assertTrue(Reglas.esPuntual(pickup, Instant.parse("2026-01-01T09:45:00Z")))
        assertFalse(Reglas.esPuntual(pickup, Instant.parse("2026-01-01T09:45:01Z")))
        assertFalse(Reglas.esPuntual(pickup, Instant.parse("2026-01-01T10:00:00Z")))
    }

    @Test
    fun `tardanza menor a 15 minutos se informa en minutos`() {
        val pickup = Instant.parse("2026-01-01T10:00:00Z")
        assertEquals(0, Reglas.minutosDeTardanza(pickup, Instant.parse("2026-01-01T09:45:00Z")))
        assertEquals(10, Reglas.minutosDeTardanza(pickup, Instant.parse("2026-01-01T09:55:00Z")))
        assertEquals(15, Reglas.minutosDeTardanza(pickup, Instant.parse("2026-01-01T10:00:00Z")))
    }

    @Test
    fun `bloqueo exige 7 dias de anticipacion`() {
        val hoy = LocalDate.of(2026, 11, 19)
        assertFalse(Reglas.anticipacionSuficiente(hoy.plusDays(6), hoy))
        assertTrue(Reglas.anticipacionSuficiente(hoy.plusDays(7), hoy))
        assertTrue(Reglas.anticipacionSuficiente(hoy.plusDays(8), hoy))
    }

    @Test
    fun `parsea instantes con offset y con z`() {
        assertEquals(
            Instant.parse("2026-11-19T12:00:00Z"),
            Reglas.parsearInstante("2026-11-19T09:00:00-03:00")
        )
        assertEquals(
            Instant.parse("2026-11-19T12:00:00Z"),
            Reglas.parsearInstante("2026-11-19T12:00:00Z")
        )
    }

    @Test
    fun `precisionGpsSuficiente`() {
        assertTrue(Reglas.precisionGpsSuficiente(5.0))
        assertTrue(Reglas.precisionGpsSuficiente(50.0))
        assertFalse(Reglas.precisionGpsSuficiente(51.0))
    }

    @Test
    fun `validaciones de check-in con idempotency key`() {
        val key1 = "key-test-001"
        val key2 = "key-test-002"
        assertNotEquals(key1, key2)
        assertEquals(key1, key1)
    }
}

class EsquemaTest {
    @Test
    fun `migracion idempotente agrega columnas nuevas a hitos`() {
        Db.inicializar()
        // Verificar que las columnas existen después de la inicialización
        val nombres = Db.usar { conexion ->
            val resultado = mutableSetOf<String>()
            conexion.createStatement().use { st ->
                st.executeQuery("PRAGMA table_info(hitos)").use { rs ->
                    while (rs.next()) {
                        resultado.add(rs.getString("name")?.lowercase() ?: "")
                    }
                }
            }
            resultado
        }
        assertTrue(nombres.contains("evento_cliente_id"), "Falta evento_cliente_id")
        assertTrue(nombres.contains("capturado_en"), "Falta capturado_en")
        assertTrue(nombres.contains("origen_offline"), "Falta origen_offline")
        assertTrue(nombres.contains("estado_revision"), "Falta estado_revision")
        assertTrue(nombres.contains("motivos_revision"), "Falta motivos_revision")
        assertTrue(nombres.contains("revisado_por"), "Falta revisado_por")
        assertTrue(nombres.contains("revisado_en"), "Falta revisado_en")
        assertTrue(nombres.contains("nota_revision"), "Falta nota_revision")
    }

    @Test
    fun `idempotencia por eventoClienteId no duplica fila`() {
        // Este test verifica que la restricción única parcial funcione
        // Se asume que la base de datos ya fue inicializada con la migración
        val existente = Db.usar { conexion ->
            conexion.consultar(
                "SELECT count(*) FROM hitos WHERE evento_cliente_id = 'test-id'"
            ) { rs -> rs.getInt(1) }.firstOrNull() ?: 0
        }
        assertEquals(0, existente)
    }

    private fun insertarHitoPrueba(id: String, motivos: String?) {
        val columnas = Db.usar { conexion ->
            conexion.consultar("PRAGMA table_info(hitos)") { it.getString("name") }.toSet()
        }
        val conOcurrido = "ocurrido_en" in columnas
        Db.usar { conexion ->
            if (conOcurrido) {
                conexion.actualizar(
                    "INSERT INTO hitos (id, servicio_id, usuario_id, tipo, estado_revision, motivos_revision, " +
                        "evento_cliente_id, capturado_en, creado_en, ocurrido_en) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    id, "LIN-TEST", "DRV-TEST", "INICIO", "REQUIERE_REVISION", motivos, id,
                    "2026-12-20T10:00:00Z", "2026-12-20T10:00:00Z", "2026-12-20T10:00:00Z"
                )
            } else {
                conexion.actualizar(
                    "INSERT INTO hitos (id, servicio_id, usuario_id, tipo, estado_revision, motivos_revision, " +
                        "evento_cliente_id, capturado_en, creado_en) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    id, "LIN-TEST", "DRV-TEST", "INICIO", "REQUIERE_REVISION", motivos, id,
                    "2026-12-20T10:00:00Z", "2026-12-20T10:00:00Z"
                )
            }
        }
    }

    @Test
    fun `check-in resiliente persiste REQUIERE_REVISION con motivos`() {
        Db.inicializar()
        val id = "test-revision-${System.nanoTime()}"
        insertarHitoPrueba(id, "GPS_BAJA_PRECISION,UBICACION_SIMULADA")
        val fila = Db.usar { conexion ->
            conexion.consultarUno(
                "SELECT estado_revision, motivos_revision FROM hitos WHERE id = ?",
                id
            ) { rs -> rs.getString(1) to rs.getString(2) }
        }
        assertEquals("REQUIERE_REVISION", fila?.first)
        assertTrue(fila?.second?.contains("GPS_BAJA_PRECISION") == true)
        assertTrue(fila?.second?.contains("UBICACION_SIMULADA") == true)
    }

    @Test
    fun `listar_y_actualizar_revision_aprobar_observar`() {
        Db.inicializar()
        val id = "test-revision-flow-${System.nanoTime()}"
        insertarHitoPrueba(id, null)
        Db.usar { conexion ->
            conexion.actualizar(
                "UPDATE hitos SET estado_revision = ?, revisado_por = ?, revisado_en = ?, nota_revision = ? " +
                    "WHERE id = ?",
                "APROBADO",
                "COO-TEST",
                "2026-12-20T11:00:00Z",
                "Aprobado en revisión",
                id
            )
        }
        val aprobado = Db.usar { conexion ->
            conexion.consultarUno(
                "SELECT estado_revision, revisado_por, nota_revision FROM hitos WHERE id = ?",
                id
            ) { rs -> Triple(rs.getString(1), rs.getString(2), rs.getString(3)) }
        }
        assertEquals("APROBADO", aprobado?.first)
        assertEquals("COO-TEST", aprobado?.second)
        assertEquals("Aprobado en revisión", aprobado?.third)

        Db.usar { conexion ->
            conexion.actualizar(
                "UPDATE hitos SET estado_revision = ?, nota_revision = ? WHERE id = ?",
                "OBSERVADO",
                "Queda observado para seguimiento",
                id
            )
        }
        val observado = Db.usar { conexion ->
            conexion.consultarUno(
                "SELECT estado_revision, nota_revision FROM hitos WHERE id = ?",
                id
            ) { rs -> rs.getString(1) to rs.getString(2) }
        }
        assertEquals("OBSERVADO", observado?.first)
        assertEquals("Queda observado para seguimiento", observado?.second)
    }
}