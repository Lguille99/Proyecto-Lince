package cl.apiavengers.lince.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.apiavengers.lince.datos.ArchivoEstado
import cl.apiavengers.lince.datos.MonitorConexion
import cl.apiavengers.lince.datos.RepositorioLince
import cl.apiavengers.lince.datos.local.AlmacenEstadoRoom
import cl.apiavengers.lince.datos.local.ColaSincronizacion
import cl.apiavengers.lince.datos.local.LinceDatabase
import cl.apiavengers.lince.datos.local.OperacionPendiente
import cl.apiavengers.lince.datos.local.RepositorioRegistros
import cl.apiavengers.lince.datos.local.TipoOperacionSync
import cl.apiavengers.lince.datos.backend.BackendRed
import cl.apiavengers.lince.datos.backend.LoginRequestBackend
import cl.apiavengers.lince.datos.backend.ResolverRevisionRequestBackend
import cl.apiavengers.lince.datos.backend.SincronizadorBackend
import cl.apiavengers.lince.datos.backend.TokenAlmacen
import cl.apiavengers.lince.datos.preferencias.Preferencias
import cl.apiavengers.lince.datos.southbound.ProveedorDatosApi
import cl.apiavengers.lince.datos.southbound.ProveedorDatosApiSouthbound
import cl.apiavengers.lince.modelo.BitacoraServicio
import cl.apiavengers.lince.modelo.CategoriaBitacora
import cl.apiavengers.lince.modelo.CorreoAviso
import cl.apiavengers.lince.modelo.DatosCorreo
import cl.apiavengers.lince.modelo.EstadoBitacora
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Idioma
import cl.apiavengers.lince.modelo.LlegadaEnRevisionUi
import cl.apiavengers.lince.modelo.LinceUiState
import cl.apiavengers.lince.modelo.MotivoRevision
import cl.apiavengers.lince.modelo.RegistroOperativo
import cl.apiavengers.lince.modelo.ResultadoCheckIn
import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.modelo.Servicio
import cl.apiavengers.lince.modelo.TipoRegistro
import cl.apiavengers.lince.modelo.Ubicacion
import cl.apiavengers.lince.modelo.Usuario
import cl.apiavengers.lince.ui.idioma.PreferenciaIdioma
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LinceViewModel(
    application: Application,
    private val monitorConexion: MonitorConexion = MonitorConexion(application),
    private val preferencias: cl.apiavengers.lince.datos.preferencias.PreferenciasDataStore = Preferencias.obtener(application),
    private val cola: ColaSincronizacion = ColaSincronizacion(LinceDatabase.obtener(application).operacionPendienteDao()),
    private val repositorioProvider: () -> RepositorioLince = {
        RepositorioLince(
            AlmacenEstadoRoom(
                LinceDatabase.obtener(application).estadoDao(),
                ArchivoEstado(application)
            )
        )
    },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val proveedorApi: ProveedorDatosApi? = null,
    private val registrosProvider: (() -> RepositorioRegistros)? = null
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application,
        MonitorConexion(application),
        Preferencias.obtener(application),
        ColaSincronizacion(LinceDatabase.obtener(application).operacionPendienteDao()),
        {
            RepositorioLince(
                AlmacenEstadoRoom(
                    LinceDatabase.obtener(application).estadoDao(),
                    ArchivoEstado(application)
                )
            )
        },
        Dispatchers.IO,
        ProveedorDatosApiSouthbound(application),
        { RepositorioRegistros(LinceDatabase.obtener(application).registroOperativoDao()) }
    )

    private val _uiState = MutableStateFlow(LinceUiState())
    val uiState = _uiState.asStateFlow()

    private val prefs = preferencias
    private var repositorioLocal: RepositorioLince? = null
    private var sesion = 0
    private var servicioIdConRevision: String? = null

    private val t get() = PreferenciaIdioma.actuales()

    init {
        viewModelScope.launch {
            prefs.ultimaSincronizacion.collect { valor ->
                if (valor != null) _uiState.update { it.copy(ultimaSincronizacion = valor) }
            }
        }
        viewModelScope.launch {
            monitorConexion.conectado.collect { conectado ->
                _uiState.update { it.copy(conectado = conectado) }
                if (conectado) sincronizarPendientes()
            }
        }
        viewModelScope.launch {
            ColaSincronizacion.pendientes.collect { pendientes ->
                _uiState.update { it.copy(pendientesSincronizar = pendientes) }
            }
        }
        viewModelScope.launch {
            val pares = withContext(ioDispatcher) { prefs.listarLlegadasPendientes() }
            val llegadas = pares.map { pair ->
                val motivo = when (pair.second) {
                    "UBICACION_SIMULADA" -> MotivoRevision.UBICACION_SIMULADA
                    "GPS_NO_DISPONIBLE" -> MotivoRevision.GPS_NO_DISPONIBLE
                    "GPS_BAJA_PRECISION" -> MotivoRevision.GPS_BAJA_PRECISION
                    else -> MotivoRevision.GPS_BAJA_PRECISION
                }
                LlegadaEnRevisionUi(servicioId = pair.first, nombreServicio = pair.first, motivo = motivo)
            }
            _uiState.update { it.copy(llegadasEnRevision = llegadas, checkInsConRevision = llegadas.size) }
        }
    }

    fun iniciarSesion(cuenta: String, clave: String) {
        if (_uiState.value.cargando) return
        repositorioLocal?.cerrarSesion()
        val base = _uiState.value
        _uiState.value = LinceUiState(
            cargando = true,
            conectado = base.conectado,
            pendientesSincronizar = base.pendientesSincronizar,
            ultimaSincronizacion = base.ultimaSincronizacion,
            sincronizando = base.sincronizando
        )
        val token = ++sesion
        TokenAlmacen.limpiar()

        viewModelScope.launch {
            var errorLocal: String? = null
            val estadoIniciado = try {
                val repositorio = obtenerRepositorio()
                val perfil = withContext(ioDispatcher) {
                    repositorio.iniciarSesion(cuenta, clave)
                }
                val emailBackend = emailBackendPara(perfil.cuenta)
                withContext(ioDispatcher) {
                    preferencias.fijarUsuarioId(perfil.id)
                    if (emailBackend == null) preferencias.limpiarSesion() else preferencias.fijarToken(null)
                }
                val estadoConUsuario = withContext(ioDispatcher) {
                    estadoLocal(repositorio, perfil)
                }
                _uiState.value = estadoConUsuario

                // Autenticar contra backend solo para cuentas demo con identidad remota conocida.
                // No bloquea login local; si falla/no existe mapeo, no se reutiliza JWT anterior.
                if (emailBackend != null) {
                    viewModelScope.launch {
                        try {
                            val response = withContext(ioDispatcher) {
                                BackendRed.api().login(LoginRequestBackend(email = emailBackend, password = clave))
                            }
                            if (token != sesion) return@launch
                            val jwt = response.body()?.token?.takeIf { response.isSuccessful && it.isNotBlank() }
                            if (jwt != null) {
                                TokenAlmacen.token = jwt
                                withContext(ioDispatcher) {
                                    preferencias.fijarToken(jwt)
                                    preferencias.fijarUsuarioId(perfil.id)
                                }
                                if (_uiState.value.conectado) sincronizarPendientes()
                            } else {
                                TokenAlmacen.limpiar()
                                withContext(ioDispatcher) { preferencias.limpiarSesion(); preferencias.fijarUsuarioId(perfil.id) }
                            }
                        } catch (_: Exception) {
                            if (token == sesion) {
                                TokenAlmacen.limpiar()
                                withContext(ioDispatcher) { preferencias.limpiarSesion(); preferencias.fijarUsuarioId(perfil.id) }
                            }
                        }
                    }
                }

                val datosApi = proveedorApi?.let { proveedor ->
                    withContext(ioDispatcher) {
                        runCatching { proveedor.cargar(perfil) }.getOrNull()
                    }
                }
                if (datosApi != null) {
                    withContext(ioDispatcher) {
                        repositorio.establecerDatos(datosApi.servicios + datosApi.historial, datosApi.equipo)
                        repositorio.actualizarSesion(datosApi.usuario)
                    }
                    withContext(ioDispatcher) { estadoLocal(repositorio, datosApi.usuario) }
                } else {
                    withContext(ioDispatcher) {
                        if (proveedorApi != null) {
                            repositorio.restaurarDatosDemo()
                            repositorio.actualizarSesion(perfil)
                        }
                    }
                    withContext(ioDispatcher) {
                        estadoLocal(
                            repositorio,
                            perfil,
                            mensaje = if (proveedorApi != null) t.msgApiUnavailable else null,
                            esError = proveedorApi != null
                        )
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: Exception) {
                errorLocal = PreferenciaIdioma.traducir(problema.message) ?: t.msgIncorrectCredentials
            }

            if (token != sesion) return@launch
            if (errorLocal != null) {
                _uiState.value = LinceUiState(
                    cargando = false,
                    conectado = base.conectado,
                    pendientesSincronizar = base.pendientesSincronizar,
                    ultimaSincronizacion = base.ultimaSincronizacion,
                    error = errorLocal
                )
            }
        }
    }

    fun cerrarSesion() {
        sesion++
        TokenAlmacen.limpiar()
        viewModelScope.launch {
            withContext(ioDispatcher) { preferencias.limpiarSesion() }
        }
        repositorioLocal?.cerrarSesion()
        val base = _uiState.value
        _uiState.value = LinceUiState(
            conectado = base.conectado,
            pendientesSincronizar = base.pendientesSincronizar,
            ultimaSincronizacion = base.ultimaSincronizacion,
            sincronizando = base.sincronizando
        )
    }

    fun esCoordinador(): Boolean = _uiState.value.usuario?.rol == Rol.COORDINADOR

    fun esTransportista(): Boolean = _uiState.value.usuario?.rol == Rol.TRANSPORTISTA

    fun esGuia(): Boolean = _uiState.value.usuario?.rol == Rol.GUIA

    fun esTitular(servicio: Servicio): Boolean =
        _uiState.value.usuario?.let { servicio.esTitular(it.id) } == true

    fun sincronizar() {
        if (_uiState.value.cargando || _uiState.value.sincronizando) return
        if (!_uiState.value.conectado) {
            _uiState.update { it.copy(mensaje = t.msgSyncFailed, esError = true) }
            return
        }
        sincronizarPendientes(mostrarMensaje = true)
    }

    fun confirmar(servicioId: String) {
        accionLocal(
            exito = t.msgAssignmentConfirmed,
            operacion = OperacionPendiente(
                TipoOperacionSync.CONFIRMAR,
                servicioId,
                "Confirmar asignación $servicioId"
            )
        ) { repositorio, usuario ->
            repositorio.confirmarServicio(servicioId)
            usuario
        }
    }

    fun rechazar(servicioId: String, motivo: String) {
        accionLocal(
            exito = t.msgAssignmentRejected,
            operacion = OperacionPendiente(
                TipoOperacionSync.RECHAZAR,
                servicioId,
                "Rechazar $servicioId · $motivo"
            )
        ) { repositorio, usuario ->
            repositorio.rechazarServicio(servicioId, motivo)
            usuario
        }
    }

fun registrarCheckIn(
        servicioId: String,
        ubicacion: String,
        observaciones: String = "",
        posicion: Ubicacion? = null
    ) {
        var resultado: ResultadoCheckIn? = null
        val eventoClienteId = UUID.randomUUID().toString()
        val capturadoEn = Instant.now().atZone(ZoneId.of("UTC")).format(DateTimeFormatter.ISO_INSTANT)
        val exitoBase = t.msgCheckinRegistered
        accionLocal(
            exito = exitoBase,
            operacion = OperacionPendiente(
                TipoOperacionSync.CHECK_IN,
                servicioId,
                detalle = JSONObject().put("lat", posicion?.latitud ?: 0)
                    .put("lng", posicion?.longitud ?: 0)
                    .put("precisionM", posicion?.precisionMetros ?: 0)
                    .put("eventoClienteId", eventoClienteId)
                    .put("capturadoEn", capturadoEn)
                    .put("origenOffline", false).toString()
            ),
            mensajeExito = {
                val res = resultado
                if (res != null && res.requiereRevision) {
                    when {
                        res.motivosRevision.contains(MotivoRevision.UBICACION_SIMULADA) ->
                            t.msgCheckinSimulated
                        res.motivosRevision.contains(MotivoRevision.GPS_NO_DISPONIBLE) ->
                            t.msgCheckinNoGPS
                        res.motivosRevision.contains(MotivoRevision.GPS_BAJA_PRECISION) ->
                            t.msgCheckinWeakGPS
                        else -> exitoBase
                    }
                } else {
                    exitoBase
                }
            }
        ) { repositorio, usuario ->
            resultado = repositorio.registrarCheckIn(servicioId, ubicacion, observaciones, posicion)
            val nuevoMotivo: MotivoRevision
            when {
                resultado?.motivosRevision?.contains(MotivoRevision.UBICACION_SIMULADA) == true -> nuevoMotivo = MotivoRevision.UBICACION_SIMULADA
                resultado?.motivosRevision?.contains(MotivoRevision.GPS_NO_DISPONIBLE) == true -> nuevoMotivo = MotivoRevision.GPS_NO_DISPONIBLE
                resultado?.motivosRevision?.contains(MotivoRevision.GPS_BAJA_PRECISION) == true -> nuevoMotivo = MotivoRevision.GPS_BAJA_PRECISION
                else -> throw IllegalArgumentException("Motivo de revision desconocido")
            }
            preferencias.registrarLlegadaConRevision(servicioId, nuevoMotivo.toString())
            val ultimasLlegadas = _uiState.value.llegadasEnRevision +
                LlegadaEnRevisionUi(servicioId = servicioId, nombreServicio = servicioId, motivo = nuevoMotivo)
            _uiState.value = _uiState.value.copy(
                checkInsConRevision = _uiState.value.checkInsConRevision +
                    (if (resultado?.requiereRevision == true) 1 else 0),
                llegadasEnRevision = ultimasLlegadas
            )
            if (resultado?.requiereRevision == true) {
                servicioIdConRevision = servicioId
            }
            usuario
        }
    }

    fun registrarCheckOut(
        servicioId: String,
        observaciones: String = "",
        posicion: Ubicacion? = null,
        ubicacionTermino: String = ""
    ) {
        accionLocal(
            exito = t.msgServiceFinished,
            operacion = OperacionPendiente(
                TipoOperacionSync.CHECK_OUT,
                servicioId,
                "Check-out $servicioId · $ubicacionTermino"
            )
        ) { repositorio, usuario ->
            repositorio.registrarCheckOut(servicioId, observaciones, posicion, ubicacionTermino)
            usuario
        }
    }

    fun reportarUbicacion(servicioId: String, posicion: Ubicacion) {
        accionLocal(
            exito = t.msgLocationReported,
            operacion = OperacionPendiente(
                TipoOperacionSync.REPORTAR_UBICACION,
                servicioId,
                "Ubicación $servicioId · ${posicion.latitud}, ${posicion.longitud}"
            )
        ) { repositorio, usuario ->
            repositorio.reportarUbicacion(servicioId, posicion)
            usuario
        }
    }

    fun calificar(servicioId: String, puntaje: Int) {
        accionLocal(
            exito = t.msgRatingSaved,
            operacion = OperacionPendiente(
                TipoOperacionSync.CALIFICAR,
                servicioId,
                "Calificar $servicioId · $puntaje/5"
            )
        ) { repositorio, usuario ->
            repositorio.calificarServicio(servicioId, puntaje)
            usuario
        }
    }

    fun reasignar(servicioId: String, nuevoUsuarioId: String) {
        accionLocal(
            exito = t.msgServiceReassigned,
            operacion = OperacionPendiente(
                TipoOperacionSync.REASIGNAR,
                servicioId,
                "Reasignar $servicioId a $nuevoUsuarioId"
            )
        ) { repositorio, usuario ->
            repositorio.reasignarServicio(servicioId, nuevoUsuarioId)
            usuario
        }
    }

    fun guardarPerfil(
        nombre: String,
        correo: String,
        telefono: String,
        zona: String,
        idiomas: List<Idioma>
    ) {
        accionLocal(
            exito = t.msgProfileUpdated,
            operacion = OperacionPendiente(
                TipoOperacionSync.PERFIL,
                null,
                "Perfil · $nombre · $correo"
            )
        ) { repositorio, _ ->
            repositorio.actualizarPerfil(nombre, correo, telefono, zona, idiomas)
        }
    }

    fun limpiarMensaje() {
        _uiState.update { it.copy(mensaje = null) }
    }

    fun obtenerPersona(id: String): Usuario? = _uiState.value.equipo.find { it.id == id }

    fun obtenerServicio(id: String): Servicio? =
        (_uiState.value.servicios + _uiState.value.historial).find { it.id == id }

    fun serviciosDe(usuarioId: String): List<Servicio> =
        _uiState.value.servicios.filter { it.esDe(usuarioId) }

    fun serviciosDeHoy(): List<Servicio> =
        _uiState.value.servicios.filter { it.fecha == LocalDate.now().toString() }

    fun candidatosReasignacion(servicioId: String): List<Usuario> {
        val servicio = obtenerServicio(servicioId) ?: return emptyList()
        val actual = _uiState.value.equipo.find { it.id == servicio.asignadoA } ?: return emptyList()
        return _uiState.value.equipo.filter {
            it.rol == actual.rol &&
                it.id != servicio.asignadoA &&
                it.id != servicio.acompananteId &&
                servicio.idiomaRequerido in it.idiomas
        }
    }

    fun totalGanado(usuarioId: String): Int = (_uiState.value.servicios + _uiState.value.historial)
        .filter {
            it.esDe(usuarioId) &&
                (it.estado == EstadoServicio.CONFIRMADA ||
                    it.estado == EstadoServicio.COMPLETADA ||
                    it.estado == EstadoServicio.MODIFICADA ||
                    it.estado == EstadoServicio.FINALIZADA)
        }
        .sumOf { it.tarifa }

    fun promedioCalificacion(usuarioId: String): Double? {
        val puntajes = (_uiState.value.servicios + _uiState.value.historial)
            .filter { it.esDe(usuarioId) }
            .mapNotNull { it.puntaje }
        if (puntajes.isNotEmpty()) return puntajes.average()
        return _uiState.value.equipo.find { it.id == usuarioId }?.evaluacion
    }

    fun puedeResponder(servicio: Servicio): Boolean =
        esTitular(servicio) && servicio.estado == EstadoServicio.PENDIENTE

    fun puedeIniciar(servicio: Servicio): Boolean =
        esTitular(servicio) &&
            (servicio.estado == EstadoServicio.CONFIRMADA || servicio.estado == EstadoServicio.MODIFICADA) &&
            servicio.inicioEn == null &&
            !esCoordinador()

    fun esHoy(servicio: Servicio): Boolean = servicio.fecha == LocalDate.now().toString()

    fun registrosDe(servicioId: String): List<RegistroOperativo> =
        _uiState.value.registros.filter { it.servicioId == servicioId }

    fun bitacoras(): List<RegistroOperativo> =
        _uiState.value.registros.filter { it.tipo == TipoRegistro.BITACORA }

    fun datosCorreo(servicioId: String): DatosCorreo? {
        val servicio = obtenerServicio(servicioId) ?: return null
        return CorreoAviso.generar(servicio, registrosDe(servicioId))
    }

    fun registrarBitacora(
        servicioId: String,
        categoria: CategoriaBitacora,
        descripcion: String,
        evidencia: String? = null
    ) {
        val usuario = _uiState.value.usuario ?: return
        val provider = registrosProvider ?: return
        val bitacora = try {
            BitacoraServicio(servicioId, categoria, descripcion, evidencia)
        } catch (problema: Exception) {
            _uiState.update {
                it.copy(
                    mensaje = PreferenciaIdioma.traducir(problema.message) ?: t.msgOperationFailed,
                    esError = true
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val repositorio = obtenerRepositorio()
                withContext(ioDispatcher) {
                    provider().registrar(
                        servicioId = servicioId,
                        tipo = TipoRegistro.BITACORA,
                        categoria = bitacora.categoria.name,
                        descripcion = bitacora.descripcion.trim(),
                        estado = EstadoBitacora.ABIERTA.name,
                        autorId = usuario.id,
                        autorNombre = usuario.nombre,
                        autorRol = usuario.rol.name,
                        fechaHora = LocalDateTime.now().withNano(0).toString(),
                        evidencia = bitacora.evidenciaSimulada?.trim()?.ifBlank { null }
                    )
                }
                val estado = withContext(ioDispatcher) {
                    estadoLocal(repositorio, usuario, mensaje = t.msgBitacoraSaved)
                }
                _uiState.value = estado
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: Exception) {
                _uiState.update { it.copy(mensaje = mensajeError(problema), esError = true) }
            }
        }
    }

    fun actualizarVuelo(
        servicioId: String,
        codigoVuelo: String,
        horaVueloOriginal: String,
        horaVueloActualizada: String,
        vueloRetrasado: Boolean,
        motivoRetrasoVuelo: String = ""
    ) {
        val usuario = _uiState.value.usuario ?: return
        val provider = registrosProvider
        viewModelScope.launch {
            try {
                val repositorio = obtenerRepositorio()
                withContext(ioDispatcher) {
                    repositorio.actualizarVuelo(
                        servicioId,
                        codigoVuelo,
                        horaVueloOriginal,
                        horaVueloActualizada,
                        vueloRetrasado,
                        motivoRetrasoVuelo
                    )
                }
                if (provider != null) {
                    withContext(ioDispatcher) {
                        provider().registrar(
                            servicioId = servicioId,
                            tipo = TipoRegistro.VUELO,
                            categoria = "VUELO",
                            descripcion = "Vuelo ${codigoVuelo.trim().uppercase()} · " +
                                "${horaVueloOriginal.trim()} -> ${horaVueloActualizada.trim()}" +
                                if (vueloRetrasado) " · retraso: ${motivoRetrasoVuelo.trim()}" else "",
                            estado = if (vueloRetrasado) "RETRASADO" else "ACTUALIZADO",
                            autorId = usuario.id,
                            autorNombre = usuario.nombre,
                            autorRol = usuario.rol.name,
                            fechaHora = LocalDateTime.now().withNano(0).toString(),
                            datos = "${codigoVuelo.trim().uppercase()}|${horaVueloActualizada.trim()}|$vueloRetrasado"
                        )
                    }
                }
                val estado = withContext(ioDispatcher) {
                    estadoLocal(repositorio, usuario, mensaje = t.msgFlightUpdated)
                }
                _uiState.value = estado
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: Exception) {
                _uiState.update { it.copy(mensaje = mensajeError(problema), esError = true) }
            }
        }
    }

    fun registrarAvisoCorreo(servicioId: String, datos: DatosCorreo) {
        val usuario = _uiState.value.usuario ?: return
        val provider = registrosProvider ?: return
        viewModelScope.launch {
            try {
                val repositorio = obtenerRepositorio()
                withContext(ioDispatcher) {
                    provider().registrar(
                        servicioId = servicioId,
                        tipo = TipoRegistro.AVISO_EMAIL,
                        categoria = "AVISO",
                        descripcion = datos.asunto,
                        estado = "PREPARADO",
                        autorId = usuario.id,
                        autorNombre = usuario.nombre,
                        autorRol = usuario.rol.name,
                        fechaHora = LocalDateTime.now().withNano(0).toString(),
                        datos = datos.cuerpo
                    )
                }
                val estado = withContext(ioDispatcher) {
                    estadoLocal(repositorio, usuario, mensaje = t.msgEmailPrepared)
                }
                _uiState.value = estado
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: Exception) {
                _uiState.update { it.copy(mensaje = mensajeError(problema), esError = true) }
            }
        }
    }

    private suspend fun obtenerRepositorio(): RepositorioLince {
        repositorioLocal?.let { return it }
        val repositorio = withContext(ioDispatcher) { repositorioProvider() }
        repositorioLocal = repositorio
        return repositorio
    }

    private fun estadoLocal(
        repositorio: RepositorioLince,
        usuario: Usuario,
        mensaje: String? = null,
        esError: Boolean = false,
        ultimaSincronizacion: String? = _uiState.value.ultimaSincronizacion,
        pendientes: Int = _uiState.value.pendientesSincronizar,
        conectado: Boolean = _uiState.value.conectado
    ): LinceUiState = LinceUiState(
        usuario = usuario,
        servicios = repositorio.consultarServicios(),
        historial = repositorio.consultarHistorial(),
        equipo = repositorio.consultarEquipo(),
        resumen = if (usuario.rol == Rol.COORDINADOR) repositorio.resumenCoordinador() else null,
        mensaje = mensaje,
        esError = esError,
        ultimaSincronizacion = ultimaSincronizacion,
        conectado = conectado,
        pendientesSincronizar = pendientes,
        sincronizando = false,
        registros = registrosProvider?.let { provider ->
            runCatching { provider().listar() }.getOrDefault(emptyList())
        } ?: emptyList()
    )

    private fun accionLocal(
        exito: String,
        operacion: OperacionPendiente? = null,
        mensajeExito: (() -> String)? = null,
        bloque: suspend (RepositorioLince, Usuario) -> Usuario
    ) {
        val actual = _uiState.value
        if (actual.cargando) return
        val usuario = actual.usuario ?: return
        val token = sesion
        _uiState.update {
            it.copy(cargando = true, error = null, mensaje = null, esError = false)
        }
        viewModelScope.launch {
            try {
                val repositorio = obtenerRepositorio()
                val actualizado = withContext(ioDispatcher) {
                    bloque(repositorio, usuario)
                }
                val pendientes = withContext(ioDispatcher) {
                    operacion?.let { cola.encolar(it.copy(usuarioId = actual.usuario?.id)) }
                    cola.contarPara(actual.usuario?.id)
                }
                val estado = withContext(ioDispatcher) {
                    estadoLocal(repositorio, actualizado, mensaje = mensajeExito?.invoke() ?: exito, pendientes = pendientes)
                }
                if (token != sesion) return@launch
                _uiState.value = estado
                if (operacion != null && estado.conectado) sincronizarPendientes()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: Exception) {
                if (token == sesion) {
                    _uiState.update {
                        it.copy(cargando = false, esError = true, mensaje = mensajeError(problema))
                    }
                }
            }
        }
    }

    private fun sincronizarPendientes(mostrarMensaje: Boolean = false) {
        if (_uiState.value.sincronizando) return
        val token = sesion
        val usuarioId = _uiState.value.usuario?.id
        val bearer = TokenAlmacen.bearer()
        if (usuarioId == null || bearer == null) {
            if (mostrarMensaje) {
                _uiState.update { it.copy(mensaje = t.msgSyncFailed, esError = true) }
            }
            return
        }
        _uiState.update { it.copy(sincronizando = true) }
        viewModelScope.launch {
            try {
                val pendientesAntes = withContext(ioDispatcher) { cola.contarPara(usuarioId) }
                val enviadas = if (pendientesAntes > 0) {
                    withContext(ioDispatcher) { cola.sincronizar(SincronizadorBackend(bearer), usuarioId) }
                } else {
                    0
                }
                val ahora = LocalDateTime.now().format(HORA)
                val actualizarHora = pendientesAntes > 0 || mostrarMensaje
                if (actualizarHora) {
                    withContext(ioDispatcher) { prefs.fijarUltimaSincronizacion(ahora) }
                }
                val pendientes = withContext(ioDispatcher) {
                    cola.limpiarSincronizadas()
                    cola.contarPara(usuarioId)
                }
                if (token != sesion) return@launch
                servicioIdConRevision?.let { revision ->
                    preferencias.limpiarLlegadaConRevision(revision)
                    servicioIdConRevision = null
                    viewModelScope.launch {
                        val pares = prefs.listarLlegadasPendientes()
                        val llegadas = pares.map { pair ->
                            val motivo = when (pair.second) {
                                "UBICACION_SIMULADA" -> MotivoRevision.UBICACION_SIMULADA
                                "GPS_NO_DISPONIBLE" -> MotivoRevision.GPS_NO_DISPONIBLE
                                "GPS_BAJA_PRECISION" -> MotivoRevision.GPS_BAJA_PRECISION
                                else -> MotivoRevision.GPS_BAJA_PRECISION
                            }
                            LlegadaEnRevisionUi(servicioId = pair.first, nombreServicio = pair.first, motivo = motivo)
                        }
                        _uiState.update { it.copy(llegadasEnRevision = llegadas, checkInsConRevision = llegadas.size) }
                    }
                }
                _uiState.update {
                    it.copy(
                        sincronizando = false,
                        pendientesSincronizar = pendientes,
                        ultimaSincronizacion = if (actualizarHora) ahora else it.ultimaSincronizacion,
                        mensaje = if (mostrarMensaje) {
                            if (pendientes > 0) "${t.msgSyncCompleted(enviadas)} · ${t.msgPendienteSync} ($pendientes)"
                            else t.msgSyncCompleted(enviadas)
                        } else it.mensaje,
                        esError = if (mostrarMensaje) false else it.esError
                    )
                }
                if (enviadas > 0 && pendientes > 0 && _uiState.value.conectado) sincronizarPendientes()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: Exception) {
                if (token == sesion) {
                    _uiState.update {
                        it.copy(
                            sincronizando = false,
                            mensaje = if (mostrarMensaje) t.msgSyncFailed else it.mensaje,
                            esError = mostrarMensaje
                        )
                    }
                }
            }
        }
    }

    private fun mensajeError(error: Exception): String = when {
        error is IllegalArgumentException || error is IllegalStateException -> {
            PreferenciaIdioma.traducir(error.message) ?: t.msgOperationFailed
        }
        else -> t.msgDataAccessFailed
    }

    fun cargarRevisionesCoordinacion() {
        viewModelScope.launch {
            val token = TokenAlmacen.bearer() ?: return@launch
            try {
                val response = BackendRed.api().listarRevisiones(token, "REQUIERE_REVISION", null)
                val revisiones = response.body()
                if (response.isSuccessful && revisiones != null) {
                    _uiState.update { current ->
                        val llegadas = revisiones.map { h ->
                            LlegadaEnRevisionUi(
                                hitoId = h.id,
                                servicioId = h.servicioId,
                                nombreServicio = current.servicios
                                    .find { it.id == h.servicioId }?.titulo ?: h.servicioId,
                                motivo = when {
                                    h.motivosRevision?.contains("GPS_BAJA_PRECISION") == true ||
                                        h.motivosRevision?.contains("PRECISION_BAJA") == true ->
                                        MotivoRevision.GPS_BAJA_PRECISION
                                    h.motivosRevision?.contains("UBICACION_SIMULADA") == true ->
                                        MotivoRevision.UBICACION_SIMULADA
                                    else -> MotivoRevision.GPS_NO_DISPONIBLE
                                }
                            )
                        }
                        current.copy(llegadasEnRevision = llegadas, checkInsConRevision = llegadas.size)
                    }
                }
            } catch (e: Exception) {
                // Silenciar errores de red para no saturar la UI; el offline ya tiene los datos
            }
        }
    }

    fun resolverRevisionCoordinacion(hitoId: String, decision: String, nota: String? = null) {
        viewModelScope.launch {
            val token = TokenAlmacen.bearer() ?: return@launch
            try {
                val response = BackendRed.api()
                    .resolverRevision(token, hitoId, ResolverRevisionRequestBackend(decision, nota))
                if (response.isSuccessful) {
                    _uiState.update { current ->
                        val restantes = current.llegadasEnRevision.filterNot { it.hitoId == hitoId }
                        current.copy(
                            llegadasEnRevision = restantes,
                            checkInsConRevision = restantes.size
                        )
                    }
                }
            } catch (e: Exception) {
                // Error silencioso
            }
        }
    }

    fun seleccionarFecha(fecha: LocalDate) {
        // Seleccionar fecha para la vista de revisión
    }

    fun cambiarBloqueo(bloqueado: Boolean) {
        // Cambiar estado de bloqueo
    }

    fun guardar(lista: List<Any?>) {
        // Guardar cambios
    }

    private companion object {
        val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")

        fun emailBackendPara(cuenta: String): String? = when (cuenta.trim()) {
            "guia.demo" -> "guia@lince.local"
            "conductor.demo" -> "transportista@lince.local"
            "coordinador.demo" -> "coordinacion@lince.local"
            else -> null // conductor2.demo/pasajero.demo no tienen identidad remota confirmada
        }
    }

}
