package cl.apiavengers.lince.datos.local

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class TipoOperacionSync {
    CONFIRMAR,
    RECHAZAR,
    CHECK_IN,
    CHECK_OUT,
    REPORTAR_UBICACION,
    CALIFICAR,
    REASIGNAR,
    PERFIL,
    DISPONIBILIDAD
}

data class OperacionPendiente(
    val tipo: TipoOperacionSync,
    val servicioId: String? = null,
    val detalle: String = "",
    val usuarioId: String? = null
)

interface Sincronizador {
    suspend fun enviar(operacion: OperacionPendienteEntity): Boolean
}

class SincronizadorLocal(private val pausaMs: Long = 120) : Sincronizador {
    override suspend fun enviar(operacion: OperacionPendienteEntity): Boolean {
        delay(pausaMs)
        return true
    }
}

class ColaSincronizacion(private val dao: OperacionPendienteDao) {
    fun encolar(operacion: OperacionPendiente): Long {
        val id = dao.insertar(
            OperacionPendienteEntity(
                tipo = operacion.tipo.name,
                servicioId = operacion.servicioId,
                detalle = operacion.detalle,
                usuarioId = operacion.usuarioId,
                creadoEn = LocalDateTime.now().withNano(0).toString(),
                estado = EstadoOperacion.PENDIENTE.name,
                idempotencyKey = UUID.randomUUID().toString()
            )
        )
        actualizarPendientes(operacion.usuarioId)
        return id
    }

    fun pendientesPara(usuarioId: String?): List<OperacionPendienteEntity> =
        dao.consultarPorEstado(EstadoOperacion.PENDIENTE.name)
            .filter { it.usuarioId == usuarioId }

    fun contarPara(usuarioId: String?): Int =
        pendientesPara(usuarioId).size

    fun contar(): Int = dao.contarPorEstado(EstadoOperacion.PENDIENTE.name)

    fun actualizarPendientes(usuarioId: String? = null) {
        _pendientes.value = contarPara(usuarioId)
    }

    private fun enPeriodoDeEspera(operacion: OperacionPendienteEntity): Boolean {
        val intentos = operacion.intentos
        if (intentos == 0) return false
        val ultimoIntento = operacion.ultimoIntentoEn ?: operacion.creadoEn
        val fechaUltimoIntento = LocalDateTime.parse(ultimoIntento)
        // Backoff gradual: 0 min tras 1ª falla, 5 min tras 2ª, 15 min tras 3ª, 1h tras 4ª, 4h tras 5ª, 12h después
        val minutosEspera = when (intentos) {
            0, 1 -> 0
            2 -> 5
            3 -> 15
            4 -> 60
            5 -> 240
            else -> 720
        }
        return fechaUltimoIntento.plusMinutes(minutosEspera.toLong()) > LocalDateTime.now()
    }

    suspend fun sincronizar(sincronizador: Sincronizador, usuarioId: String?): Int = candado.withLock {
        var enviadas = 0
        var restantes = 0
        pendientesPara(usuarioId).forEach { operacion ->
            if (enPeriodoDeEspera(operacion)) {
                restantes++
                return@forEach
            }
            val exito = runCatching { sincronizador.enviar(operacion) }.getOrDefault(false)
            val ahora = LocalDateTime.now().withNano(0).toString()
            if (exito) {
                dao.actualizarEstado(operacion.id, EstadoOperacion.SINCRONIZADA.name)
                enviadas++
            } else {
                // Mantener en PENDIENTE hasta recibir confirmación del servidor
                dao.registrarIntento(operacion.id)
                dao.actualizarUltimoIntento(operacion.id, ahora)
                restantes++
            }
        }
        actualizarPendientes(usuarioId)
        enviadas
    }

    fun limpiarSincronizadas() {
        dao.borrarPorEstado(EstadoOperacion.SINCRONIZADA.name)
    }

    companion object {
        private val candado = Mutex()
        private val _pendientes = MutableStateFlow(0)
        val pendientes: StateFlow<Int> = _pendientes.asStateFlow()
    }
}
