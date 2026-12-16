package cl.apiavengers.lince.modelo

import androidx.compose.runtime.Immutable

@Immutable
data class LlegadaEnRevisionUi(
    val hitoId: String? = null,
    val servicioId: String,
    val nombreServicio: String,
    val motivo: MotivoRevision
)

@Immutable
data class LinceUiState(
    val usuario: Usuario? = null,
    val servicios: List<Servicio> = emptyList(),
    val historial: List<Servicio> = emptyList(),
    val equipo: List<Usuario> = emptyList(),
    val resumen: ResumenCoordinador? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null,
    val esError: Boolean = false,
    val ultimaSincronizacion: String? = null,
    val conectado: Boolean = true,
    val pendientesSincronizar: Int = 0,
    val sincronizando: Boolean = false,
    val checkInsConRevision: Int = 0,
    val llegadasEnRevision: List<LlegadaEnRevisionUi> = emptyList(),
    val registros: List<RegistroOperativo> = emptyList()
)
