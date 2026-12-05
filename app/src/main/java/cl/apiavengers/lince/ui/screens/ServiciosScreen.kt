@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.apiavengers.lince.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Servicio
import cl.apiavengers.lince.ui.components.ChipEstadoServicio
import cl.apiavengers.lince.ui.components.ChipIdioma
import cl.apiavengers.lince.ui.components.ChipModalidad
import cl.apiavengers.lince.ui.components.ChipStatusPL
import cl.apiavengers.lince.ui.components.ChipSuave
import cl.apiavengers.lince.ui.components.EstadoVacio
import cl.apiavengers.lince.ui.components.LinceCard
import cl.apiavengers.lince.ui.components.LinceFilterChipRow
import cl.apiavengers.lince.ui.components.LinceFloatingBottomBar
import cl.apiavengers.lince.ui.components.LinceSearchBar
import cl.apiavengers.lince.ui.components.LinceTopBar
import cl.apiavengers.lince.ui.esFechaHoy
import cl.apiavengers.lince.ui.fechaCorta
import cl.apiavengers.lince.ui.idioma.textos
import cl.apiavengers.lince.ui.theme.Colores
import cl.apiavengers.lince.viewmodel.LinceViewModel

@Composable
fun ServiciosScreen(
    vm: LinceViewModel,
    onBack: () -> Unit,
    onServicioClick: (String) -> Unit,
    onEquipoClick: () -> Unit,
    onNavigateToInicio: () -> Unit = {},
    onNavigateToAgenda: () -> Unit = {},
    onNavigateToPerfil: () -> Unit = {}
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    val t = textos()
    var filtro by remember { mutableStateOf<EstadoServicio?>(null) }
    var busqueda by remember { mutableStateOf("") }
    var ayudaVisible by remember { mutableStateOf(false) }
    val usuario = estado.usuario
    val esCoord = vm.esCoordinador()
    val propios = remember(estado.servicios, usuario?.id, esCoord) {
        if (esCoord) estado.servicios else estado.servicios.filter { usuario != null && it.esDe(usuario.id) }
    }
    val filtrados = remember(propios, filtro, busqueda) {
        propios.filter { servicio ->
            (filtro == null || servicio.estado == filtro) &&
                (busqueda.isBlank() || servicio.titulo.contains(busqueda, true) ||
                    servicio.fecha.contains(busqueda) || t.modalidad(servicio.modalidad).contains(busqueda, true))
        }
    }
    Scaffold(
        topBar = {
            LinceTopBar(
                titulo = t.servicesTitle,
                subtitulo = if (esCoord) t.servicesAllSubtitle else t.servicesMineSubtitle,
                navegarAtras = onBack,
                accionDerecha = onEquipoClick,
                iconoDerecha = Icons.Default.Person
            )
        },
        bottomBar = {
            val indice = 1
            val items = if (esCoord) {
                listOf(
                    Icons.Default.Home to t.navHome,
                    Icons.AutoMirrored.Filled.List to t.navServices,
                    Icons.Default.Person to t.navTeam,
                    Icons.Default.Face to t.navProfile
                )
            } else {
                listOf(
                    Icons.Default.Home to t.navHome,
                    Icons.AutoMirrored.Filled.List to t.navServices,
                    Icons.Default.DateRange to t.navAgenda,
                    Icons.Default.Face to t.navProfile
                )
            }
            LinceFloatingBottomBar(
                items = items,
                indiceSeleccionado = indice,
                enSeleccionar = { i ->
                    when (i) {
                        0 -> onNavigateToInicio()
                        2 -> if (esCoord) onEquipoClick() else onNavigateToAgenda()
                        3 -> onNavigateToPerfil()
                    }
                },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    t.servicesHelp,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = { ayudaVisible = true }) {
                    Text(
                        "?",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            LinceSearchBar(
                valor = busqueda,
                enCambioValor = { busqueda = it },
                pista = t.servicesSearch
            )
            val seleccionadoLabel = when (filtro) {
                null -> t.servicesAllFilter
                EstadoServicio.PENDIENTE -> t.servicesPendingFilter
                EstadoServicio.CONFIRMADA -> t.servicesConfirmedFilter
                else -> t.servicesAllFilter
            }
            LinceFilterChipRow(
                items = listOf(
                    t.servicesAllFilter to 0,
                    t.servicesPendingFilter to 0,
                    t.servicesConfirmedFilter to 0
                ),
                seleccionado = seleccionadoLabel,
                enSeleccionar = { label ->
                    filtro = when (label) {
                        t.servicesPendingFilter -> EstadoServicio.PENDIENTE
                        t.servicesConfirmedFilter -> EstadoServicio.CONFIRMADA
                        else -> null
                    }
                }
            )
            if (filtrados.isEmpty()) {
                LinceCard(
                    fondo = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EstadoVacio(
                        titulo = t.servicesNoResults,
                        mensaje = t.servicesNoMatch,
                        icono = Icons.Default.Search,
                        accionTexto = t.servicesClearFilters,
                        onAccion = {
                            filtro = null
                            busqueda = ""
                        }
                    )
                }
            }
            filtrados.forEach { servicio ->
                TarjetaServicio(servicio, onClick = { onServicioClick(servicio.id) })
            }
        }
        if (ayudaVisible) {
            AyudaServiciosDialog(onCerrar = { ayudaVisible = false })
        }
    }
}

@Composable
private fun AyudaServiciosDialog(onCerrar: () -> Unit) {
    val t = textos()
    AlertDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = onCerrar) { Text(t.accept) }
        },
        title = { Text(t.servicesHelpTitle) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    t.servicesHelpIntro,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SeccionAyuda(t.servicesHelpPartsTitle, t.servicesHelpParts)
                SeccionAyuda(t.servicesHelpStatesTitle, t.servicesHelpStates)
                SeccionAyuda(t.servicesHelpAssignmentTitle, t.servicesHelpAssignment)
            }
        }
    )
}

@Composable
private fun SeccionAyuda(titulo: String, items: List<Pair<String, String>>) {
    Text(
        titulo,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
    items.forEach { (clave, descripcion) ->
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(clave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "· $descripcion",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TarjetaServicio(servicio: Servicio, onClick: () -> Unit) {
    val t = textos()
    LinceCard(
        forma = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${fechaCorta(servicio.fecha)} · ${servicio.hora}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (esFechaHoy(servicio.fecha)) {
                    ChipSuave(
                        t.today,
                        contenedor = MaterialTheme.colorScheme.tertiaryContainer,
                        contenido = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Text(servicio.titulo, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                "${servicio.recogida} → ${servicio.destino}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipEstadoServicio(servicio.estado)
                ChipModalidad(servicio.modalidad)
                ChipIdioma(servicio.idiomaRequerido)
                if (servicio.statusPL != null) ChipStatusPL(servicio.statusPL)
            }
            if (servicio.cliente.isNotBlank()) {
                val reserva = if (servicio.reserva.isNotBlank()) " · ${servicio.reserva}" else ""
                Text(
                    "${servicio.cliente}$reserva",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (servicio.almuerzoIncluido) {
                Text(t.lunchIncluded, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
            }
            val oficina = if (servicio.oficina.isNotBlank()) " · ${servicio.oficina}" else ""
            Text(
                "${t.id} ${servicio.id}$oficina",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
