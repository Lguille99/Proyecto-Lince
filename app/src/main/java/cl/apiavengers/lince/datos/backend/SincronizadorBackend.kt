package cl.apiavengers.lince.datos.backend

import cl.apiavengers.lince.datos.local.OperacionPendienteEntity
import cl.apiavengers.lince.datos.local.Sincronizador
import org.json.JSONObject

class SincronizadorBackend(
    private val bearer: String?,
    private val api: BackendApi = BackendRed.api()
) : Sincronizador {
    override suspend fun enviar(operacion: OperacionPendienteEntity): Boolean {
        if (bearer == null) return false
        return try {
            when (operacion.tipo) {
                "CONFIRMAR" -> {
                    val body = HitoRequestBackend(
                        servicioId = operacion.servicioId.orEmpty(),
                        tipo = "CONFIRMACION"
                    )
                    api.crearHito(bearer, body).isSuccessful
                }
                "RECHAZAR" -> {
                    val motivo = runCatching { JSONObject(operacion.detalle).optString("motivo") }.getOrNull()
                    val body = HitoRequestBackend(
                        servicioId = operacion.servicioId.orEmpty(),
                        tipo = "RECHAZO",
                        motivoRechazo = motivo
                    )
                    api.crearHito(bearer, body).isSuccessful
                }
                "CHECK_IN" -> {
                    val json = runCatching { JSONObject(operacion.detalle) }.getOrNull()
                    val eventoClienteId = json?.optString("eventoClienteId")
                    val capturadoEn = json?.optString("capturadoEn")
                    val precisionM = json?.optDouble("precisionM")
                    val origenOffline = json?.optBoolean("origenOffline") ?: false
                    val lat = json?.optDouble("lat") ?: 0.0
                    val lng = json?.optDouble("lng") ?: 0.0
                    val observaciones = json?.optString("observaciones")
                    val body = CheckInRequestBackend(
                        servicioId = operacion.servicioId.orEmpty(),
                        lat = lat,
                        lng = lng,
                        precisionM = precisionM?.takeIf { !it.isNaN() },
                        observaciones = observaciones,
                        eventoClienteId = eventoClienteId ?: null,
                        capturadoEn = capturadoEn ?: null,
                        origenOffline = origenOffline
                    )
                    api.checkIn(bearer, body).isSuccessful
                }
                "CHECK_OUT" -> {
                    val json = runCatching { JSONObject(operacion.detalle) }.getOrNull()
                    val body = CheckOutRequestBackend(
                        servicioId = operacion.servicioId.orEmpty(),
                        lat = json?.optDouble("lat") ?: 0.0,
                        lng = json?.optDouble("lng") ?: 0.0,
                        precisionM = json?.optDouble("precision")?.takeIf { !it.isNaN() },
                        observaciones = json?.optString("observaciones")
                    )
                    api.checkOut(bearer, body).isSuccessful
                }
                "DISPONIBILIDAD" -> {
                    val json = runCatching { JSONObject(operacion.detalle) }.getOrNull()
                    val fecha = json?.optString("fecha")?.takeIf { it.isNotBlank() }
                        ?: Regex("""\d{4}-\d{2}-\d{2}""").find(operacion.detalle)?.value
                        ?: return false
                    val motivo = json?.optString("motivo")?.takeIf { it.isNotBlank() }
                        ?: when {
                            operacion.detalle.contains("disponible") -> "disponible"
                            operacion.detalle.contains("bloqueado") -> "bloqueado"
                            else -> null
                        }
                    val bloqueado = when (motivo) {
                        "disponible" -> false
                        "bloqueado" -> true
                        else -> true // payload antiguo ambiguo: solo se usaba para bloquear
                    }
                    if (bloqueado) {
                        val response = api.bloquearDisponibilidad(bearer, DisponibilidadRequestBackend(fecha = fecha, motivo = motivo))
                        response.isSuccessful || response.code() == 409
                    } else {
                        val listado = api.listarDisponibilidad(bearer)
                        if (!listado.isSuccessful) return false
                        val bloqueo = listado.body().orEmpty().firstOrNull { it.fecha == fecha }
                            ?: return true // ya no existe bloqueo remoto para esa fecha
                        val eliminado = api.eliminarDisponibilidad(bearer, bloqueo.id)
                        eliminado.isSuccessful || eliminado.code() == 404
                    }
                }
                "REPORTAR_UBICACION" -> {
                    val json = runCatching { JSONObject(operacion.detalle) }.getOrNull()
                    val body = HitoRequestBackend(
                        servicioId = operacion.servicioId.orEmpty(),
                        tipo = "REPORTE_POSICION",
                        lat = json?.optDouble("lat"),
                        lng = json?.optDouble("lng"),
                        precisionM = json?.optDouble("precision")?.takeIf { !it.isNaN() }
                    )
                    api.crearHito(bearer, body).isSuccessful
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }
}
