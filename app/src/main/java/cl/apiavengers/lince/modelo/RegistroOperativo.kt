package cl.apiavengers.lince.modelo

import androidx.compose.runtime.Immutable

enum class TipoRegistro {
    BITACORA,
    VUELO,
    AVISO_EMAIL
}

enum class CategoriaBitacora {
    INCIDENCIA,
    REPORTE_VIAJE,
    AEROPUERTO,
    EXCURSION,
    OTRO
}

enum class EstadoBitacora {
    ABIERTA,
    EN_REVISION,
    RESUELTA
}

@Immutable
data class RegistroOperativo(
    val id: Long = 0,
    val servicioId: String,
    val tipo: TipoRegistro,
    val categoria: String,
    val descripcion: String,
    val estado: String,
    val autorNombre: String,
    val autorRol: String,
    val fechaHora: String,
    val evidencia: String? = null,
    val datos: String = ""
)

data class BitacoraServicio(
    val servicioId: String,
    val categoria: CategoriaBitacora,
    val descripcion: String,
    val evidenciaSimulada: String? = null
) {
    init {
        require(servicioId.isNotBlank()) { "El servicio de la bitácora es obligatorio." }
        require(descripcion.trim().length in 5..600) {
            "La descripción de la bitácora debe tener entre 5 y 600 caracteres."
        }
        require(evidenciaSimulada == null || evidenciaSimulada.length <= 300) {
            "La evidencia simulada no puede superar 300 caracteres."
        }
    }
}
