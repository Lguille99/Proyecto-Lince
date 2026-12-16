package cl.apiavengers.lince.datos

import cl.apiavengers.lince.modelo.*
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

class RepositorioLince(
    private val almacen: AlmacenEstado = AlmacenEstadoMemoria(),
    private val reloj: Clock = Clock.systemDefaultZone()
) {
    private var guardado = almacen.leer()
    private var usuarioActual: Usuario? = null

    private val hoy: LocalDate = LocalDate.now(reloj)
    private var baseServicios: List<Servicio> = DatosPrueba.servicios(hoy) + DatosPrueba.historial(hoy)
    private var baseUsuarios: List<Usuario> = DatosPrueba.usuarios

    fun iniciarSesion(cuenta: String, clave: String): Usuario {
        usuarioActual = null
        val usuario = DatosPrueba.usuarios.find { it.cuenta == cuenta.trim() }
        require(usuario != null && clave == DatosPrueba.CLAVE_DEMO) {
            "Usuario o contraseña incorrectos."
        }
        require(usuario.rol != Rol.PASAJERO) {
            "El acceso de pasajeros no está disponible en esta aplicación operativa."
        }
        usuarioActual = usuario
        return usuario
    }

    fun establecerDatos(servicios: List<Servicio>, usuarios: List<Usuario>) {
        baseServicios = servicios
        baseUsuarios = usuarios
        usuarioActual = usuarioActual?.let { actual ->
            usuarios.find { it.id == actual.id } ?: actual
        }
    }

    fun restaurarDatosDemo() {
        baseServicios = DatosPrueba.servicios(hoy) + DatosPrueba.historial(hoy)
        baseUsuarios = DatosPrueba.usuarios
        usuarioActual = usuarioActual?.let { actual ->
            baseUsuarios.find { it.id == actual.id } ?: actual
        }
    }

    fun cerrarSesion() {
        usuarioActual = null
    }

    fun actualizarSesion(usuario: Usuario) {
        usuarioActual = usuario
    }

    fun consultarServicios(): List<Servicio> {
        val usuario = exigirSesion()
        val activos = activos()
        return if (usuario.rol == Rol.COORDINADOR) activos
        else activos.filter { it.esDe(usuario.id) }
    }

    fun consultarHistorial(): List<Servicio> {
        val usuario = exigirSesion()
        val historial = historial()
        return if (usuario.rol == Rol.COORDINADOR) historial
        else historial.filter { it.esDe(usuario.id) }
    }

    fun consultarHistorialDe(usuarioId: String): List<Servicio> {
        exigirSesion()
        return historial().filter { it.esDe(usuarioId) }
    }

    fun consultarServiciosDe(usuarioId: String): List<Servicio> {
        exigirSesion()
        return activos().filter { it.esDe(usuarioId) }
    }

    fun consultarAgendaDelDia(): List<Servicio> {
        val usuario = exigirSesion()
        val deHoy = activos().filter { it.fecha == hoy.toString() }
        return if (usuario.rol == Rol.COORDINADOR) deHoy
        else deHoy.filter { it.esDe(usuario.id) }
    }

    fun resumenCoordinador(): ResumenCoordinador {
        val usuario = exigirSesion()
        require(usuario.rol == Rol.COORDINADOR) { "Resumen disponible solo para coordinadores." }
        val activos = activos()
        val historial = historial()
        val personas = usuarios()
        return ResumenCoordinador(
            serviciosActivos = activos.size,
            pendientes = activos.count { it.estado == EstadoServicio.PENDIENTE },
            confirmadas = activos.count { it.estado == EstadoServicio.CONFIRMADA },
            rechazadas = historial.count { it.estado == EstadoServicio.RECHAZADA },
            enEjecucion = activos.count { it.inicioEn != null && it.terminoEn == null },
            personasEquipo = personas.size,
            personasDisponibles = personas.count { it.disponibilidad == Disponibilidad.DISPONIBLE },
            historialTotal = historial.size
        )
    }

    fun consultarEquipo(): List<Usuario> {
        exigirSesion()
        return usuarios()
    }

    fun obtenerUsuarioPorId(id: String): Usuario {
        exigirSesion()
        return usuarios().find { it.id == id }
            ?: throw IllegalArgumentException("Persona no encontrada: $id")
    }

    fun obtenerServicioPorId(id: String): Servicio {
        exigirSesion()
        return todos().find { it.id == id }
            ?: throw IllegalArgumentException("Servicio no encontrado: $id")
    }

    fun confirmarServicio(servicioId: String) {
        val usuario = exigirSesion()
        val servicio = servicioInterno(servicioId)
        require(servicio.esTitular(usuario.id)) { "Solo el titular puede responder esta asignación." }
        require(servicio.estado == EstadoServicio.PENDIENTE) { "La asignación ya fue respondida." }
        persistir(
            servicio.copy(
                estado = EstadoServicio.CONFIRMADA,
                respondidoPor = usuario.id,
                respondidoEn = ahora(),
                motivoRechazo = null
            )
        )
    }

    fun rechazarServicio(servicioId: String, motivo: String) {
        val usuario = exigirSesion()
        val servicio = servicioInterno(servicioId)
        val limpio = motivo.trim()
        require(servicio.esTitular(usuario.id)) { "Solo el titular puede responder esta asignación." }
        require(servicio.estado == EstadoServicio.PENDIENTE) { "La asignación ya fue respondida." }
        require(limpio.length in 1..300) { "Indica un motivo de entre 1 y 300 caracteres." }
        persistir(
            servicio.copy(
                estado = EstadoServicio.RECHAZADA,
                respondidoPor = usuario.id,
                respondidoEn = ahora(),
                motivoRechazo = limpio
            )
        )
    }

    fun actualizarVuelo(
        servicioId: String,
        codigoVuelo: String,
        horaVueloOriginal: String,
        horaVueloActualizada: String,
        vueloRetrasado: Boolean,
        motivoRetrasoVuelo: String = ""
    ) {
        val usuario = exigirSesion()
        val servicio = servicioInterno(servicioId)
        require(usuario.rol == Rol.COORDINADOR || servicio.esTitular(usuario.id)) {
            "Solo el titular o coordinación actualizan el vuelo."
        }
        require(servicio.esServicioAeropuerto) { "El servicio no está asociado a un vuelo." }
        val codigo = codigoVuelo.trim().uppercase()
        val original = horaVueloOriginal.trim()
        val actualizada = horaVueloActualizada.trim()
        val motivo = motivoRetrasoVuelo.trim()
        require(codigo.length in 2..12 && codigo.all { it.isLetterOrDigit() || it == '-' }) {
            "Indica un código de vuelo válido."
        }
        require(HORA_VUELO.matches(original) && HORA_VUELO.matches(actualizada)) {
            "Las horas de vuelo deben tener formato HH:mm."
        }
        if (vueloRetrasado) {
            require(motivo.length in 3..200) { "Indica el motivo del retraso (3 a 200 caracteres)." }
        }
        val nuevoEstado = if (
            servicio.estado == EstadoServicio.PENDIENTE || servicio.estado == EstadoServicio.CONFIRMADA
        ) EstadoServicio.MODIFICADA else servicio.estado
        persistir(
            servicio.copy(
                estado = nuevoEstado,
                codigoVuelo = codigo,
                horaVueloOriginal = original,
                horaVueloActualizada = actualizada,
                vueloRetrasado = vueloRetrasado,
                motivoRetrasoVuelo = if (vueloRetrasado) motivo else ""
            )
        )
    }

    fun registrarCheckIn(
        servicioId: String,
        ubicacion: String,
        observaciones: String = "",
        posicion: Ubicacion? = null
    ): ResultadoCheckIn {
        val usuario = exigirSesion()
        require(usuario.rol != Rol.COORDINADOR) { "Solo el personal asignado registra la ejecución." }
        val servicio = servicioInterno(servicioId)
        require(servicio.esTitular(usuario.id)) { "Solo el titular registra la ejecución." }
        require(servicio.estado == EstadoServicio.CONFIRMADA || servicio.estado == EstadoServicio.MODIFICADA) {
            "El servicio debe estar confirmado."
        }
        require(servicio.inicioEn == null) { "El servicio ya tiene un check-in registrado." }
        val lugar = ubicacion.trim()
        require(lugar.isNotEmpty()) { "Indica la ubicación donde comienza el servicio." }
        val ahora = LocalDateTime.now(reloj).withNano(0)
        val limite = servicio.inicioProgramado.minusMinutes(15)
        require(!ahora.isAfter(limite)) {
            "El check-in debe registrarse al menos 15 minutos antes de la hora asignada."
        }
        val motivos = mutableSetOf<MotivoRevision>()
        val evaluacion: EvaluacionGeocerca? = if (posicion == null) {
            motivos += MotivoRevision.GPS_NO_DISPONIBLE
            null
        } else {
            require(posicion.valida) { "La ubicación GPS recibida no es válida." }
            require(servicio.tieneGeocerca) { "La geocerca del hotel de recogida no está configurada." }
            val resultado = evaluarLlegada(servicio, posicion, ahora)
                ?: throw IllegalArgumentException("La geocerca del hotel de recogida no está configurada.")
            if (posicion.ubicacionSimulada) motivos += MotivoRevision.UBICACION_SIMULADA
            val precision = posicion.precisionMetros
            val precisionSaneada = precision?.let {
                if (it.isNaN() || it.isInfinite() || it < 0.0) 0.0 else it
            }
            if (precisionSaneada != null && precisionSaneada > 50.0) {
                motivos += MotivoRevision.GPS_BAJA_PRECISION
            } else {
                require(resultado.dentro) {
                    "Check-in fuera de la geocerca: estás a ${resultado.distanciaMetros.toInt()} m " +
                        "y el radio permitido es de ${resultado.radioMetros} m."
                }
            }
            resultado
        }
        persistir(
            servicio.copy(
                inicioEn = ahora.toString(),
                inicioPor = usuario.id,
                ubicacionInicio = lugar,
                latitudInicio = posicion?.latitud,
                longitudInicio = posicion?.longitud,
                precisionInicioMetros = posicion?.precisionMetros,
                distanciaInicioMetros = evaluacion?.distanciaMetros,
                ultimaLatitud = posicion?.latitud,
                ultimaLongitud = posicion?.longitud,
                ultimaPrecisionMetros = posicion?.precisionMetros,
                ultimaUbicacionEn = posicion?.let { ahora.toString() },
                observaciones = observaciones.trim().take(500)
            )
        )
        return ResultadoCheckIn(servicioId, evaluacion, motivos)
    }

    fun registrarCheckOut(
        servicioId: String,
        observaciones: String = "",
        posicion: Ubicacion? = null,
        ubicacionTermino: String = ""
    ) {
        val usuario = exigirSesion()
        require(usuario.rol != Rol.COORDINADOR) { "Solo el personal asignado registra la ejecución." }
        val servicio = servicioInterno(servicioId)
        require(servicio.esTitular(usuario.id)) { "Solo el titular registra la ejecución." }
        require(servicio.estado == EstadoServicio.CONFIRMADA || servicio.estado == EstadoServicio.MODIFICADA) {
            "El servicio debe estar confirmado."
        }
        require(servicio.inicioEn != null) { "Primero debes registrar el inicio." }
        require(servicio.terminoEn == null) { "El servicio ya tiene un check-out registrado." }
        val ahora = LocalDateTime.now(reloj).withNano(0)
        val inicio = parsear(servicio.inicioEn) ?: ahora
        require(!ahora.isBefore(inicio)) { "El término no puede ser anterior al inicio." }
        posicion?.let { require(it.valida) { "La ubicación GPS recibida no es válida." } }
        val lugarTermino = ubicacionTermino.trim().ifBlank { servicio.destino }
        persistir(
            servicio.copy(
                estado = EstadoServicio.FINALIZADA,
                terminoEn = ahora.toString(),
                ubicacionTermino = lugarTermino,
                latitudTermino = posicion?.latitud,
                longitudTermino = posicion?.longitud,
                precisionTerminoMetros = posicion?.precisionMetros,
                ultimaLatitud = posicion?.latitud ?: servicio.ultimaLatitud,
                ultimaLongitud = posicion?.longitud ?: servicio.ultimaLongitud,
                ultimaPrecisionMetros = posicion?.precisionMetros ?: servicio.ultimaPrecisionMetros,
                ultimaUbicacionEn = posicion?.let { ahora.toString() } ?: servicio.ultimaUbicacionEn,
                observaciones = if (observaciones.isBlank()) servicio.observaciones else observaciones.trim().take(500)
            )
        )
    }

    fun reportarUbicacion(servicioId: String, posicion: Ubicacion) {
        val usuario = exigirSesion()
        require(usuario.rol != Rol.COORDINADOR) { "Solo el personal asignado reporta su ubicación." }
        require(posicion.valida) { "La ubicación GPS recibida no es válida." }
        val servicio = servicioInterno(servicioId)
        require(servicio.esTitular(usuario.id)) { "Solo el titular reporta su ubicación." }
        require(servicio.estado == EstadoServicio.CONFIRMADA || servicio.estado == EstadoServicio.MODIFICADA) {
            "El servicio debe estar confirmado."
        }
        require(servicio.inicioEn != null && servicio.terminoEn == null) {
            "Solo se reporta la ubicación durante un servicio activo."
        }
        val ahora = LocalDateTime.now(reloj).withNano(0)
        persistir(
            servicio.copy(
                ultimaLatitud = posicion.latitud,
                ultimaLongitud = posicion.longitud,
                ultimaPrecisionMetros = posicion.precisionMetros,
                ultimaUbicacionEn = ahora.toString()
            )
        )
    }

    fun calificarServicio(servicioId: String, puntaje: Int) {
        val usuario = exigirSesion()
        require(usuario.rol == Rol.COORDINADOR) { "Solo coordinación califica los servicios." }
        val servicio = servicioInterno(servicioId)
        require(servicio.estado == EstadoServicio.COMPLETADA || servicio.estado == EstadoServicio.FINALIZADA) {
            "Solo se califican servicios completados."
        }
        require(puntaje in 1..5) { "La calificación debe estar entre 1 y 5." }
        persistir(
            servicio.copy(
                puntaje = puntaje,
                calificadoPor = usuario.id,
                calificadoEn = ahora()
            )
        )
    }

    fun reasignarServicio(servicioId: String, nuevoUsuarioId: String) {
        val usuario = exigirSesion()
        require(usuario.rol == Rol.COORDINADOR) { "Solo coordinación reasigna servicios." }
        val servicio = servicioInterno(servicioId)
        val actual = usuarios().find { it.id == servicio.asignadoA }
            ?: throw IllegalArgumentException("Titular actual no encontrado.")
        val candidato = usuarios().find { it.id == nuevoUsuarioId }
            ?: throw IllegalArgumentException("La persona seleccionada no existe.")
        require(candidato.id != servicio.asignadoA && candidato.id != servicio.acompananteId) {
            "La persona ya está asignada a este servicio."
        }
        require(candidato.rol == actual.rol) { "El reemplazo debe tener el mismo rol que el titular." }
        require(servicio.idiomaRequerido in candidato.idiomas) {
            "La persona no maneja el idioma requerido (${servicio.idiomaRequerido.etiqueta})."
        }
        persistir(
            servicio.copy(
                asignadoA = candidato.id,
                estado = EstadoServicio.PENDIENTE,
                respondidoPor = null,
                respondidoEn = null,
                motivoRechazo = null,
                inicioEn = null,
                terminoEn = null,
                inicioPor = null,
                ubicacionInicio = null,
                ubicacionTermino = null,
                latitudInicio = null,
                longitudInicio = null,
                precisionInicioMetros = null,
                distanciaInicioMetros = null,
                latitudTermino = null,
                longitudTermino = null,
                precisionTerminoMetros = null,
                ultimaLatitud = null,
                ultimaLongitud = null,
                ultimaPrecisionMetros = null,
                ultimaUbicacionEn = null,
                observaciones = "",
                puntaje = null,
                calificadoPor = null,
                calificadoEn = null,
                reasignadoPor = usuario.id,
                reasignadoEn = ahora()
            )
        )
    }

    fun candidatosReasignacion(servicioId: String): List<Usuario> {
        exigirSesion()
        val servicio = servicioInterno(servicioId)
        val actual = usuarios().find { it.id == servicio.asignadoA } ?: return emptyList()
        return usuarios().filter {
            it.rol == actual.rol &&
                it.id != servicio.asignadoA &&
                it.id != servicio.acompananteId &&
                servicio.idiomaRequerido in it.idiomas
        }
    }

    fun actualizarPerfil(
        nombre: String,
        correo: String,
        telefono: String,
        zona: String,
        idiomas: List<Idioma>
    ): Usuario {
        val usuario = exigirSesion()
        val nombreLimpio = nombre.trim()
        val correoLimpio = correo.trim()
        val telefonoLimpio = telefono.trim()
        val zonaLimpia = zona.trim()
        require(nombreLimpio.length in 2..60) { "El nombre debe tener entre 2 y 60 caracteres." }
        require(correoLimpio.contains("@") && correoLimpio.substringAfter("@").contains(".")) {
            "Ingresa un correo válido."
        }
        require(telefonoLimpio.length >= 8) { "Ingresa un teléfono válido." }
        require(zonaLimpia.isNotEmpty()) { "Indica tu zona de trabajo." }
        require(idiomas.isNotEmpty()) { "Selecciona al menos un idioma." }
        val cambio = CambioPerfil(nombreLimpio, correoLimpio, telefonoLimpio, zonaLimpia, idiomas)
        guardado = guardado.copy(perfiles = guardado.perfiles + (usuario.id to cambio))
        almacen.guardar(guardado)
        val actualizado = usuario.copy(
            nombre = nombreLimpio,
            correo = correoLimpio,
            telefono = telefonoLimpio,
            zona = zonaLimpia,
            idiomas = idiomas
        )
        usuarioActual = actualizado
        return actualizado
    }

    fun totalGanado(usuarioId: String): Int = todos()
        .filter {
            it.esDe(usuarioId) &&
                (it.estado == EstadoServicio.CONFIRMADA ||
                    it.estado == EstadoServicio.COMPLETADA ||
                    it.estado == EstadoServicio.MODIFICADA ||
                    it.estado == EstadoServicio.FINALIZADA)
        }
        .sumOf { it.tarifa }

    fun promedioCalificacion(usuarioId: String): Double? {
        val puntajes = todos().filter { it.esDe(usuarioId) }.mapNotNull { it.puntaje }
        if (puntajes.isEmpty()) return null
        return puntajes.average()
    }

    fun serviciosDelDiaPara(usuarioId: String): List<Servicio> = activos()
        .filter { it.fecha == hoy.toString() && it.esDe(usuarioId) }

    private fun activos(): List<Servicio> = todos().filter {
        it.estado == EstadoServicio.PENDIENTE ||
            it.estado == EstadoServicio.CONFIRMADA ||
            it.estado == EstadoServicio.MODIFICADA
    }

    private fun historial(): List<Servicio> = todos().filter {
        it.estado == EstadoServicio.COMPLETADA ||
            it.estado == EstadoServicio.RECHAZADA ||
            it.estado == EstadoServicio.FINALIZADA
    }

    private fun todos(): List<Servicio> = baseServicios.map(::aplicarCambios)

    private fun aplicarCambios(servicio: Servicio): Servicio {
        val cambio = guardado.servicios[servicio.id] ?: return servicio
        return servicio.copy(
            estado = cambio.estado,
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
            pasajerosDetalle = cambio.pasajerosDetalle.ifEmpty { servicio.pasajerosDetalle },
            codigoVuelo = cambio.codigoVuelo.ifBlank { servicio.codigoVuelo },
            horaVueloOriginal = cambio.horaVueloOriginal.ifBlank { servicio.horaVueloOriginal },
            horaVueloActualizada = cambio.horaVueloActualizada.ifBlank { servicio.horaVueloActualizada },
            vueloRetrasado = cambio.vueloRetrasado || servicio.vueloRetrasado,
            motivoRetrasoVuelo = cambio.motivoRetrasoVuelo.ifBlank { servicio.motivoRetrasoVuelo }
        )
    }

    private fun usuarios(): List<Usuario> = baseUsuarios.map { usuario ->
        val cambio = guardado.perfiles[usuario.id] ?: return@map usuario
        usuario.copy(
            nombre = cambio.nombre,
            correo = cambio.correo,
            telefono = cambio.telefono,
            zona = cambio.zona,
            idiomas = cambio.idiomas
        )
    }

    private fun servicioInterno(id: String): Servicio = todos().find { it.id == id }
        ?: throw IllegalArgumentException("Servicio no encontrado: $id")

    private fun persistir(servicio: Servicio) {
        val cambio = CambioServicio(
            estado = servicio.estado,
            asignadoA = servicio.asignadoA,
            acompananteId = servicio.acompananteId,
            respondidoPor = servicio.respondidoPor,
            respondidoEn = servicio.respondidoEn,
            motivoRechazo = servicio.motivoRechazo,
            inicioEn = servicio.inicioEn,
            terminoEn = servicio.terminoEn,
            inicioPor = servicio.inicioPor,
            ubicacionInicio = servicio.ubicacionInicio,
            ubicacionTermino = servicio.ubicacionTermino,
            latitudInicio = servicio.latitudInicio,
            longitudInicio = servicio.longitudInicio,
            precisionInicioMetros = servicio.precisionInicioMetros,
            distanciaInicioMetros = servicio.distanciaInicioMetros,
            latitudTermino = servicio.latitudTermino,
            longitudTermino = servicio.longitudTermino,
            precisionTerminoMetros = servicio.precisionTerminoMetros,
            ultimaLatitud = servicio.ultimaLatitud,
            ultimaLongitud = servicio.ultimaLongitud,
            ultimaPrecisionMetros = servicio.ultimaPrecisionMetros,
            ultimaUbicacionEn = servicio.ultimaUbicacionEn,
            observaciones = servicio.observaciones,
            puntaje = servicio.puntaje,
            calificadoPor = servicio.calificadoPor,
            calificadoEn = servicio.calificadoEn,
            reasignadoPor = servicio.reasignadoPor,
            reasignadoEn = servicio.reasignadoEn,
            pasajerosDetalle = servicio.pasajerosDetalle,
            codigoVuelo = servicio.codigoVuelo,
            horaVueloOriginal = servicio.horaVueloOriginal,
            horaVueloActualizada = servicio.horaVueloActualizada,
            vueloRetrasado = servicio.vueloRetrasado,
            motivoRetrasoVuelo = servicio.motivoRetrasoVuelo
        )
        guardado = guardado.copy(servicios = guardado.servicios + (servicio.id to cambio))
        almacen.guardar(guardado)
    }

    private fun exigirSesion(): Usuario = usuarioActual
        ?: throw IllegalStateException("Debes iniciar sesión.")

    private fun ahora(): String = LocalDateTime.now(reloj).withNano(0).toString()

    private fun parsear(texto: String?): LocalDateTime? = try {
        texto?.let { LocalDateTime.parse(it) }
    } catch (_: DateTimeParseException) {
        null
    }

    private companion object {
        val HORA_VUELO = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    }
}
