package cl.apiavengers.lince.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import cl.apiavengers.lince.ui.theme.CanvasOscuro
import cl.apiavengers.lince.ui.theme.NavyEstructuralClaro
import cl.apiavengers.lince.ui.theme.NavyEstructuralOscuro
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.apiavengers.lince.ui.idioma.textos

@Composable
fun LinceTopBar(
    titulo: String,
    subtitulo: String? = null,
    navegarAtras: (() -> Unit)? = null,
    onAyudaClick: (() -> Unit)? = null,
    accionDerecha: (() -> Unit)? = null,
    iconoDerecha: ImageVector = Icons.Default.MoreVert,
    modifier: Modifier = Modifier
) {
    // Navy estructural dinámico según el brillo del fondo (Modo Claro vs Oscuro)
    val esOscuro = MaterialTheme.colorScheme.background == CanvasOscuro
    val navyBg = if (esOscuro) NavyEstructuralOscuro else NavyEstructuralClaro
    val ayudaTexto = textos().guideHelp

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = navyBg,
        contentColor = Color.White,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navegarAtras?.let {
                IconButton(onClick = it) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
            }
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                subtitulo?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
            onAyudaClick?.let { onClick ->
                IconButton(onClick = onClick, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Text(
                        "?",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics {
                            contentDescription = ayudaTexto
                        }
                    )
                }
            }
            accionDerecha?.let {
                IconButton(onClick = it) {
                    Icon(iconoDerecha, null, tint = Color.White)
                }
            }
        }
    }
}
