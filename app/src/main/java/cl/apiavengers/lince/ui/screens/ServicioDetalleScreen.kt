@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.apiavengers.lince.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Servicio
import cl.apiavengers.lince.modelo.Usuario
import cl.apiavengers.lince.ui.components.*
import cl.apiavengers.lince.ui.components.MapaUbicacion
import cl.apiavengers.lince.ui.components.MarcaMapa
import cl.apiavengers.lince.ui.fechaNumerica
import cl.apiavengers.lince.ui.idioma.textos
import cl.apiavengers.lince.ui.montoClp
import cl.apiavengers.lince.ui.selloFechaHora
import cl.apiavengers.lince.ui.theme.Colores
import cl.apiavengers.lince.viewmodel.LinceViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ServicioDetalleScreen(
    vm: LinceViewModel,
    servicioId: String,
    onBack: () -> Unit,
    onPersonaClick: (String) -> Unit,
    onIniciar: (String) -> Unit,
    onNavigateToInicio: () -> Unit = {},
    onNavigateToServicios: () -> Unit = {},
    onNavigateToAgenda: () -> Unit = {},
    onNavigateToEquipo: () -> Unit = {},
    onNavigateToPerfil: () -> Unit = {}
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    val t = textos()
    val servicio = remember(estado.servicios, estado.historial) { vm.obtenerServicio(servicioId) }
    val snackbar = remember { SnackbarHostState() }
    var motivo by remember { mutableStateOf("") }
    var errorMotivo by remember { mutableStateOf<String?>(null) }
    var confirmarDialogo by remember { mutableStateOf(false) }
    var reasignarDialogo by remember { mutableStateOf(false) }
    var calificarDialogo by remember { mutableStateOf(false) }
    var puntaje by remember { mutableStateOf(0) }

    val mensaje = estado.mensaje
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            if (!estado.esError) {
                motivo = ""
                errorMotivo = null
                confirmarDialogo = false
                reasignarDialogo = false
                calificarDialogo = false
            }
            snackbar.showSnackbar(mensaje)
            vm.limpiarMensaje()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            LinceTopBar(titulo = t.detailTitle, navegarAtras = onBack)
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
        val acompanante = remember(estado.equipo, servicio.acompananteId) {
            servicio.acompananteId?.let { vm.obtenerPersona(it) }
        }
        val etiquetas = remember(servicio.tipo, servicio.modalidad, servicio.idiomaRequerido, servicio.statusPL, t) {
            etiquetasDetalleServicio(
                servicio.tipo,
                t.modalidad(servicio.modalidad),
                t.idioma(servicio.idiomaRequerido),
                servicio.statusPL?.let { it.ifBlank { t.unassigned } }
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipEstadoServicio(servicio.estado)
                Text("${t.id} ${servicio.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BannerRol(estado.usuario)
            if (servicio.vueloRetrasado) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${t.flightDelayed}: ${servicio.codigoVuelo} · ${servicio.horaVueloActualizada}" +
                            if (servicio.motivoRetrasoVuelo.isNotBlank()) " · ${servicio.motivoRetrasoVuelo}" else "",
                        modifier = Modifier.padding(12.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Text(
                servicio.titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                etiquetas.forEachIndexed { index, etiqueta ->
                    ChipSuave(
                        texto = etiqueta,
                        contenedor = if (index == 0) MaterialTheme.colorScheme.primaryContainer else null,
                        contenido = if (index == 0) MaterialTheme.colorScheme.onPrimaryContainer else null
                    )
                }
            }

            Seccion(t.serviceInfo) {
                FilaDato(t.date, fechaNumerica(servicio.fecha))
                FilaDato(t.time, servicio.hora)
                FilaDato(t.pickupPoint, servicio.recogida)
                FilaDato(t.destination, servicio.destino)
                if (servicio.oficina.isNotBlank()) FilaDato(t.etiquetaCampo("oficina"), servicio.oficina)
                if (servicio.srv.isNotBlank()) FilaDato(t.etiquetaCampo("srv"), servicio.srv)
                if (servicio.cliente.isNotBlank()) FilaDato(t.etiquetaCampo("cliente"), servicio.cliente)
                if (servicio.reserva.isNotBlank()) FilaDato(t.etiquetaCampo("reserva"), servicio.reserva)
                if (servicio.pasajeroNombre.isNotBlank()) FilaDato(t.etiquetaCampo("pasajero"), servicio.pasajeroNombre)
                if (servicio.vehiculo.isNotBlank()) FilaDato(t.etiquetaCampo("vehiculo"), servicio.vehiculo)
                if (servicio.statusPL != null) FilaDato(t.etiquetaCampo("statusPL"), t.estadoAsignacion(servicio.statusPL))
                if (servicio.hotelRecogida.isNotBlank() && servicio.hotelRecogida != servicio.recogida) {
                    FilaDato(t.pickupHotel, servicio.hotelRecogida)
                }
                if (servicio.tieneGeocerca) {
                    FilaDato(t.geofenceRadius, t.geofenceRadiusValue(servicio.radioGeocercaMetros))
                }
                FilaDato(t.passengers, "${servicio.pasajeros}")
                FilaDato(t.tourDays, "${servicio.diasTour}")
                FilaDato(t.lunch, if (servicio.almuerzoIncluido) t.included else t.notIncluded)
                if (servicio.tarifa > 0) FilaDato(t.fare, montoClp(servicio.tarifa))
                if (servicio.notas.isNotBlank()) FilaDato(t.etiquetaCampo("notas"), servicio.notas)
            }

            if (servicio.resenaHistorica.isNotBlank()) {
                Seccion(t.forYourTrip) {
                    Text(servicio.resenaHistorica, fontSize = 14.sp)
                }
            }

            if (servicio.pasajerosDetalle.isNotEmpty()) {
                Seccion(t.passengersFicticios) {
                    servicio.pasajerosDetalle.forEach { pasajero ->
                        FilaDato(
                            pasajero.nombre,
                            pasajero.idiomas.joinToString(" · ") { t.idioma(it) }
                        )
                    }
                    if (servicio.reserva.isNotBlank()) {
                        FilaDato(t.etiquetaCampo("reserva"), servicio.reserva)
                    }
                }
            }

            if (servicio.codigoVuelo.isNotBlank()) {
                Seccion(t.flightTitle) {
                    FilaDato(t.flightCode, servicio.codigoVuelo)
                    if (servicio.horaVueloOriginal.isNotBlank()) {
                        FilaDato(t.flightOriginal, servicio.horaVueloOriginal)
                    }
                    if (servicio.horaVueloActualizada.isNotBlank()) {
                        FilaDato(t.flightUpdatedTime, servicio.horaVueloActualizada)
                    }
                    if (servicio.vueloRetrasado && servicio.motivoRetrasoVuelo.isNotBlank()) {
                        FilaDato(t.flightDelayReason, servicio.motivoRetrasoVuelo)
                    }
                }
            }

            if (servicio.itinerario.isNotEmpty()) {
                Seccion(t.itinerary) {
                    servicio.itinerario.forEachIndexed { index, paso ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${index + 1}.",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp
                            )
                            Text(paso, fontSize = 14.sp)
                        }
                    }
                }
            }

            Seccion(t.assignedTeam) {
                FilaPersona(
                    rol = t.holder,
                    persona = titular,
                    onClick = { titular?.let { onPersonaClick(it.id) } }
                )
                if (acompanante != null) {
                    HorizontalDivider()
                    FilaPersona(
                        rol = t.companionRole,
                        persona = acompanante,
                        onClick = { onPersonaClick(acompanante.id) }
                    )
                }
            }

            if (servicio.respondidoPor != null || servicio.inicioEn != null || servicio.reasignadoPor != null) {
                Seccion(t.traceability) {
                    val autor = servicio.respondidoPor?.let { remember(estado.equipo) { vm.obtenerPersona(it) } }
                    if (servicio.respondidoEn != null) {
                        FilaDato(
                            if (servicio.estado == EstadoServicio.RECHAZADA) t.rejected else t.confirmed,
                            "${selloFechaHora(servicio.respondidoEn)} · ${autor?.nombre ?: servicio.respondidoPor.orEmpty()}"
                        )
                    }
                    if (!servicio.motivoRechazo.isNullOrBlank()) {
                        Text(
                            t.reason(servicio.motivoRechazo.orEmpty()),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    servicio.inicioEn?.let {
                        val detalle = buildString {
                            append(selloFechaHora(it))
                            append(" · ")
                            append(servicio.ubicacionInicio.orEmpty())
                            servicio.distanciaInicioMetros?.let { distancia ->
                                append(" · ")
                                append(t.locationDistanceValue(distancia.roundToInt()))
                            }
                            servicio.precisionInicioMetros?.let { precision ->
                                append(" · ")
                                append(t.locationAccuracyValue(precision.roundToInt()))
                            }
                        }
                        FilaDato("Check-in", detalle)
                    }
                    servicio.terminoEn?.let {
                        val detalle = buildString {
                            append(selloFechaHora(it))
                            if (!servicio.ubicacionTermino.isNullOrBlank()) {
                                append(" · ")
                                append(servicio.ubicacionTermino)
                            }
                            servicio.precisionTerminoMetros?.let { precision ->
                                append(" · ")
                                append(t.locationAccuracyValue(precision.roundToInt()))
                            }
                        }
                        FilaDato("Check-out", detalle)
                    }
                    if (servicio.ultimaLatitud != null && servicio.ultimaLongitud != null) {
                        FilaDato(
                            t.lastPositionTitle,
                            t.lastPositionValue(
                                String.format(Locale.US, "%.5f", servicio.ultimaLatitud),
                                String.format(Locale.US, "%.5f", servicio.ultimaLongitud),
                                servicio.ultimaPrecisionMetros?.roundToInt()
                                    ?.let(t::locationAccuracyValue) ?: "—",
                                selloFechaHora(servicio.ultimaUbicacionEn)
                            )
                        )
                    }
                    val marcadoresMapa = remember(servicio, t) {
                        buildList {
                            if (servicio.tieneGeocerca) {
                                add(MarcaMapa(servicio.latitudRecogida!!, servicio.longitudRecogida!!, t.mapPickup))
                            }
                            if (servicio.latitudInicio != null && servicio.longitudInicio != null) {
                                add(MarcaMapa(servicio.latitudInicio!!, servicio.longitudInicio!!, "Check-in"))
                            }
                            if (servicio.latitudTermino != null && servicio.longitudTermino != null) {
                                add(MarcaMapa(servicio.latitudTermino!!, servicio.longitudTermino!!, "Check-out"))
                            }
                            if (servicio.ultimaLatitud != null && servicio.ultimaLongitud != null) {
                                add(MarcaMapa(servicio.ultimaLatitud!!, servicio.ultimaLongitud!!, t.lastPositionTitle))
                            }
                        }
                    }
                    if (marcadoresMapa.isNotEmpty()) {
                        LinceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(t.mapTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                MapaUbicacion(
                                    centroLatitud = servicio.latitudRecogida ?: marcadoresMapa.first().latitud,
                                    centroLongitud = servicio.longitudRecogida ?: marcadoresMapa.first().longitud,
                                    radioMetros = if (servicio.tieneGeocerca) servicio.radioGeocercaMetros else null,
                                    marcadores = marcadoresMapa
                                )
                            }
                        }
                    }
                    servicio.reasignadoEn?.let {
                        val quien = servicio.reasignadoPor?.let { id -> remember(estado.equipo) { vm.obtenerPersona(id) } }
                        FilaDato(t.reassigned, "${selloFechaHora(it)} · ${quien?.nombre ?: t.coordination}")
                    }
                    servicio.puntaje?.let {
                        FilaDato(t.ratingLabel, "$it/5 · ${selloFechaHora(servicio.calificadoEn)}")
                    }
                }
            }

            if (vm.puedeResponder(servicio)) {
                Text(t.respondAssignment, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                LinceInputField(
                    etiqueta = t.observationLabel,
                    valor = motivo,
                    enCambioValor = {
                        motivo = it
                        if (errorMotivo != null) errorMotivo = null
                    },
                    error = errorMotivo != null,
                    mensajeError = errorMotivo,
                    singleLine = false,
                    minLines = 2
                )
                BotonPrincipal(
                    texto = t.confirmAssignment,
                    icono = Icons.Default.Check,
                    onClick = { confirmarDialogo = true }
                )
                BotonPeligro(
                    texto = t.rejectAssignment,
                    icono = Icons.Default.Close,
                    onClick = {
                        if (motivo.isBlank()) {
                            errorMotivo = t.rejectReasonRequired
                        } else {
                            vm.rechazar(servicio.id, motivo)
                        }
                    }
                )
            }

            if (vm.puedeIniciar(servicio)) {
                BotonPrincipal(
                    texto = t.startService,
                    icono = Icons.Default.PlayArrow,
                    onClick = { onIniciar(servicio.id) }
                )
            }

            if (vm.esCoordinador() && (servicio.estado == EstadoServicio.PENDIENTE || servicio.estado == EstadoServicio.RECHAZADA)) {
                BotonSecundario(texto = t.reassignService, onClick = { reasignarDialogo = true })
            }

            if (vm.esCoordinador() && servicio.estado == EstadoServicio.COMPLETADA && servicio.puntaje == null) {
                BotonSecundario(texto = t.rateService, onClick = { calificarDialogo = true })
            }

            Text(
                t.traceabilityNote,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (confirmarDialogo && servicio != null) {
        AlertDialog(
            onDismissRequest = { confirmarDialogo = false },
            title = { Text(t.confirmAssignment) },
            text = { Text(t.confirmAssignmentText(servicio.id)) },
            confirmButton = {
                TextButton(onClick = { vm.confirmar(servicio.id) }) { Text(t.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDialogo = false }) { Text(t.cancel) }
            }
        )
    }

    if (reasignarDialogo && servicio != null) {
        val candidatos = remember(servicio.id, estado.equipo) { vm.candidatosReasignacion(servicio.id) }
        var seleccionado by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { reasignarDialogo = false },
            title = { Text(t.reassignService) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (candidatos.isEmpty()) {
                        Text(t.noCandidates)
                    } else {
                        Text(t.selectNewHolder)
                        candidatos.forEach { persona ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                        .clickable { seleccionado = persona.id }
                                        .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = seleccionado == persona.id,
                                    onClick = { seleccionado = persona.id }
                                )
                                Text("${persona.nombre} (${persona.id})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        seleccionado?.let { vm.reasignar(servicio.id, it) }
                    },
                    enabled = seleccionado != null
                ) { Text(t.reassign) }
            },
            dismissButton = {
                TextButton(onClick = { reasignarDialogo = false }) { Text(t.cancel) }
            }
        )
    }

    if (calificarDialogo && servicio != null) {
        AlertDialog(
            onDismissRequest = { calificarDialogo = false },
            title = { Text(t.rateDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t.rateQuestion)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { valor ->
                            Icon(
                                Icons.Default.Star,
                                contentDescription = t.stars(valor),
                                tint = if (valor <= puntaje) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(32.dp).clickable { puntaje = valor }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.calificar(servicio.id, puntaje) },
                    enabled = puntaje in 1..5
                ) { Text(t.save) }
            },
            dismissButton = {
                TextButton(onClick = { calificarDialogo = false }) { Text(t.cancel) }
            }
        )
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    LinceCard(
        fondo = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            contenido()
        }
    }
}

@Composable
private fun FilaDato(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            etiqueta,
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            valor,
            modifier = Modifier.weight(0.58f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun FilaPersona(rol: String, persona: Usuario?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(rol, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(persona?.nombre ?: textos().unassigned, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        if (persona != null) {
            Text(persona.telefono, fontSize = 12.sp)
        }
    }
}
