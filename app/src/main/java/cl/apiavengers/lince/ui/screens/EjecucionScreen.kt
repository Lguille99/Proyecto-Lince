@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.apiavengers.lince.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.apiavengers.lince.datos.UbicacionGps
import cl.apiavengers.lince.modelo.CategoriaBitacora
import cl.apiavengers.lince.modelo.DatosCorreo
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.TipoRegistro
import cl.apiavengers.lince.modelo.Ubicacion
import cl.apiavengers.lince.modelo.evaluarLlegada
import cl.apiavengers.lince.ui.components.*
import cl.apiavengers.lince.ui.components.MapaUbicacion
import cl.apiavengers.lince.ui.components.MarcaMapa
import cl.apiavengers.lince.ui.fechaNumerica
import cl.apiavengers.lince.ui.horaMinuto
import cl.apiavengers.lince.ui.idioma.textos
import cl.apiavengers.lince.ui.selloFechaHora
import cl.apiavengers.lince.ui.theme.Colores
import cl.apiavengers.lince.viewmodel.LinceViewModel
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EjecucionScreen(
    vm: LinceViewModel,
    servicioId: String,
    onBack: () -> Unit,
    onPersonaClick: (String) -> Unit,
    onNavigateToInicio: () -> Unit = {},
    onNavigateToServicios: () -> Unit = {},
    onNavigateToAgenda: () -> Unit = {},
    onNavigateToEquipo: () -> Unit = {},
    onNavigateToPerfil: () -> Unit = {},
    onAyudaClick: (() -> Unit)? = null
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    val t = textos()
    val servicio = remember(estado.servicios, estado.historial) { vm.obtenerServicio(servicioId) }
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val contexto = LocalContext.current
    val gps = remember(contexto) { UbicacionGps(contexto) }
    var ubicacion by remember(servicio?.id) {
        mutableStateOf(servicio?.hotelRecogida?.ifBlank { servicio.recogida }.orEmpty())
    }
    var ubicacionTermino by remember(servicio?.id) {
        mutableStateOf(servicio?.destino.orEmpty())
    }
    var observaciones by remember { mutableStateOf("") }
    var ahora by remember { mutableStateOf(LocalDateTime.now()) }
    var enviando by remember { mutableStateOf(false) }
    var ubicacionActual by remember { mutableStateOf<Ubicacion?>(null) }
    var cargandoUbicacion by remember { mutableStateOf(false) }
    var errorUbicacion by remember { mutableStateOf<String?>(null) }
    var categoriaBitacora by remember { mutableStateOf(CategoriaBitacora.REPORTE_VIAJE) }
    var descripcionBitacora by remember { mutableStateOf("") }
    var evidenciaBitacora by remember { mutableStateOf("") }
    var errorBitacora by remember { mutableStateOf<String?>(null) }
    var horaVuelo by remember(servicio?.id) { mutableStateOf(servicio?.horaVueloActualizada.orEmpty()) }
    var motivoVuelo by remember(servicio?.id) { mutableStateOf(servicio?.motivoRetrasoVuelo.orEmpty()) }
    var vueloRetrasadoInput by remember(servicio?.id) { mutableStateOf(servicio?.vueloRetrasado == true) }
    var correoDialogo by remember { mutableStateOf(false) }
    var datosCorreo by remember { mutableStateOf<DatosCorreo?>(null) }

    val obtenerUbicacion: suspend () -> Unit = {
        cargandoUbicacion = true
        errorUbicacion = null
        try {
            ubicacionActual = gps.obtenerUbicacion()
        } catch (_: SecurityException) {
            errorUbicacion = t.locationPermissionDenied
        } catch (problema: Exception) {
            errorUbicacion = t.traducir(problema.message) ?: t.locationUnavailable
        } finally {
            cargandoUbicacion = false
        }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        if (permisos.values.any { it } || gps.tienePermiso()) {
            alcance.launch { obtenerUbicacion() }
        } else {
            errorUbicacion = t.locationPermissionDenied
        }
    }

    val actualizarUbicacion: () -> Unit = {
        if (gps.tienePermiso()) {
            alcance.launch { obtenerUbicacion() }
        } else {
            lanzadorPermiso.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(servicio?.id) {
        val actual = servicio
        if (actual != null &&
            (actual.estado == EstadoServicio.CONFIRMADA || actual.estado == EstadoServicio.MODIFICADA) &&
            actual.terminoEn == null &&
            gps.tienePermiso()
        ) {
            obtenerUbicacion()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            ahora = LocalDateTime.now()
        }
    }
    LaunchedEffect(estado.cargando) {
        if (!estado.cargando) enviando = false
    }
    val mensaje = estado.mensaje
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbar.showSnackbar(mensaje)
            vm.limpiarMensaje()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            LinceTopBar(titulo = t.executionTitle, navegarAtras = onBack, onAyudaClick = onAyudaClick)
        },
        bottomBar = {
            val esCoordinador = vm.esCoordinador()
            LinceFloatingBottomBar(
                items = listOf(
                    Icons.Default.Home to t.navHome,
                    Icons.AutoMirrored.Filled.List to t.navServices,
                    if (esCoordinador) Icons.Default.Person to t.navTeam
                    else Icons.Default.DateRange to t.navAgenda,
                    Icons.Default.Face to t.navProfile
                ),
                indiceSeleccionado = 1,
                enSeleccionar = { indice ->
                    when (indice) {
                        0 -> onNavigateToInicio()
                        1 -> onNavigateToServicios()
                        2 -> if (esCoordinador) onNavigateToEquipo() else onNavigateToAgenda()
                        3 -> onNavigateToPerfil()
                    }
                },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        if (servicio == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text(t.serviceNotFound)
            }
            return@Scaffold
        }
        val titular = remember(estado.equipo) { vm.obtenerPersona(servicio.asignadoA) }
        val inicioPermitido = servicio.inicioProgramado.minusMinutes(15)
        val evaluacion = remember(servicio, ubicacionActual, ahora) {
            ubicacionActual?.let { evaluarLlegada(servicio, it, ahora) }
        }
        val puedeIniciar = (servicio.estado == EstadoServicio.CONFIRMADA || servicio.estado == EstadoServicio.MODIFICADA) &&
            servicio.inicioEn == null &&
            !ahora.isBefore(inicioPermitido) &&
            evaluacion?.tardanza != true &&
            (evaluacion == null || evaluacion.dentro || (evaluacion.precisionMetros ?: 0.0) > 50.0)
        val puedeTerminar = servicio.inicioEn != null && servicio.terminoEn == null

        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mini-guía contextual de 3 pasos
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Paso 1: " + t.guideStep(1, 3), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Ver datos del punto de encuentro", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("•", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("Paso 2: " + t.guideStep(2, 3), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Tocar este botón para marcar que ya llegó. Funciona aunque la señal GPS sea débil.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("•", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("Paso 3: " + t.guideStep(3, 3), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Marcar cuando termina el servicio", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            BannerRol(estado.usuario)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipEstadoServicio(servicio.estado)
                Text("${t.id} ${servicio.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(servicio.titulo, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "${fechaNumerica(servicio.fecha)} · ${servicio.hora}",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "${servicio.recogida} → ${servicio.destino}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LinceCard(
                fondo = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(t.executionMilestones, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Hito(
                        titulo = "Check-in",
                        detalle = servicio.inicioEn?.let {
                            "${selloFechaHora(it)} · ${servicio.ubicacionInicio.orEmpty()}"
                        } ?: t.pending,
                        completado = servicio.inicioEn != null
                    )
                    Hito(
                        titulo = "Check-out",
                        detalle = servicio.terminoEn?.let {
                            "${selloFechaHora(it)} · ${servicio.ubicacionTermino.orEmpty()}"
                        } ?: t.pending,
                        completado = servicio.terminoEn != null
                    )
                    if (servicio.observaciones.isNotBlank()) {
                        Text(t.observations(servicio.observaciones), fontSize = 13.sp)
                    }
                }
            }

            LinceCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t.responsibleTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${titular?.nombre ?: t.unassigned} · ${titular?.telefono ?: ""}",
                        fontSize = 14.sp
                    )
                    TextButton(onClick = { titular?.let { onPersonaClick(it.id) } }) {
                        Text(t.viewHolderProfile)
                    }
                    val acompanante = servicio.acompananteId?.let {
                        remember(estado.equipo) { vm.obtenerPersona(it) }
                    }
                    if (acompanante != null) {
                        Text(t.companion(acompanante.nombre), fontSize = 14.sp)
                    }
                }
            }

            TarjetaUbicacion(
                servicio = servicio,
                ubicacion = ubicacionActual,
                evaluacion = evaluacion,
                cargando = cargandoUbicacion,
                error = errorUbicacion,
                tienePermiso = gps.tienePermiso(),
                onActualizar = actualizarUbicacion
            )

            LinceCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t.mapTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    val marcadores = remember(servicio, ubicacionActual, t) {
                        buildList {
                            if (servicio.tieneGeocerca) {
                                add(MarcaMapa(servicio.latitudRecogida!!, servicio.longitudRecogida!!, t.mapPickup))
                            }
                            ubicacionActual?.let {
                                add(MarcaMapa(it.latitud, it.longitud, t.mapCurrentLocation))
                            }
                            if (servicio.ultimaLatitud != null && servicio.ultimaLongitud != null) {
                                add(MarcaMapa(servicio.ultimaLatitud!!, servicio.ultimaLongitud!!, t.lastPositionTitle))
                            }
                        }
                    }
                    MapaUbicacion(
                        centroLatitud = servicio.latitudRecogida,
                        centroLongitud = servicio.longitudRecogida,
                        radioMetros = servicio.radioGeocercaMetros,
                        marcadores = marcadores
                    )
                }
            }

            if (servicio.esServicioAeropuerto) {
                LinceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(t.flightTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${t.flightCode}: ${servicio.codigoVuelo}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${t.flightOriginal}: ${servicio.horaVueloOriginal}", fontSize = 13.sp)
                        LinceInputField(
                            etiqueta = t.flightUpdatedTime,
                            valor = horaVuelo,
                            enCambioValor = { horaVuelo = it }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = vueloRetrasadoInput,
                                onCheckedChange = { vueloRetrasadoInput = it }
                            )
                            Text(t.flightDelayed, fontSize = 13.sp)
                        }
                        if (vueloRetrasadoInput) {
                            LinceInputField(
                                etiqueta = t.flightDelayReason,
                                valor = motivoVuelo,
                                enCambioValor = { motivoVuelo = it }
                            )
                        }
                        if (servicio.vueloRetrasado) {
                            Text(
                                "${t.flightDelayed}: ${servicio.motivoRetrasoVuelo}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        BotonSecundario(
                            texto = t.flightUpdate,
                            onClick = {
                                vm.actualizarVuelo(
                                    servicioId = servicio.id,
                                    codigoVuelo = servicio.codigoVuelo,
                                    horaVueloOriginal = servicio.horaVueloOriginal,
                                    horaVueloActualizada = horaVuelo,
                                    vueloRetrasado = vueloRetrasadoInput,
                                    motivoRetrasoVuelo = motivoVuelo
                                )
                            }
                        )
                    }
                }
            }

            LinceCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t.bitacoraTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoriaBitacora.values().forEach { categoria ->
                            FilterChip(
                                selected = categoriaBitacora == categoria,
                                onClick = { categoriaBitacora = categoria },
                                label = { Text(categoria.name.lowercase().replace('_', ' ')) }
                            )
                        }
                    }
                    LinceInputField(
                        etiqueta = t.bitacoraDescription,
                        valor = descripcionBitacora,
                        enCambioValor = {
                            descripcionBitacora = it
                            errorBitacora = null
                        },
                        singleLine = false,
                        minLines = 2,
                        error = errorBitacora != null,
                        mensajeError = errorBitacora
                    )
                    LinceInputField(
                        etiqueta = t.bitacoraEvidence,
                        valor = evidenciaBitacora,
                        enCambioValor = { evidenciaBitacora = it }
                    )
                    BotonPrincipal(
                        texto = t.bitacoraRegister,
                        onClick = {
                            if (descripcionBitacora.trim().length < 5) {
                                errorBitacora = t.bitacoraDescription
                            } else {
                                vm.registrarBitacora(
                                    servicioId = servicio.id,
                                    categoria = categoriaBitacora,
                                    descripcion = descripcionBitacora,
                                    evidencia = evidenciaBitacora.ifBlank { null }
                                )
                                descripcionBitacora = ""
                                evidenciaBitacora = ""
                                errorBitacora = null
                            }
                        }
                    )
                    val bitacorasServicio = vm.registrosDe(servicio.id)
                        .filter { it.tipo == TipoRegistro.BITACORA }
                    Text(t.registrosTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (bitacorasServicio.isEmpty()) {
                        Text(t.bitacoraEmpty, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        bitacorasServicio.forEach { registro ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${registro.categoria} · ${registro.autorNombre}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(registro.descripcion, fontSize = 13.sp)
                                if (!registro.evidencia.isNullOrBlank()) {
                                    Text(registro.evidencia.orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    BotonSecundario(
                        texto = t.prepareEmail,
                        onClick = {
                            datosCorreo = vm.datosCorreo(servicio.id)
                            correoDialogo = datosCorreo != null
                        }
                    )
                }
            }

            if (servicio.inicioEn == null) {
                LinceInputField(
                    etiqueta = t.startLocation,
                    valor = ubicacion,
                    enCambioValor = { ubicacion = it }
                )
            }
            if (servicio.terminoEn == null) {
                LinceInputField(
                    etiqueta = t.serviceNotes,
                    valor = observaciones,
                    enCambioValor = { observaciones = it },
                    singleLine = false,
                    minLines = 2
                )
            }
            if (puedeTerminar) {
                LinceInputField(
                    etiqueta = t.dropoffLocation,
                    valor = ubicacionTermino,
                    enCambioValor = { ubicacionTermino = it }
                )
            }

            if (puedeIniciar) {
                BotonPrincipal(
                    texto = t.registerCheckin,
                    icono = Icons.Default.PlayArrow,
                    cargando = enviando,
                    onClick = {
                        val posicion = ubicacionActual
                        val revision = posicion?.let { evaluarLlegada(servicio, it, LocalDateTime.now()) }
                        when {
                            posicion == null -> {
                                enviando = true
                                vm.registrarCheckIn(
                                    servicioId = servicio.id,
                                    ubicacion = ubicacion.ifBlank { servicio.hotelRecogida },
                                    observaciones = observaciones,
                                    posicion = null
                                )
                            }
                            revision == null -> {
                                alcance.launch { snackbar.showSnackbar(t.locationNoGeofence) }
                            }
                            !revision.dentro && (revision.precisionMetros ?: 0.0) <= 50.0 -> {
                                alcance.launch {
                                    snackbar.showSnackbar(
                                        t.locationOutsideValue(
                                            revision.distanciaMetros.roundToInt(),
                                            revision.radioMetros
                                        )
                                    )
                                }
                            }
                            else -> {
                                enviando = true
                                vm.registrarCheckIn(
                                    servicioId = servicio.id,
                                    ubicacion = ubicacion.ifBlank { servicio.hotelRecogida },
                                    observaciones = observaciones,
                                    posicion = posicion
                                )
                            }
                        }
                    }
                )
            } else if ((servicio.estado == EstadoServicio.CONFIRMADA || servicio.estado == EstadoServicio.MODIFICADA) && servicio.inicioEn == null) {
                Text(
                    if (!ahora.isBefore(inicioPermitido)) t.locationRequired else
                        t.checkinEnabled(horaMinuto(servicio.inicioProgramado.minusMinutes(15))),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (puedeTerminar) {
                val ultimaLatitud = servicio.ultimaLatitud
                val ultimaLongitud = servicio.ultimaLongitud
                if (ultimaLatitud != null && ultimaLongitud != null) {
                    LinceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(t.lastPositionTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                t.lastPositionValue(
                                    formatoCoordenada(ultimaLatitud),
                                    formatoCoordenada(ultimaLongitud),
                                    servicio.ultimaPrecisionMetros?.roundToInt()
                                        ?.let(t::locationAccuracyValue) ?: "—",
                                    selloFechaHora(servicio.ultimaUbicacionEn)
                                ),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                BotonSecundario(
                    texto = t.reportLocation,
                    cargando = enviando,
                    onClick = {
                        val posicion = ubicacionActual
                        if (posicion == null) {
                            actualizarUbicacion()
                        } else {
                            enviando = true
                            vm.reportarUbicacion(servicio.id, posicion)
                        }
                    }
                )
                BotonPrincipal(
                    texto = t.checkoutWithLocation,
                    icono = Icons.Default.Check,
                    cargando = enviando,
                    onClick = {
                        val posicion = ubicacionActual
                        if (posicion == null) {
                            alcance.launch { snackbar.showSnackbar(t.locationRequired) }
                            actualizarUbicacion()
                        } else {
                            enviando = true
                            vm.registrarCheckOut(
                                servicioId = servicio.id,
                                observaciones = observaciones,
                                posicion = posicion,
                                ubicacionTermino = ubicacionTermino.ifBlank { servicio.destino }
                            )
                        }
                    }
                )
            }

            if (servicio.estado == EstadoServicio.COMPLETADA || servicio.estado == EstadoServicio.FINALIZADA) {
                Text(
                    t.serviceCompleted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }

    if (correoDialogo && datosCorreo != null && servicio != null) {
        val datos = datosCorreo!!
        AlertDialog(
            onDismissRequest = { correoDialogo = false },
            title = { Text(t.emailPreview) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(datos.destinatario, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(datos.asunto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(datos.cuerpo, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.registrarAvisoCorreo(servicio.id, datos)
                        enviarCorreo(contexto, datos)
                        correoDialogo = false
                    }
                ) { Text(t.sendEmail) }
            },
            dismissButton = {
                TextButton(onClick = { correoDialogo = false }) { Text(t.cancel) }
            }
        )
    }
}

@Composable
private fun TarjetaUbicacion(
    servicio: cl.apiavengers.lince.modelo.Servicio,
    ubicacion: Ubicacion?,
    evaluacion: cl.apiavengers.lince.modelo.EvaluacionGeocerca?,
    cargando: Boolean,
    error: String?,
    tienePermiso: Boolean,
    onActualizar: () -> Unit
) {
    val t = textos()
    LinceCard(
        fondo = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t.locationTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${t.geofenceRadius}: ${t.geofenceRadiusValue(servicio.radioGeocercaMetros)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                servicio.hotelRecogida.ifBlank { servicio.recogida },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (!servicio.tieneGeocerca) {
                Text(t.locationNoGeofence, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
            } else if (cargando) {
                Text(t.locationGetting, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (ubicacion != null) {
                Text(t.locationGps, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    t.locationCoordinates(
                        formatoCoordenada(ubicacion.latitud),
                        formatoCoordenada(ubicacion.longitud)
                    ),
                    fontSize = 13.sp
                )
                Text(
                    "${t.locationAccuracy}: ${ubicacion.precisionMetros?.roundToInt()?.let(t::locationAccuracyValue) ?: "—"}",
                    fontSize = 13.sp
                )
                if (ubicacion.obtenidaEn != null) {
                    Text(
                        "${t.locationTime}: ${selloFechaHora(ubicacion.obtenidaEn)}",
                        fontSize = 13.sp
                    )
                }
                if (evaluacion != null) {
                    Text(
                        "${t.locationDistance}: ${t.locationDistanceValue(evaluacion.distanciaMetros.roundToInt())}",
                        fontSize = 13.sp
                    )
                    Text(
                        if (evaluacion.dentro) {
                            t.locationInsideValue(
                                evaluacion.distanciaMetros.roundToInt(),
                                evaluacion.radioMetros
                            )
                        } else {
                            t.locationOutsideValue(
                                evaluacion.distanciaMetros.roundToInt(),
                                evaluacion.radioMetros
                            )
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (evaluacion.dentro) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.error
                    )
                    if (servicio.inicioEn == null) {
                        if (evaluacion.tardanza) {
                            Text(
                                 t.arrivalLateValue((15 - evaluacion.minutosAntes).toInt().coerceAtLeast(0)),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                t.arrivalOnTimeValue(evaluacion.minutosAntes.toInt().coerceAtLeast(0)),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    if (evaluacion.precisionBaja) {
                        Text(
                            "${t.locationAccuracy}: " +
                                (evaluacion.precisionMetros?.roundToInt()
                                    ?.let(t::locationAccuracyValue) ?: ""),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else if (error != null) {
                Text(error, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
            } else {
                Text(t.locationUnavailable, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BotonSecundario(
                texto = if (tienePermiso) t.locationRefresh else t.locationRequestPermission,
                onClick = onActualizar
            )
        }
    }
}

@Composable
private fun Hito(titulo: String, detalle: String, completado: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (completado) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface,
            modifier = Modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (completado) Icons.Default.Check else Icons.Default.DateRange,
                    contentDescription = null,
                    tint = if (completado) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Column {
            Text(titulo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(detalle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatoCoordenada(valor: Double): String =
    String.format(Locale.US, "%.5f", valor)

private fun enviarCorreo(contexto: android.content.Context, datos: DatosCorreo) {
    val uri = Uri.parse(
        "mailto:" + Uri.encode(datos.destinatario) +
            "?subject=" + Uri.encode(datos.asunto) +
            "&body=" + Uri.encode(datos.cuerpo)
    )
    val directo = Intent(Intent.ACTION_SENDTO, uri)
    try {
        contexto.startActivity(directo)
    } catch (_: ActivityNotFoundException) {
        val alternativo = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(datos.destinatario))
            putExtra(Intent.EXTRA_SUBJECT, datos.asunto)
            putExtra(Intent.EXTRA_TEXT, datos.cuerpo)
        }
        contexto.startActivity(Intent.createChooser(alternativo, datos.asunto))
    }
}
