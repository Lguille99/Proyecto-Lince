package cl.apiavengers.lince.ui.guia

import cl.apiavengers.lince.modelo.Rol
import cl.apiavengers.lince.ui.idioma.IdiomaApp

object ObjetivosGuia {
    const val USER_RESUMEN = "user_resumen"
    const val USER_PROXIMO = "user_proximo"
    const val USER_SERVICIOS = "user_servicios"
    const val USER_AGENDA = "user_agenda"

    const val COORD_RESUMEN = "coord_resumen"
    const val COORD_SERVICIOS = "coord_servicios"
    const val COORD_EQUIPO = "coord_equipo"
    const val COORD_SYNC = "coord_sync"
}

data class PasoGuia(
    val id: String,
    val titulo: String,
    val cuerpo: String
)

data class GuionGuia(
    val rol: Rol,
    val pasos: List<PasoGuia>
)

fun contenidoGuia(rol: Rol, idioma: IdiomaApp): GuionGuia = when (idioma) {
    IdiomaApp.ESPANOL -> guionEspanol(rol)
    IdiomaApp.INGLES -> guionIngles(rol)
}

private fun guionEspanol(rol: Rol): GuionGuia = when (rol) {
    Rol.TRANSPORTISTA -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.USER_RESUMEN,
                "Tu jornada de hoy",
                "Aquí ves cuántos servicios tienes por revisar y cuántos te tocan hoy. Todo lo que ves queda guardado en tu teléfono."
            ),
            PasoGuia(
                ObjetivosGuia.USER_PROXIMO,
                "Tu próximo servicio",
                "Toca esta tarjeta para ver los detalles. Cuando llegues al punto de encuentro, podrás marcar que ya llegaste."
            ),
            PasoGuia(
                ObjetivosGuia.USER_SERVICIOS,
                "Todos tus servicios",
                "Con este botón ves la lista completa y puedes confirmar o rechazar lo que te asignen."
            ),
            PasoGuia(
                ObjetivosGuia.USER_AGENDA,
                "Tu disponibilidad",
                "Aquí avisas los días en que no podrás trabajar. Hazlo con al menos 7 días de anticipación."
            )
        )
    )

    Rol.GUIA -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.USER_RESUMEN,
                "Tu jornada de hoy",
                "Aquí ves cuántos tours guiados tienes por revisar y cuántos te tocan hoy. Todo lo que ves queda guardado en tu teléfono."
            ),
            PasoGuia(
                ObjetivosGuia.USER_PROXIMO,
                "Tu próximo tour",
                "Toca esta tarjeta para ver los detalles. Cuando llegues al punto de encuentro con los pasajeros, podrás marcar que ya llegaste."
            ),
            PasoGuia(
                ObjetivosGuia.USER_SERVICIOS,
                "Todos tus tours",
                "Con este botón ves la lista completa y puedes confirmar o rechazar lo que te asignen."
            ),
            PasoGuia(
                ObjetivosGuia.USER_AGENDA,
                "Tu disponibilidad",
                "Aquí avisas los días en que no podrás trabajar. Hazlo con al menos 7 días de anticipación."
            )
        )
    )

    Rol.COORDINADOR -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.COORD_RESUMEN,
                "El resumen del día",
                "Aquí ves cuántos servicios esperan respuesta, cuántos están confirmados y cuántos fueron rechazados."
            ),
            PasoGuia(
                ObjetivosGuia.COORD_SERVICIOS,
                "Todos los servicios",
                "Con este botón revisas la lista completa y entras al detalle de cada servicio."
            ),
            PasoGuia(
                ObjetivosGuia.COORD_EQUIPO,
                "Tu equipo",
                "Aquí ves quién está disponible ahora. Toca «Ver equipo completo» para revisar a cada persona."
            ),
            PasoGuia(
                ObjetivosGuia.COORD_SYNC,
                "Mantén todo al día",
                "Cuando tengas señal, toca este botón para actualizar los servicios. Si no hay señal, tus datos quedan guardados aquí y se envían solos al volver."
            )
        )
    )
    Rol.PASAJERO -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.USER_RESUMEN,
                "Bienvenido",
                "Este es un servicio de solo lectura. Tu rol es pasajero."
            ),
            PasoGuia(
                ObjetivosGuia.USER_PROXIMO,
                "Tu próximo servicio",
                "Toca esta tarjeta para ver los detalles. Cuando llegues al punto de encuentro, podrás marcar que ya llegaste."
            ),
            PasoGuia(
                ObjetivosGuia.USER_SERVICIOS,
                "Todos tus servicios",
                "Con este botón ves la lista completa y puedes confirmar o rechazar lo que te asignan."
            )
        )
    )
}

private fun guionIngles(rol: Rol): GuionGuia = when (rol) {
    Rol.TRANSPORTISTA -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.USER_RESUMEN,
                "Your day",
                "Here you can see how many services need your review and how many are yours today. Everything you see is saved on your phone."
            ),
            PasoGuia(
                ObjetivosGuia.USER_PROXIMO,
                "Your next service",
                "Tap this card to see the details. When you arrive at the meeting point, you can mark that you have arrived."
            ),
            PasoGuia(
                ObjetivosGuia.USER_SERVICIOS,
                "All your services",
                "Use this button to see the full list and confirm or decline what you are assigned."
            ),
            PasoGuia(
                ObjetivosGuia.USER_AGENDA,
                "Your availability",
                "Here you let us know the days you cannot work. Please do it at least 7 days in advance."
            )
        )
    )

    Rol.GUIA -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.USER_RESUMEN,
                "Your day",
                "Here you can see how many guided tours need your review and how many are yours today. Everything you see is saved on your phone."
            ),
            PasoGuia(
                ObjetivosGuia.USER_PROXIMO,
                "Your next tour",
                "Tap this card to see the details. When you arrive at the meeting point with the passengers, you can mark that you have arrived."
            ),
            PasoGuia(
                ObjetivosGuia.USER_SERVICIOS,
                "All your tours",
                "Use this button to see the full list and confirm or decline what you are assigned."
            ),
            PasoGuia(
                ObjetivosGuia.USER_AGENDA,
                "Your availability",
                "Here you let us know the days you cannot work. Please do it at least 7 days in advance."
            )
        )
    )

    Rol.COORDINADOR -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.COORD_RESUMEN,
                "Today's summary",
                "Here you can see how many services are waiting for a reply, how many are confirmed and how many were declined."
            ),
            PasoGuia(
                ObjetivosGuia.COORD_SERVICIOS,
                "All services",
                "Use this button to review the full list and open each service's details."
            ),
            PasoGuia(
                ObjetivosGuia.COORD_EQUIPO,
                "Your team",
                "Here you can see who is available now. Tap «View full team» to check each person."
            ),
            PasoGuia(
                ObjetivosGuia.COORD_SYNC,
                "Keep everything up to date",
                "When you have signal, tap this button to update services. If there is no signal, your data stays saved here and is sent automatically when the signal returns."
            )
        )
    )
    Rol.PASAJERO -> GuionGuia(
        rol,
        listOf(
            PasoGuia(
                ObjetivosGuia.USER_RESUMEN,
                "Welcome",
                "This is a read-only service. Your role is passenger."
            ),
            PasoGuia(
                ObjetivosGuia.USER_PROXIMO,
                "Your next service",
                "Tap this card to see the details. When you arrive at the meeting point, you can mark that you have arrived."
            ),
            PasoGuia(
                ObjetivosGuia.USER_SERVICIOS,
                "All your services",
                "Use this button to see the full list and confirm or decline what you are assigned."
            )
        )
    )
}
