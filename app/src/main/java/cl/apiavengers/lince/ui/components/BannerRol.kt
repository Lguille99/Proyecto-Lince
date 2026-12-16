package cl.apiavengers.lince.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.modelo.Usuario
import cl.apiavengers.lince.ui.idioma.textos

@Composable
fun BannerRol(usuario: Usuario?, modifier: Modifier = Modifier) {
    if (usuario == null) return
    val t = textos()
    val (titulo, detalle) = when (usuario.rol) {
        Rol.TRANSPORTISTA -> t.roleBannerTransfer to t.roleBannerTransferHint
        Rol.GUIA -> t.roleBannerGuide to t.roleBannerGuideHint
        Rol.COORDINADOR -> t.roleBannerCoordinator to t.roleBannerCoordinatorHint
        Rol.PASAJERO -> t.roleBannerPassenger to t.roleBannerPassengerHint
    }
    LinceCard(
        fondo = MaterialTheme.colorScheme.primaryContainer,
        forma = RoundedCornerShape(16.dp),
        borde = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                titulo,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                detalle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
