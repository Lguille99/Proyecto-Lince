package cl.apiavengers.lince.modelo

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class EstadoServicio(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    CONFIRMADA("Confirmada"),
    COMPLETADA("Completada"),
    RECHAZADA("Rechazada"),
    MODIFICADA("Modificada"),
    FINALIZADA("Finalizada")
}

enum class Idioma(val etiqueta: String) {
    ESPANOL("Español"),
    INGLES("Inglés")
}

enum class Modalidad(val etiqueta: String) {
    TRANSFER("Transfer"),
    GUIDED_SERVICE("Servicio guiado"),
    EXCURSION("Excursión")
}

data class PasajeroFicticio(
    val nombre: String,
    val idiomas: List<Idioma> = listOf(Idioma.ESPANOL)
)

data class Servicio(
    val id: String,
    val titulo: String,
    val tipo: String,
    val fecha: String,
    val hora: String,
    val recogida: String,
    val destino: String,
    val asignadoA: String,
    val estado: EstadoServicio = EstadoServicio.PENDIENTE,
    val acompananteId: String? = null,
    val idiomaRequerido: Idioma = Idioma.ESPANOL,
    val modalidad: Modalidad = Modalidad.TRANSFER,
    val almuerzoIncluido: Boolean = false,
    val itinerario: List<String> = emptyList(),
    val resenaHistorica: String = "",
    val hotelRecogida: String = recogida,
    val tarifa: Int = 0,
    val pasajeros: Int = 1,
    val diasTour: Int = 1,
    val respondidoPor: String? = null,
    val respondidoEn: String? = null,
    val motivoRechazo: String? = null,
    val inicioEn: String? = null,
    val terminoEn: String? = null,
    val inicioPor: String? = null,
    val ubicacionInicio: String? = null,
    val ubicacionTermino: String? = null,
    val latitudRecogida: Double? = null,
    val longitudRecogida: Double? = null,
    val radioGeocercaMetros: Int = RADIO_GEOCERCA_PREDETERMINADO_METROS,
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
    val srv: String = "",
    val statusPL: String? = null,
    val oficina: String = "",
    val cliente: String = "",
    val reserva: String = "",
    val pasajeroNombre: String = "",
    val vehiculo: String = "",
    val notas: String = "",
    val asignacionActualizadoEn: String? = null,
    val pasajerosDetalle: List<PasajeroFicticio> = emptyList(),
    val codigoVuelo: String = "",
    val horaVueloOriginal: String = "",
    val horaVueloActualizada: String = "",
    val vueloRetrasado: Boolean = false,
    val motivoRetrasoVuelo: String = ""
) {
    val inicioProgramado: LocalDateTime
        get() = LocalDateTime.of(LocalDate.parse(fecha), LocalTime.parse(hora))

    fun esDe(usuarioId: String): Boolean =
        asignadoA == usuarioId || acompananteId == usuarioId

    fun esTitular(usuarioId: String): Boolean = asignadoA == usuarioId

    val tieneGeocerca: Boolean
        get() = latitudRecogida != null && longitudRecogida != null && radioGeocercaMetros > 0

    val requiereTransportista: Boolean
        get() = modalidad == Modalidad.TRANSFER || modalidad == Modalidad.EXCURSION

    val requiereGuia: Boolean
        get() = modalidad == Modalidad.GUIDED_SERVICE

    val rolRequerido: Rol
        get() = if (requiereGuia) Rol.GUIA else Rol.TRANSPORTISTA

    val esServicioAeropuerto: Boolean
        get() = codigoVuelo.isNotBlank() ||
            destino.contains("Aeropuerto", true) ||
            recogida.contains("Aeropuerto", true)
}

data class ResumenCoordinador(
    val serviciosActivos: Int,
    val pendientes: Int,
    val confirmadas: Int,
    val rechazadas: Int,
    val enEjecucion: Int,
    val personasEquipo: Int,
    val personasDisponibles: Int,
    val historialTotal: Int
)
