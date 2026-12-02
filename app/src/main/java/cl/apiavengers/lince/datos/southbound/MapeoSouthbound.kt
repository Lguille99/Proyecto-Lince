package cl.apiavengers.lince.datos.southbound

import android.app.Application
import cl.apiavengers.lince.BuildConfig
import cl.apiavengers.lince.datos.DatosPrueba
import cl.apiavengers.lince.modelo.Disponibilidad
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Idioma
import cl.apiavengers.lince.modelo.Modalidad
import cl.apiavengers.lince.modelo.ResumenCoordinador
import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.modelo.Servicio
import cl.apiavengers.lince.modelo.Usuario
import java.time.LocalDate
import java.time.ZoneId

data class DatosApiLince(
    val usuario: Usuario,
    val servicios: List<Servicio>,
    val historial: List<Servicio>,
    val equipo: List<Usuario>,
    val resumen: ResumenCoordinador
)

interface ProveedorDatosApi {
    suspend fun cargar(usuario: Usuario): DatosApiLince?
}

class ProveedorDatosApiSouthbound(private val application: Application) : ProveedorDatosApi {
    override suspend fun cargar(usuario: Usuario): DatosApiLince? {
        if (BuildConfig.SOUTHBOUND_API_KEY.isBlank()) return null
        return runCatching {
            val cliente = ClienteSouthbound(
                BuildConfig.SOUTHBOUND_API_KEY,
                CacheSouthbound.obtener(application).consultas()
            )
            cargarDatosApi(cliente, usuario)
        }.getOrNull()
    }
}

private const val CUENTA_GUIA = "guia.demo"
private const val CUENTA_CONDUCTOR = "conductor.demo"
private const val CUENTA_CONDUCTOR2 = "conductor2.demo"
private const val CUENTA_COORDINADOR = "coordinador.demo"
private const val ID_GUIA_DEMO = 17
private const val ID_CONDUCTOR_DEMO = 1
private const val ID_CONDUCTOR2_DEMO = 24
private const val ZONA = "America/Santiago"

suspend fun cargarDatosApi(
    cliente: ClienteSouthbound,
    usuarioDemo: Usuario,
    hoy: LocalDate = LocalDate.now(ZoneId.of(ZONA))
): DatosApiLince? {
    val guias = runCatching { paginarTodo { pagina -> cliente.guias(pagina, pageSize = 100) } }
        .getOrDefault(emptyList())
    val transportistas = runCatching { paginarTodo { pagina -> cliente.transportistas(pagina, pageSize = 100) } }
        .getOrDefault(emptyList())
    val identidad = identidadDe(usuarioDemo.cuenta)
    val activosApi = runCatching {
        cargarServicios(cliente, hoy.toString(), hoy.plusDays(7).toString(), identidad)
    }.getOrDefault(emptyList())
    val historialApi = runCatching {
        cargarServicios(cliente, hoy.minusDays(7).toString(), hoy.minusDays(1).toString(), identidad)
    }.getOrDefault(emptyList())
    if (guias.isEmpty() && transportistas.isEmpty() && activosApi.isEmpty() && historialApi.isEmpty()) {
        return null
    }
    val equipo = construirEquipo(guias, transportistas, usuarioDemo)
    val usuarioSesion = equipo.find { it.cuenta == usuarioDemo.cuenta }
        ?: if (identidad == null) usuarioDemo else return null
    val servicios = activosApi.map { aServicio(it, activo = true) }
    val historial = historialApi.map { aServicio(it, activo = false) }
    return DatosApiLince(
        usuario = usuarioSesion,
        servicios = servicios,
        historial = historial,
        equipo = equipo,
        resumen = resumenDe(servicios, historial, equipo)
    )
}

private data class IdentidadApi(val rol: Rol, val id: Int)

private fun identidadDe(cuenta: String): IdentidadApi? = when (cuenta.trim()) {
    CUENTA_GUIA -> IdentidadApi(Rol.GUIA, ID_GUIA_DEMO)
    CUENTA_CONDUCTOR -> IdentidadApi(Rol.TRANSPORTISTA, ID_CONDUCTOR_DEMO)
    CUENTA_CONDUCTOR2 -> IdentidadApi(Rol.TRANSPORTISTA, ID_CONDUCTOR2_DEMO)
    else -> null
}

private suspend fun <T> paginarTodo(
    consultar: suspend (Int) -> ConsultaResultado<PaginaSouthbound<T>>
): List<T> {
    val primera = consultar(1)
    val lista = primera.datos.datos.toMutableList()
    val paginas = primera.datos.paginas.coerceAtMost(10)
    var pagina = 1
    while (pagina < paginas) {
        pagina++
        lista += consultar(pagina).datos.datos
    }
    return lista
}

private suspend fun cargarServicios(
    cliente: ClienteSouthbound,
    desde: String,
    hasta: String,
    identidad: IdentidadApi?
): List<ServicioSouthbound> {
    val guiaId = identidad?.takeIf { it.rol == Rol.GUIA }?.id
    val transportistaId = identidad?.takeIf { it.rol == Rol.TRANSPORTISTA }?.id
    val lista = mutableListOf<ServicioSouthbound>()
    var pagina = 1
    var paginas = 1
    do {
        val resultado = cliente.servicios(
            pagina = pagina,
            pageSize = 100,
            guiaId = guiaId,
            transportistaId = transportistaId,
            fechaDesde = desde,
            fechaHasta = hasta,
            orden = "fecha"
        )
        lista += resultado.datos.datos
        paginas = resultado.datos.paginas
        pagina++
    } while (pagina <= paginas && pagina <= 8)
    return lista
}

private fun construirEquipo(
    guias: List<GuiaSouthbound>,
    transportistas: List<TransportistaSouthbound>,
    usuarioDemo: Usuario
): List<Usuario> {
    val equipo = mutableListOf<Usuario>()
    guias.forEach { guia ->
        val cuenta = when {
            guia.id == ID_GUIA_DEMO && usuarioDemo.rol == Rol.GUIA -> usuarioDemo.cuenta
            else -> ""
        }
        equipo += Usuario(
            id = guia.codigo,
            nombre = guia.nombre,
            cuenta = cuenta,
            correo = correoDemo(guia.codigo),
            rol = Rol.GUIA,
            disponibilidad = if (guia.activo) Disponibilidad.DISPONIBLE else Disponibilidad.NO_DISPONIBLE,
            zona = guia.oficina.nombre,
            idiomas = idiomasDe(guia.idiomas),
            evaluacion = guia.evaluacionPromedio
        )
    }
    transportistas.forEach { transportista ->
        val cuenta = when {
            transportista.id == ID_CONDUCTOR_DEMO && usuarioDemo.rol == Rol.TRANSPORTISTA -> CUENTA_CONDUCTOR
            transportista.id == ID_CONDUCTOR2_DEMO && usuarioDemo.rol == Rol.TRANSPORTISTA -> CUENTA_CONDUCTOR2
            else -> ""
        }
        equipo += Usuario(
            id = transportista.codigo,
            nombre = transportista.nombre,
            cuenta = cuenta,
            correo = correoDemo(transportista.codigo),
            rol = Rol.TRANSPORTISTA,
            disponibilidad = if (transportista.activo) Disponibilidad.DISPONIBLE else Disponibilidad.NO_DISPONIBLE,
            zona = transportista.oficina.nombre,
            idiomas = listOf(Idioma.ESPANOL),
            evaluacion = transportista.evaluacionPromedio
        )
    }
    val coordinador = DatosPrueba.usuarios.firstOrNull { it.rol == Rol.COORDINADOR }
    if (coordinador != null) {
        equipo += coordinador
    }
    return equipo
}

private fun correoDemo(codigo: String): String =
    codigo.lowercase().replace("-", ".") + "@southbound.demo"

private fun idiomasDe(idiomas: List<IdiomaSouthbound>): List<Idioma> {
    val mapeados = idiomas.mapNotNull { idiomaDe(it.codigo) }.distinct()
    return mapeados.ifEmpty { listOf(Idioma.ESPANOL) }
}

private fun idiomaDe(codigo: String?): Idioma? = when (codigo?.uppercase()) {
    "ES" -> Idioma.ESPANOL
    "EN" -> Idioma.INGLES
    else -> null
}

private fun modalidadDe(tipo: String): Modalidad = when (tipo.uppercase()) {
    "GUIDED_SERVICE" -> Modalidad.GUIDED_SERVICE
    "EXCURSION" -> Modalidad.EXCURSION
    else -> Modalidad.TRANSFER
}

private fun tipoDe(tipo: String): String = when (tipo.uppercase()) {
    "GUIDED_SERVICE" -> "Servicio guiado"
    "EXCURSION" -> "Excursión"
    else -> "Transfer"
}

internal fun estadoDe(servicio: ServicioSouthbound, activo: Boolean): EstadoServicio {
    if (!activo) {
        val cancelado = servicio.estadoServicio == "XX" ||
            servicio.statusPL == "CX" ||
            servicio.statusPL == "DL" ||
            servicio.statusPL == "DI" ||
            servicio.statusPL == "OK"
        return if (cancelado) EstadoServicio.RECHAZADA else EstadoServicio.COMPLETADA
    }
    return when (servicio.estadoServicio) {
        "RQ", "WL" -> EstadoServicio.PENDIENTE
        "DI", "OK" -> EstadoServicio.CONFIRMADA
        "XX" -> EstadoServicio.RECHAZADA
        else -> EstadoServicio.CONFIRMADA
    }
}

private fun aServicio(s: ServicioSouthbound, activo: Boolean): Servicio {
    val codigoGuia = s.guia?.codigo
    val codigoTransportista = s.transportista?.codigo
    val titular = codigoGuia ?: codigoTransportista.orEmpty()
    val acompanante = if (codigoGuia != null && codigoTransportista != null) codigoTransportista else null
    return Servicio(
        id = s.codigo,
        titulo = s.descripcion,
        tipo = tipoDe(s.tipo),
        fecha = s.fecha,
        hora = s.horaPickup,
        recogida = s.pickup,
        destino = s.dropoff,
        asignadoA = titular,
        acompananteId = acompanante,
        estado = estadoDe(s, activo),
        idiomaRequerido = idiomaDe(s.idiomaRequerido?.codigo) ?: Idioma.ESPANOL,
        modalidad = modalidadDe(s.tipo),
        hotelRecogida = s.pickup,
        pasajeros = s.pax.total,
        resenaHistorica = s.descripcionPadre.orEmpty(),
        srv = s.srv,
        statusPL = s.statusPL,
        oficina = s.oficina.nombre,
        cliente = s.cliente.nombre,
        reserva = s.reserva,
        pasajeroNombre = s.pasajero,
        vehiculo = s.vehiculo?.let { "${it.patente} · ${it.tipo}" }.orEmpty(),
        notas = s.notas.orEmpty(),
        asignacionActualizadoEn = s.asignacionActualizadoEn
    )
}

private fun resumenDe(
    servicios: List<Servicio>,
    historial: List<Servicio>,
    equipo: List<Usuario>
): ResumenCoordinador = ResumenCoordinador(
    serviciosActivos = servicios.size,
    pendientes = servicios.count { it.estado == EstadoServicio.PENDIENTE },
    confirmadas = servicios.count { it.estado == EstadoServicio.CONFIRMADA },
    rechazadas = historial.count { it.estado == EstadoServicio.RECHAZADA },
    enEjecucion = servicios.count { it.inicioEn != null && it.terminoEn == null },
    personasEquipo = equipo.size,
    personasDisponibles = equipo.count { it.disponibilidad == Disponibilidad.DISPONIBLE },
    historialTotal = historial.size
)
