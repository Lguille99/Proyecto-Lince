package cl.apiavengers.lince.datos.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import cl.apiavengers.lince.datos.CambioPerfil
import cl.apiavengers.lince.datos.CambioServicio
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Idioma
import cl.apiavengers.lince.modelo.PasajeroFicticio

@Entity(tableName = "estado_servicios")
data class EstadoServicioEntity(
    @PrimaryKey val id: String,
    val estado: String,
    val asignadoA: String,
    val acompananteId: String?,
    val respondidoPor: String?,
    val respondidoEn: String?,
    val motivoRechazo: String?,
    val inicioEn: String?,
    val terminoEn: String?,
    val inicioPor: String?,
    val ubicacionInicio: String?,
    val ubicacionTermino: String?,
    val latitudInicio: Double?,
    val longitudInicio: Double?,
    val precisionInicioMetros: Double?,
    val distanciaInicioMetros: Double?,
    val latitudTermino: Double?,
    val longitudTermino: Double?,
    val precisionTerminoMetros: Double?,
    val ultimaLatitud: Double?,
    val ultimaLongitud: Double?,
    val ultimaPrecisionMetros: Double?,
    val ultimaUbicacionEn: String?,
    val observaciones: String,
    val puntaje: Int?,
    val calificadoPor: String?,
    val calificadoEn: String?,
    val reasignadoPor: String?,
    val reasignadoEn: String?,
    val pasajerosDetalle: String = "",
    val codigoVuelo: String = "",
    val horaVueloOriginal: String = "",
    val horaVueloActualizada: String = "",
    val vueloRetrasado: Boolean = false,
    val motivoRetrasoVuelo: String = ""
) {
    fun aModelo(): CambioServicio = CambioServicio(
        estado = enumSeguro(estado, EstadoServicio.PENDIENTE),
        asignadoA = asignadoA,
        acompananteId = acompananteId,
        respondidoPor = respondidoPor,
        respondidoEn = respondidoEn,
        motivoRechazo = motivoRechazo,
        inicioEn = inicioEn,
        terminoEn = terminoEn,
        inicioPor = inicioPor,
        ubicacionInicio = ubicacionInicio,
        ubicacionTermino = ubicacionTermino,
        latitudInicio = latitudInicio,
        longitudInicio = longitudInicio,
        precisionInicioMetros = precisionInicioMetros,
        distanciaInicioMetros = distanciaInicioMetros,
        latitudTermino = latitudTermino,
        longitudTermino = longitudTermino,
        precisionTerminoMetros = precisionTerminoMetros,
        ultimaLatitud = ultimaLatitud,
        ultimaLongitud = ultimaLongitud,
        ultimaPrecisionMetros = ultimaPrecisionMetros,
        ultimaUbicacionEn = ultimaUbicacionEn,
        observaciones = observaciones,
        puntaje = puntaje,
        calificadoPor = calificadoPor,
        calificadoEn = calificadoEn,
        reasignadoPor = reasignadoPor,
        reasignadoEn = reasignadoEn,
        pasajerosDetalle = decodificarPasajeros(pasajerosDetalle),
        codigoVuelo = codigoVuelo,
        horaVueloOriginal = horaVueloOriginal,
        horaVueloActualizada = horaVueloActualizada,
        vueloRetrasado = vueloRetrasado,
        motivoRetrasoVuelo = motivoRetrasoVuelo
    )

    companion object {
        fun desde(id: String, cambio: CambioServicio) = EstadoServicioEntity(
            id = id,
            estado = cambio.estado.name,
            asignadoA = cambio.asignadoA,
            acompananteId = cambio.acompananteId,
            respondidoPor = cambio.respondidoPor,
            respondidoEn = cambio.respondidoEn,
            motivoRechazo = cambio.motivoRechazo,
            inicioEn = cambio.inicioEn,
            terminoEn = cambio.terminoEn,
            inicioPor = cambio.inicioPor,
            ubicacionInicio = cambio.ubicacionInicio,
            ubicacionTermino = cambio.ubicacionTermino,
            latitudInicio = cambio.latitudInicio,
            longitudInicio = cambio.longitudInicio,
            precisionInicioMetros = cambio.precisionInicioMetros,
            distanciaInicioMetros = cambio.distanciaInicioMetros,
            latitudTermino = cambio.latitudTermino,
            longitudTermino = cambio.longitudTermino,
            precisionTerminoMetros = cambio.precisionTerminoMetros,
            ultimaLatitud = cambio.ultimaLatitud,
            ultimaLongitud = cambio.ultimaLongitud,
            ultimaPrecisionMetros = cambio.ultimaPrecisionMetros,
            ultimaUbicacionEn = cambio.ultimaUbicacionEn,
            observaciones = cambio.observaciones,
            puntaje = cambio.puntaje,
            calificadoPor = cambio.calificadoPor,
            calificadoEn = cambio.calificadoEn,
            reasignadoPor = cambio.reasignadoPor,
            reasignadoEn = cambio.reasignadoEn,
            pasajerosDetalle = codificarPasajeros(cambio.pasajerosDetalle),
            codigoVuelo = cambio.codigoVuelo,
            horaVueloOriginal = cambio.horaVueloOriginal,
            horaVueloActualizada = cambio.horaVueloActualizada,
            vueloRetrasado = cambio.vueloRetrasado,
            motivoRetrasoVuelo = cambio.motivoRetrasoVuelo
        )

        private fun codificarPasajeros(lista: List<PasajeroFicticio>): String =
            lista.joinToString(";;") { pasajero ->
                pasajero.nombre + "|" + pasajero.idiomas.joinToString(",") { it.name }
            }

        private fun decodificarPasajeros(texto: String): List<PasajeroFicticio> {
            if (texto.isBlank()) return emptyList()
            return texto.split(";;").mapNotNull { fila ->
                val partes = fila.split("|")
                val nombre = partes.getOrNull(0)?.trim().orEmpty()
                if (nombre.isBlank()) return@mapNotNull null
                val idiomas = partes.getOrNull(1)
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    ?.map { enumSeguro(it, Idioma.ESPANOL) }
                    ?.ifEmpty { listOf(Idioma.ESPANOL) }
                    ?: listOf(Idioma.ESPANOL)
                PasajeroFicticio(nombre, idiomas)
            }
        }
    }
}

@Entity(tableName = "perfiles")
data class PerfilEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val correo: String,
    val telefono: String,
    val zona: String,
    val idiomas: String
) {
    fun aModelo(): CambioPerfil {
        val idiomasModelo = idiomas.split(",")
            .filter { it.isNotBlank() }
            .map { enumSeguro(it, Idioma.ESPANOL) }
            .ifEmpty { listOf(Idioma.ESPANOL) }
        return CambioPerfil(
            nombre = nombre,
            correo = correo,
            telefono = telefono,
            zona = zona,
            idiomas = idiomasModelo
        )
    }

    companion object {
        fun desde(id: String, cambio: CambioPerfil) = PerfilEntity(
            id = id,
            nombre = cambio.nombre,
            correo = cambio.correo,
            telefono = cambio.telefono,
            zona = cambio.zona,
            idiomas = cambio.idiomas.joinToString(",") { it.name }
        )
    }
}

private inline fun <reified T : Enum<T>> enumSeguro(valor: String?, porDefecto: T): T =
    runCatching { enumValueOf<T>(valor.orEmpty()) }.getOrDefault(porDefecto)
