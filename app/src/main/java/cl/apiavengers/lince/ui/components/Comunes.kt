package cl.apiavengers.lince.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.apiavengers.lince.modelo.Disponibilidad
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Idioma
import cl.apiavengers.lince.modelo.Modalidad
import cl.apiavengers.lince.ui.idioma.textos
import cl.apiavengers.lince.ui.theme.CanvasOscuro
import cl.apiavengers.lince.ui.theme.FormaBotonBajo

@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false,
    icono: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !cargando,
        shape = FormaBotonBajo,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier.fillMaxWidth().height(50.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                icono?.let { Icon(it, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
                Text(texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false,
    icono: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !cargando,
        shape = FormaBotonBajo,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier.fillMaxWidth().height(50.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                icono?.let { Icon(it, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
                Text(texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun BotonPeligro(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icono: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = FormaBotonBajo,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = modifier.fillMaxWidth().height(50.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            icono?.let { Icon(it, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ChipSuave(
    texto: String,
    contenedor: Color? = null,
    contenido: Color? = null,
    icono: ImageVector? = null,
    borde: Color? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = contenedor ?: MaterialTheme.colorScheme.surfaceVariant,
        contentColor = contenido ?: MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borde ?: MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icono != null) Icon(icono, null, modifier = Modifier.size(12.dp))
            Text(texto, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun ChipEstadoServicio(estado: EstadoServicio) {
    val oscuro = MaterialTheme.colorScheme.background == CanvasOscuro
    val (fondo, texto) = when (estado) {
        EstadoServicio.PENDIENTE -> if (oscuro) Color(0xFF45371A) to Color(0xFFFFE4A3) else Color(0xFFFFF4D6) to Color(0xFF7A5100)
        EstadoServicio.CONFIRMADA -> if (oscuro) Color(0xFF183D2A) to Color(0xFFA7E3BF) else Color(0xFFE7F5EC) to Color(0xFF1F6A43)
        EstadoServicio.COMPLETADA -> if (oscuro) Color(0xFF1B3155) to Color(0xFFAFC8FF) else Color(0xFFE8F0FE) to Color(0xFF2457A6)
        EstadoServicio.RECHAZADA -> if (oscuro) Color(0xFF4B2523) to Color(0xFFFFB4AB) else Color(0xFFFCE8E6) to Color(0xFFA4312A)
        EstadoServicio.MODIFICADA -> if (oscuro) Color(0xFF3A2E55) to Color(0xFFD5C4FF) else Color(0xFFF0EAFE) to Color(0xFF5B3FA6)
        EstadoServicio.FINALIZADA -> if (oscuro) Color(0xFF173F3A) to Color(0xFFA9E8DD) else Color(0xFFE4F6F2) to Color(0xFF1E6B5E)
    }
    ChipSuave(textos().estado(estado), contenedor = fondo, contenido = texto, borde = fondo)
}

@Composable
fun ChipDisponibilidad(disponibilidad: Disponibilidad) {
    val oscuro = MaterialTheme.colorScheme.background == CanvasOscuro
    val (fondo, texto) = when (disponibilidad) {
        Disponibilidad.DISPONIBLE -> if (oscuro) Color(0xFF183D2A) to Color(0xFFA7E3BF) else Color(0xFFE7F5EC) to Color(0xFF1F6A43)
        Disponibilidad.EN_SERVICIO -> if (oscuro) Color(0xFF1B3155) to Color(0xFFAFC8FF) else Color(0xFFE8F0FE) to Color(0xFF2457A6)
        Disponibilidad.NO_DISPONIBLE -> if (oscuro) Color(0xFF3B4654) to Color(0xFFD4DDE8) else Color(0xFFF1F4F8) to Color(0xFF475569)
    }
    ChipSuave(textos().disponibilidad(disponibilidad), contenedor = fondo, contenido = texto, borde = fondo)
}

@Composable
fun ChipIdioma(idioma: Idioma) {
    ChipSuave(textos().idioma(idioma))
}

@Composable
fun ChipModalidad(modalidad: Modalidad) {
    ChipSuave(textos().modalidad(modalidad))
}

@Composable
fun ChipStatusPL(codigo: String?) {
    val t = textos()
    ChipSuave(if (codigo.isNullOrBlank()) t.unassigned else codigo)
}

@Composable
fun EstadoVacio(
    titulo: String,
    mensaje: String,
    icono: ImageVector,
    accionTexto: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icono, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(mensaje, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (accionTexto != null && onAccion != null) {
            TextButton(onClick = onAccion) { Text(accionTexto) }
        }
    }
}
