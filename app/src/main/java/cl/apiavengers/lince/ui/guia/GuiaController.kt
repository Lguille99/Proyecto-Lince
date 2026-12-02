package cl.apiavengers.lince.ui.guia

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class GuiaUiState(
    val visible: Boolean = false,
    val indice: Int = 0,
    val pasos: List<PasoGuia> = emptyList(),
    val cargado: Boolean = false
) {
    val pasoActual: PasoGuia? get() = pasos.getOrNull(indice)
}

enum class PosicionTarjeta { ARRIBA, ABAJO, CENTRADA }

fun posicionTarjeta(centroObjetivoY: Float?, altoPantalla: Float): PosicionTarjeta = when {
    centroObjetivoY == null || altoPantalla <= 0f -> PosicionTarjeta.CENTRADA
    centroObjetivoY < altoPantalla / 2f -> PosicionTarjeta.ABAJO
    else -> PosicionTarjeta.ARRIBA
}

class GuiaController(
    private val almacen: AlmacenGuia,
    private val guion: GuionGuia
) {
    private val _estado = MutableStateFlow(GuiaUiState(pasos = guion.pasos))
    val estado: StateFlow<GuiaUiState> = _estado.asStateFlow()

    suspend fun abrirSiEsPrimeraVez() {
        val visto = almacen.visto(guion.rol)
        _estado.update { it.copy(cargado = true, visible = !visto, indice = 0) }
    }

    fun abrirManual() {
        _estado.update { it.copy(visible = true, indice = 0) }
    }

    fun anterior() {
        _estado.update { if (it.indice > 0) it.copy(indice = it.indice - 1) else it }
    }

    suspend fun siguiente() {
        val actual = _estado.value
        if (actual.indice >= actual.pasos.lastIndex) {
            finalizar()
        } else {
            _estado.update { it.copy(indice = it.indice + 1) }
        }
    }

    suspend fun saltar() {
        finalizar()
    }

    private suspend fun finalizar() {
        almacen.marcarVisto(guion.rol)
        _estado.update { it.copy(visible = false, indice = 0) }
    }
}
