package cl.apiavengers.lince.datos

import cl.apiavengers.lince.modelo.*
import java.time.LocalDate

object DatosPrueba {
    const val CLAVE_DEMO = "Lince123"

    val usuarios = listOf(
        Usuario(
            "DRV-001", "Carlos Vega (Demo Transfer)", "conductor.demo", "transfer.demo@example.com", Rol.TRANSPORTISTA,
            "+56 9 1234 5678", Disponibilidad.DISPONIBLE, "Aeropuerto Arturo Merino Benítez (SCL)",
            listOf(Idioma.ESPANOL, Idioma.INGLES)
        ),
        Usuario(
            "GUI-002", "Lucía Soto (Demo Guía)", "guia.demo", "guia.demo@example.com", Rol.GUIA,
            "+56 9 8765 4321", Disponibilidad.EN_SERVICIO, "Puerto Montt (El Tepual)",
            listOf(Idioma.ESPANOL, Idioma.INGLES)
        ),
        Usuario(
            "COO-003", "Sofía Paredes (Demo Coord.)", "coordinador.demo", "coordinacion.demo@example.com", Rol.COORDINADOR,
            "+56 9 1111 2222", Disponibilidad.DISPONIBLE, "Llanquihue",
            listOf(Idioma.ESPANOL, Idioma.INGLES)
        ),
        Usuario(
            "DRV-002", "Diego Ruta (Demo Transfer 2)", "conductor2.demo", "transfer2.demo@example.com", Rol.TRANSPORTISTA,
            "+56 9 3333 4444", Disponibilidad.NO_DISPONIBLE, "Maipú",
            listOf(Idioma.ESPANOL)
        )
    )

    private fun sello(fecha: LocalDate, hora: String) = "${fecha}T$hora"

    fun servicios(hoy: LocalDate): List<Servicio> {
        val manana = hoy.plusDays(1).toString()
        val siguiente = hoy.plusDays(2).toString()
        return listOf(
            Servicio(
                "LIN-001", "Transfer de mañana", "Transfer", manana, "08:30",
                "Hotel Plaza", "Terminal de Santiago", "DRV-001", EstadoServicio.PENDIENTE,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Hotel Plaza", tarifa = 25_000, pasajeros = 2,
                resenaHistorica = "Traslado directo desde el hotel al terminal, sin paradas intermedias."
            ),
            Servicio(
                "LIN-002", "Excursión al mirador", "Excursión", manana, "14:00",
                "Hotel Plaza", "Mirador de prueba", "DRV-001", EstadoServicio.CONFIRMADA,
                idiomaRequerido = Idioma.INGLES, modalidad = Modalidad.GUIDED_SERVICE,
                almuerzoIncluido = true, hotelRecogida = "Hotel Plaza", tarifa = 45_000,
                pasajeros = 4, itinerario = listOf("Hotel Plaza", "Mirador de prueba", "Restaurante de prueba"),
                resenaHistorica = "El mirador fue habilitado en 1998 y conserva senderos de la ruta original, ofreciendo vista panorámica de Santiago."
            ),
            Servicio(
                "LIN-003", "Transfer de regreso", "Transfer", siguiente, "10:00",
                "Terminal de Santiago", "Hotel Plaza", "DRV-001", EstadoServicio.PENDIENTE,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Hotel Plaza", tarifa = 25_000, pasajeros = 2,
                resenaHistorica = "Retorno al hotel con equipaje; se recomienda confirmar el número de maletas y el peso total."
            ),
            Servicio(
                "LIN-004", "Recorrido guiado", "Servicio guiado", manana, "09:00",
                "Plaza de Armas de Santiago", "Museo de Arte Precolombino", "GUI-002", EstadoServicio.CONFIRMADA,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.GUIDED_SERVICE,
                hotelRecogida = "Plaza de Armas de Santiago", tarifa = 40_000, pasajeros = 3,
                itinerario = listOf("Plaza de Armas de Santiago", "Museo de Arte Precolombino"),
                resenaHistorica = "La Plaza de Armas fue el centro cívico de Santiago durante el siglo XIX."
            ),
            Servicio(
                "LIN-005", "Visita cultural", "Servicio guiado", siguiente, "11:00",
                "Museo de Arte Precolombino", "Centro Histórico de Santiago", "GUI-002", EstadoServicio.PENDIENTE,
                idiomaRequerido = Idioma.INGLES, modalidad = Modalidad.GUIDED_SERVICE,
                hotelRecogida = "Museo de Arte Precolombino", tarifa = 42_000, pasajeros = 5,
                itinerario = listOf("Museo de Arte Precolombino", "Centro Histórico de Santiago"),
                resenaHistorica = "El centro histórico de Santiago conserva fachadas restauradas y murales del puerto."
            ),
            Servicio(
                "LIN-006", "Transfer aeropuerto", "Transfer", manana, "07:00",
                "Hotel Oriente", "Aeropuerto Arturo Merino Benítez (SCL)", "DRV-002", EstadoServicio.PENDIENTE,
                idiomaRequerido = Idioma.INGLES, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Hotel Oriente", tarifa = 30_000, pasajeros = 2,
                resenaHistorica = "Salida temprana; considerar margen adicional por tráfico de la mañana en Santiago."
            ),
            Servicio(
                "LIN-007", "Tour viña y mar", "Excursión", siguiente, "10:30",
                "Hotel Marina", "Viña Santa Rita", "GUI-002", EstadoServicio.CONFIRMADA,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.EXCURSION,
                almuerzoIncluido = true, hotelRecogida = "Hotel Marina", tarifa = 65_000,
                pasajeros = 8, itinerario = listOf("Hotel Marina", "Viña Santa Rita", "Costa de prueba"),
                resenaHistorica = "Viña Santa Rita produce vinos costeros y mantiene tours desde 1952."
            ),
            Servicio(
                "LIN-008", "City tour Valparaíso", "Servicio guiado", manana, "15:00",
                "Plaza de Armas de Santiago", "Cerro Santa Lucía", "GUI-002", EstadoServicio.PENDIENTE,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.GUIDED_SERVICE,
                hotelRecogida = "Plaza de Armas de Santiago", tarifa = 38_000, pasajeros = 6,
                itinerario = listOf("Plaza de Armas de Santiago", "Cerro Santa Lucía", "Mirador de prueba"),
                resenaHistorica = "El Cerro Santa Lucía alberga ascensores patrimoniales declarados monumento nacional."
            ),
            Servicio(
                "LIN-009", "City tour día completo", "City tour", hoy.toString(), "08:00",
                "Hotel Plaza", "Cerro Santa Lucía", "GUI-002", EstadoServicio.CONFIRMADA,
                acompananteId = "DRV-001", idiomaRequerido = Idioma.INGLES,
                modalidad = Modalidad.EXCURSION, almuerzoIncluido = true,
                hotelRecogida = "Hotel Plaza", tarifa = 65_000, pasajeros = 10,
                itinerario = listOf("Hotel Plaza", "Centro histórico", "Cerro Santa Lucía", "Almuerzo", "Mirador"),
                resenaHistorica = "Recorrido de día completo por el casco histórico de Santiago y sus miradores."
            ),
            Servicio(
                "LIN-010", "Traslado aeropuerto", "Transfer", hoy.toString(), "18:00",
                "Hotel Oriente", "Aeropuerto Arturo Merino Benítez (SCL)", "DRV-002", EstadoServicio.PENDIENTE,
                idiomaRequerido = Idioma.INGLES, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Hotel Oriente", tarifa = 30_000, pasajeros = 1,
                resenaHistorica = "Traslado nocturno; confirmar vuelo y terminal antes de salir."
            )
        ).map(::conGeocerca).map(::conDemostracion)
    }

    fun historial(hoy: LocalDate): List<Servicio> {
        return listOf(
            Servicio(
                "LIN-101", "Transfer centro histórico", "Transfer", hoy.minusDays(1).toString(), "09:00",
                "Hotel Oriente", "Centro Histórico de Santiago", "DRV-001", EstadoServicio.COMPLETADA,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Hotel Oriente", tarifa = 25_000, pasajeros = 2,
                respondidoPor = "DRV-001", respondidoEn = sello(hoy.minusDays(2), "16:00"),
                inicioEn = sello(hoy.minusDays(1), "08:45"), terminoEn = sello(hoy.minusDays(1), "09:40"),
                inicioPor = "DRV-001", ubicacionInicio = "Hotel Oriente", puntaje = 5,
                calificadoPor = "COO-003", calificadoEn = sello(hoy.minusDays(1), "12:00")
            ),
            Servicio(
                "LIN-102", "Tour monumento", "Servicio guiado", hoy.minusDays(3).toString(), "11:00",
                "Plaza de Armas de Santiago", "Monumento de prueba", "GUI-002", EstadoServicio.COMPLETADA,
                idiomaRequerido = Idioma.INGLES, modalidad = Modalidad.GUIDED_SERVICE,
                hotelRecogida = "Plaza de Armas de Santiago", tarifa = 40_000, pasajeros = 4,
                respondidoPor = "GUI-002", respondidoEn = sello(hoy.minusDays(4), "10:00"),
                inicioEn = sello(hoy.minusDays(3), "10:50"), terminoEn = sello(hoy.minusDays(3), "13:10"),
                inicioPor = "GUI-002", ubicacionInicio = "Plaza de Armas de Santiago", puntaje = 4,
                calificadoPor = "COO-003", calificadoEn = sello(hoy.minusDays(3), "18:00")
            ),
            Servicio(
                "LIN-103", "Transfer hotel", "Transfer", hoy.minusDays(2).toString(), "18:00",
                "Terminal de Santiago", "Hotel Oriente", "DRV-002", EstadoServicio.RECHAZADA,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Hotel Oriente", tarifa = 30_000, pasajeros = 2,
                respondidoPor = "DRV-002", respondidoEn = sello(hoy.minusDays(3), "19:20"),
                motivoRechazo = "Choque de agenda con otro servicio."
            ),
            Servicio(
                "LIN-104", "Excursión costera", "Excursión", hoy.minusDays(4).toString(), "08:30",
                "Centro Histórico de Santiago", "Playa de prueba", "GUI-002", EstadoServicio.COMPLETADA,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.EXCURSION,
                almuerzoIncluido = true, hotelRecogida = "Centro Histórico de Santiago", tarifa = 65_000, pasajeros = 9,
                respondidoPor = "GUI-002", respondidoEn = sello(hoy.minusDays(5), "12:00"),
                inicioEn = sello(hoy.minusDays(4), "08:20"), terminoEn = sello(hoy.minusDays(4), "17:30"),
                inicioPor = "GUI-002", ubicacionInicio = "Centro Histórico de Santiago", puntaje = 5,
                calificadoPor = "COO-003", calificadoEn = sello(hoy.minusDays(4), "20:00")
            ),
            Servicio(
                "LIN-105", "Visita museo", "Servicio guiado", hoy.minusDays(5).toString(), "10:00",
                "Plaza de Armas de Santiago", "Museo de Arte Precolombino", "GUI-002", EstadoServicio.COMPLETADA,
                idiomaRequerido = Idioma.ESPANOL, modalidad = Modalidad.GUIDED_SERVICE,
                hotelRecogida = "Plaza de Armas de Santiago", tarifa = 38_000, pasajeros = 5,
                respondidoPor = "GUI-002", respondidoEn = sello(hoy.minusDays(6), "09:00"),
                inicioEn = sello(hoy.minusDays(5), "09:50"), terminoEn = sello(hoy.minusDays(5), "12:40"),
                inicioPor = "GUI-002", ubicacionInicio = "Plaza de Armas de Santiago", puntaje = 3,
                calificadoPor = "COO-003", calificadoEn = sello(hoy.minusDays(5), "19:00")
            ),
            Servicio(
                "LIN-106", "Transfer noche", "Transfer", hoy.minusDays(6).toString(), "22:00",
                "Aeropuerto Arturo Merino Benítez (SCL)", "Hotel Oriente", "DRV-001", EstadoServicio.COMPLETADA,
                idiomaRequerido = Idioma.INGLES, modalidad = Modalidad.TRANSFER,
                hotelRecogida = "Aeropuerto Arturo Merino Benítez (SCL)", tarifa = 25_000, pasajeros = 3,
                respondidoPor = "DRV-001", respondidoEn = sello(hoy.minusDays(7), "15:00"),
                inicioEn = sello(hoy.minusDays(6), "21:45"), terminoEn = sello(hoy.minusDays(6), "22:35"),
                inicioPor = "DRV-001", ubicacionInicio = "Aeropuerto Arturo Merino Benítez (SCL)", puntaje = 4,
                calificadoPor = "COO-003", calificadoEn = sello(hoy.minusDays(6), "23:30")
            )
        ).map(::conGeocerca).map(::conDemostracion)
    }

    private data class VueloDemo(
        val codigo: String,
        val original: String,
        val actual: String,
        val retrasado: Boolean = false,
        val motivo: String = ""
    )

    private val vuelosDemo = mapOf(
        "LIN-006" to VueloDemo("SB-2201", "07:00", "07:00"),
        "LIN-010" to VueloDemo("SB-2207", "18:00", "18:00"),
        "LIN-101" to VueloDemo("SB-2101", "09:00", "09:20", true, "Espera de equipaje en bodega"),
        "LIN-106" to VueloDemo("SB-2115", "22:00", "22:00")
    )

    private val conjuntosPasajeros = listOf(
        listOf(
            PasajeroFicticio("Ana Ríos (Demo)", listOf(Idioma.ESPANOL)),
            PasajeroFicticio("Luis Marín (Demo)", listOf(Idioma.ESPANOL, Idioma.INGLES)),
            PasajeroFicticio("Marta Peña (Demo)", listOf(Idioma.ESPANOL)),
            PasajeroFicticio("Tomás Ferrer (Demo)", listOf(Idioma.INGLES))
        ),
        listOf(
            PasajeroFicticio("Elena Bravo (Demo)", listOf(Idioma.INGLES)),
            PasajeroFicticio("Diego Salas (Demo)", listOf(Idioma.ESPANOL)),
            PasajeroFicticio("Rocío Vega (Demo)", listOf(Idioma.ESPANOL, Idioma.INGLES)),
            PasajeroFicticio("Pablo Núñez (Demo)", listOf(Idioma.ESPANOL))
        ),
        listOf(
            PasajeroFicticio("Sofía Lagos (Demo)", listOf(Idioma.ESPANOL)),
            PasajeroFicticio("Bruno Costa (Demo)", listOf(Idioma.INGLES)),
            PasajeroFicticio("Valeria Pinto (Demo)", listOf(Idioma.ESPANOL)),
            PasajeroFicticio("Hugo Reyes (Demo)", listOf(Idioma.ESPANOL, Idioma.INGLES))
        ),
        listOf(
            PasajeroFicticio("Inés Molina (Demo)", listOf(Idioma.ESPANOL, Idioma.INGLES)),
            PasajeroFicticio("Raúl Fuentes (Demo)", listOf(Idioma.ESPANOL)),
            PasajeroFicticio("Carla Méndez (Demo)", listOf(Idioma.INGLES)),
            PasajeroFicticio("Nicolás Vera (Demo)", listOf(Idioma.ESPANOL))
        )
    )

    private fun conDemostracion(servicio: Servicio): Servicio {
        val numero = servicio.id.filter { it.isDigit() }.toIntOrNull() ?: 0
        val cantidad = when (numero % 3) {
            0 -> 2
            1 -> 3
            else -> 4
        }
        val pasajeros = conjuntosPasajeros[numero % conjuntosPasajeros.size].take(cantidad)
        val conPasajeros = servicio.copy(
            reserva = servicio.reserva.ifBlank { "RES-DEMO-$numero" },
            pasajerosDetalle = pasajeros
        )
        val vuelo = vuelosDemo[servicio.id] ?: return conPasajeros
        return conPasajeros.copy(
            codigoVuelo = vuelo.codigo,
            horaVueloOriginal = vuelo.original,
            horaVueloActualizada = vuelo.actual,
            vueloRetrasado = vuelo.retrasado,
            motivoRetrasoVuelo = vuelo.motivo
        )
    }

    private val coordenadasRecogida = mapOf(
        "Hotel Plaza" to (-41.4703 to -72.9258),
        "Plaza de Armas de Santiago" to (-41.4718 to -72.9396),
        "Hotel Oriente" to (-41.4820 to -72.9450),
        "Museo de Arte Precolombino" to (-41.4710 to -72.9380),
        "Hotel Marina" to (-41.4630 to -72.9120),
        "Terminal de Santiago" to (-41.4690 to -72.9330),
        "Centro Histórico de Santiago" to (-41.4725 to -72.9370),
        "Aeropuerto Arturo Merino Benítez (SCL)" to (-41.4386 to -73.0939)
    )

    private fun conGeocerca(servicio: Servicio): Servicio {
        val punto = coordenadasRecogida[servicio.hotelRecogida]
            ?: coordenadasRecogida[servicio.recogida]
            ?: return servicio
        return servicio.copy(
            latitudRecogida = punto.first,
            longitudRecogida = punto.second,
            radioGeocercaMetros = RADIO_GEOCERCA_PREDETERMINADO_METROS
        )
    }
}
