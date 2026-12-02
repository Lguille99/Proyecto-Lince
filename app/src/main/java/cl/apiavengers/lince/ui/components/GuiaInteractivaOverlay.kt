package cl.apiavengers.lince.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.apiavengers.lince.datos.preferencias.Preferencias
import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.ui.guia.AlmacenGuiaDataStore
import cl.apiavengers.lince.ui.guia.GuiaController
import cl.apiavengers.lince.ui.guia.PasoGuia
import cl.apiavengers.lince.ui.guia.PosicionTarjeta
import cl.apiavengers.lince.ui.guia.contenidoGuia
import cl.apiavengers.lince.ui.guia.posicionTarjeta
import cl.apiavengers.lince.ui.idioma.IdiomaApp
import cl.apiavengers.lince.ui.idioma.textos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Stable
class RegistroObjetivosGuia {
    val posiciones = mutableStateMapOf<String, Rect>()

    fun actualizar(id: String, rect: Rect) {
        posiciones[id] = rect
    }
}

val LocalRegistroObjetivosGuia = staticCompositionLocalOf<RegistroObjetivosGuia?> { null }
val LocalAbrirGuia = staticCompositionLocalOf<(() -> Unit)?> { null }

fun Modifier.objetivoGuia(id: String): Modifier = composed {
    val registro = LocalRegistroObjetivosGuia.current
    if (registro == null) {
        Modifier
    } else {
        Modifier.onGloballyPositioned { registro.actualizar(id, it.boundsInRoot()) }
    }
}

@Composable
fun GuiaHost(
    rol: Rol?,
    idioma: IdiomaApp,
    content: @Composable () -> Unit
) {
    if (rol == null) {
        content()
        return
    }

    val context = LocalContext.current
    val almacen = remember(context) { AlmacenGuiaDataStore(Preferencias.obtener(context)) }
    val registro = remember { RegistroObjetivosGuia() }
    val controlador = remember(rol, idioma, almacen) {
        GuiaController(almacen, contenidoGuia(rol, idioma))
    }
    val estado by controlador.estado.collectAsState()
    val alcance = rememberCoroutineScope()

    LaunchedEffect(controlador) {
        delay(300)
        controlador.abrirSiEsPrimeraVez()
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalRegistroObjetivosGuia provides registro,
        LocalAbrirGuia provides { controlador.abrirManual() }
    ) {
        Box(Modifier.fillMaxSize()) {
            content()
            val paso = estado.pasoActual
            if (estado.visible && paso != null) {
                GuiaInteractivaOverlay(
                    paso = paso,
                    indice = estado.indice,
                    total = estado.pasos.size,
                    objetivo = registro.posiciones[paso.id],
                    onAnterior = { controlador.anterior() },
                    onSiguiente = { alcance.launch { controlador.siguiente() } },
                    onSaltar = { alcance.launch { controlador.saltar() } }
                )
            }
        }
    }
}

@Composable
fun GuiaInteractivaOverlay(
    paso: PasoGuia,
    indice: Int,
    total: Int,
    objetivo: Rect?,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onSaltar: () -> Unit
) {
    val t = textos()
    BackHandler { onSaltar() }

    val densidad = LocalDensity.current
    val padFoco = with(densidad) { 10.dp.toPx() }
    val acento = MaterialTheme.colorScheme.primary

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val anchoPx = with(densidad) { maxWidth.toPx() }
        val altoPx = with(densidad) { maxHeight.toPx() }
        val destino = objetivo?.let {
            Rect(it.left - padFoco, it.top - padFoco, it.right + padFoco, it.bottom + padFoco)
        } ?: Rect(anchoPx / 2f, altoPx / 2f, anchoPx / 2f + 1f, altoPx / 2f + 1f)

        val izquierda by animateFloatAsState(destino.left, tween(280), label = "guiaIzquierda")
        val arriba by animateFloatAsState(destino.top, tween(280), label = "guiaArriba")
        val derecha by animateFloatAsState(destino.right, tween(280), label = "guiaDerecha")
        val abajo by animateFloatAsState(destino.bottom, tween(280), label = "guiaAbajo")

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
}
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun GuiaInteractivaOverlayPreview() {
    val contexto = android.content.ContextThemeWrapper(
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext,
        androidx.compose.ui.unit.dp
    )
    val t = cl.apiavengers.lince.ui.idioma.textos
    val overlay = remember { cl.apiavengers.lince.ui.components.GuiaInteractivaOverlay(
        pasos = listOf(
            cl.apiavengers.lince.ui.guia.PasoGuia(
                id = "1",
                titulo = t.guideStep(1, 3),
                cuerpo = "Paso de prueba"
            )
        ),
        indice = 0,
        total = 1,
        objetivo = null,
        onAnterior = { },
        onSiguiente = { },
        onSaltar = { }
    )}
    MaterialTheme {
        GuiaInteractivaOverlay(
            paso = overlay.pasos[0],
            indice = overlay.indice,
            total = overlay.total,
            objetivo = overlay.objetivo,
            onAnterior = overlay.onAnterior,
            onSiguiente = { overlay.onSiguiente() },
            onSaltar = { overlay.onSaltar() }
        )
    }
}
                }
        ) {
            val foco = Rect(izquierda, arriba, derecha, abajo)
            val velo = Color.Black.copy(alpha = 0.62f)
            drawRect(velo, Offset.Zero, Size(size.width, foco.top.coerceAtLeast(0f)))
            drawRect(
                velo,
                Offset(0f, foco.bottom.coerceAtMost(size.height)),
                Size(size.width, (size.height - foco.bottom).coerceAtLeast(0f))
            )
            drawRect(
                velo,
                Offset(0f, foco.top),
                Size(foco.left.coerceAtLeast(0f), foco.height)
            )
            drawRect(
                velo,
                Offset(foco.right, foco.top),
                Size((size.width - foco.right).coerceAtLeast(0f), foco.height)
            )
            if (objetivo != null) {
                drawRoundRect(
                    color = acento,
                    topLeft = foco.topLeft,
                    size = foco.size,
                    cornerRadius = CornerRadius(with(densidad) { 16.dp.toPx() }),
                    style = Stroke(width = with(densidad) { 3.dp.toPx() })
                )
            }
        }

        val posicion = posicionTarjeta(objetivo?.center?.y, altoPx)
        val alineacion = when (posicion) {
            PosicionTarjeta.ABAJO -> Alignment.BottomCenter
            PosicionTarjeta.ARRIBA -> Alignment.TopCenter
            PosicionTarjeta.CENTRADA -> Alignment.Center
        }
        val margenArriba = if (posicion == PosicionTarjeta.ARRIBA) 64.dp else 24.dp
        val margenAbajo = if (posicion == PosicionTarjeta.ABAJO) 36.dp else 24.dp

        Surface(
            modifier = Modifier
                .align(alineacion)
                .padding(start = 20.dp, end = 20.dp, top = margenArriba, bottom = margenAbajo)
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    t.guideStep(indice + 1, total),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    paso.titulo,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 26.sp
                )
                Text(
                    paso.cuerpo,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(total) { i ->
                        Box(
                            Modifier
                                .size(if (i == indice) 10.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == indice) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                Button(
                    onClick = onSiguiente,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (indice >= total - 1) t.guideFinish else t.guideNext,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onAnterior,
                        enabled = indice > 0,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(t.guidePrevious, fontSize = 15.sp)
                    }
                    TextButton(
                        onClick = onSaltar,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(t.guideSkip, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
