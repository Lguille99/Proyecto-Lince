package cl.apiavengers.lince.modelo

data class DatosCorreo(
    val destinatario: String,
    val asunto: String,
    val cuerpo: String
)

object CorreoAviso {
    const val DESTINATARIO_DEMO = "operaciones.demo@example.com"

    fun generar(
        servicio: Servicio,
        registros: List<RegistroOperativo>
    ): DatosCorreo {
        val bitacoras = registros.filter { it.tipo == TipoRegistro.BITACORA }
        val resumen = if (bitacoras.isEmpty()) {
            "Sin bitácoras registradas."
        } else {
            bitacoras.joinToString("\n") { registro ->
                "- [${registro.categoria}] ${registro.descripcion} (${registro.fechaHora})"
            }
        }
        val vuelo = buildString {
            if (servicio.codigoVuelo.isNotBlank()) {
                append("Vuelo ").append(servicio.codigoVuelo)
                if (servicio.horaVueloActualizada.isNotBlank()) {
                    append(" · nueva hora ").append(servicio.horaVueloActualizada)
                }
                if (servicio.vueloRetrasado) {
                    append(" · RETRASADO")
                    if (servicio.motivoRetrasoVuelo.isNotBlank()) {
                        append(": ").append(servicio.motivoRetrasoVuelo)
                    }
                }
            } else {
                append("Servicio sin vuelo asociado.")
            }
        }
        val cuerpo = buildString {
            appendLine("Aviso operativo de servicio")
            appendLine("Referencia: ${servicio.reserva.ifBlank { servicio.id }}")
            appendLine("Servicio: ${servicio.id} · ${servicio.titulo}")
            appendLine("Ruta: ${servicio.recogida} -> ${servicio.destino}")
            appendLine("Fecha y hora: ${servicio.fecha} ${servicio.hora}")
            appendLine("Vuelo: $vuelo")
            appendLine()
            appendLine("Resumen de bitácora:")
            appendLine(resumen)
        }
        return DatosCorreo(
            destinatario = DESTINATARIO_DEMO,
            asunto = "Aviso ${servicio.reserva.ifBlank { servicio.id }} · ${servicio.id}",
            cuerpo = cuerpo
        )
    }
}
