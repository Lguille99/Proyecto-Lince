package cl.apiavengers.lince.datos

import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Idioma
import cl.apiavengers.lince.modelo.PasajeroFicticio

data class CambioServicio(
    val estado: EstadoServicio,
    val asignadoA: String,
    val acompananteId: String? = null,
    val respondidoPor: String? = null,
    val respondidoEn: String? = null,
    val motivoRechazo: String? = null,
    val inicioEn: String? = null,
    val terminoEn: String? = null,
    val inicioPor: String? = null,
    val ubicacionInicio: String? = null,
    val ubicacionTermino: String? = null,
    val latitudInicio: Double? = null,
    val longitudInicio: Double? = null,
    val precisionInicioMetros: Double? = null,
    val distanciaInicioMetros: Double? = null,
    val latitudTermino: Double? = null,
    val longitudTermino: Double? = null,
    val precisionTerminoMetros: Double? = null,
    val ultimaLatitud: Double? = null,
    val ultimaLongitud: Double? = null,
    val ultimaPrecisionMetros: Double? = null,
    val ultimaUbicacionEn: String? = null,
    val observaciones: String = "",
    val puntaje: Int? = null,
    val calificadoPor: String? = null,
    val calificadoEn: String? = null,
    val reasignadoPor: String? = null,
    val reasignadoEn: String? = null,
    val pasajerosDetalle: List<PasajeroFicticio> = emptyList(),
    val codigoVuelo: String = "",
    val horaVueloOriginal: String = "",
    val horaVueloActualizada: String = "",
    val vueloRetrasado: Boolean = false,
    val motivoRetrasoVuelo: String = ""
)

data class CambioPerfil(
    val nombre: String,
    val correo: String,
    val telefono: String,
    val zona: String,
    val idiomas: List<Idioma>
)

data class EstadoGuardado(
    val servicios: Map<String, CambioServicio> = emptyMap(),
    val perfiles: Map<String, CambioPerfil> = emptyMap()
)

interface AlmacenEstado {
    fun leer(): EstadoGuardado
    fun guardar(estado: EstadoGuardado)
}

class AlmacenEstadoMemoria(
    private var estado: EstadoGuardado = EstadoGuardado()
) : AlmacenEstado {
    override fun leer(): EstadoGuardado = estado
    override fun guardar(estado: EstadoGuardado) {
        this.estado = estado
    }
}
