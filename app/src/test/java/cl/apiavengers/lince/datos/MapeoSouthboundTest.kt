package cl.apiavengers.lince.datos

import cl.apiavengers.lince.datos.southbound.CacheSouthboundDao
import cl.apiavengers.lince.datos.southbound.ClienteSouthbound
import cl.apiavengers.lince.datos.southbound.ConsultaSouthbound
import cl.apiavengers.lince.datos.southbound.RespuestaHttp
import cl.apiavengers.lince.datos.southbound.TransporteSouthbound
import cl.apiavengers.lince.datos.southbound.cargarDatosApi
import cl.apiavengers.lince.modelo.EstadoServicio
import cl.apiavengers.lince.modelo.Rol
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class MapeoSouthboundTest {
    private fun recurso(nombre: String) = javaClass.getResource("/southbound/$nombre")!!.readText()

    private fun unaPagina(nombre: String): String {
        val objeto = JSONObject(recurso(nombre))
        objeto.getJSONObject("meta").put("totalPages", 1)
        return objeto.toString()
    }

    private val transportistas = """
        {"data":[
        {"id":1,"codigo":"TRA-001","nombre":"Catalina Ibáñez Campos","oficina":{"codigo":"SCL","nombre":"Santiago"},"vehiculos":[{"id":1,"patente":"ZZ-1001","tipo":"SEDAN","capacidad":3}],"evaluacionPromedio":4.5,"fechaIngreso":"2022-01-01","activo":true},
        {"id":24,"codigo":"TRA-024","nombre":"Catalina Pizarro Peña","oficina":{"codigo":"SCL","nombre":"Santiago"},"vehiculos":[{"id":29,"patente":"ZZ-1029","tipo":"SEDAN","capacidad":3}],"evaluacionPromedio":4.2,"fechaIngreso":"2022-01-01","activo":true}
        ],"meta":{"page":1,"pageSize":2,"total":2,"totalPages":1}}
    """.trimIndent()

    private class CacheFalsa : CacheSouthboundDao {
        private val datos = mutableMapOf<String, ConsultaSouthbound>()
        override fun leer(ruta: String): ConsultaSouthbound? = datos[ruta]
        override fun guardar(consulta: ConsultaSouthbound) {
            datos[consulta.ruta] = consulta
        }
    }

    private fun cliente(): ClienteSouthbound {
        val guias = unaPagina("guias.json")
        val servicios = unaPagina("servicios.json")
        val transporte = TransporteSouthbound { ruta, _ ->
            when {
                ruta.startsWith("/api/v1/guias") -> RespuestaHttp(200, guias)
                ruta.startsWith("/api/v1/transportistas") -> RespuestaHttp(200, transportistas)
                ruta.startsWith("/api/v1/servicios") -> RespuestaHttp(200, servicios)
                else -> RespuestaHttp(404, "")
            }
        }
        return ClienteSouthbound("clave", CacheFalsa(), transporte)
    }

    @Test fun reemplazaLosDatosDemoConElCatalogoDeLaApi() = runBlocking {
        val demo = DatosPrueba.usuarios.first { it.cuenta == "conductor.demo" }
        val datos = cargarDatosApi(cliente(), demo, LocalDate.of(2026, 9, 1))
        assertNotNull(datos)
        datos!!
        assertEquals("conductor.demo", datos.usuario.cuenta)
        assertEquals("TRA-001", datos.usuario.id)
        assertEquals("Catalina Ibáñez Campos", datos.usuario.nombre)
        assertEquals(Rol.TRANSPORTISTA, datos.usuario.rol)
        assertEquals(2, datos.servicios.size)
        val servicio = datos.servicios.first()
        assertEquals("SRV-000001", servicio.id)
        assertEquals("TRA-001", servicio.asignadoA)
        assertEquals("CF", servicio.statusPL)
        assertEquals("Andino Viajes (Demo)", servicio.cliente)
        assertEquals(EstadoServicio.CONFIRMADA, servicio.estado)
        assertEquals(2, servicio.pasajeros)
        assertEquals("Catalina Ibáñez Campos", datos.equipo.first { it.id == "TRA-001" }.nombre)
        assertEquals("conductor2.demo", datos.equipo.first { it.id == "TRA-024" }.cuenta)
        assertEquals(datos.equipo.size, datos.resumen.personasEquipo)
    }

    @Test fun elGuiaDemoSeVinculaAlGuiaDeLaApi() = runBlocking {
        val demo = DatosPrueba.usuarios.first { it.cuenta == "guia.demo" }
        val datos = cargarDatosApi(cliente(), demo, LocalDate.of(2026, 9, 1))
        assertNotNull(datos)
        assertEquals("GUI-017", datos!!.usuario.id)
        assertEquals("guia.demo", datos.usuario.cuenta)
        assertEquals(Rol.GUIA, datos.usuario.rol)
        assertEquals("Álvaro Figueroa Molina", datos.usuario.nombre)
    }
}
