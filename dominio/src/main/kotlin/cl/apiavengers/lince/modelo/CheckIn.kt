package cl.apiavengers.lince.modelo

enum class MotivoRevision {
    GPS_BAJA_PRECISION,
    GPS_NO_DISPONIBLE,
    UBICACION_SIMULADA
}

data class ResultadoCheckIn(
    val servicioId: String,
    val evaluacion: EvaluacionGeocerca? = null,
    val motivosRevision: Set<MotivoRevision> = emptySet()
) {
    val requiereRevision: Boolean get() = motivosRevision.isNotEmpty()
}
