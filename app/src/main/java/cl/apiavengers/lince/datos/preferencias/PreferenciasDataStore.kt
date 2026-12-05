package cl.apiavengers.lince.datos.preferencias

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.linceDataStore by preferencesDataStore(name = "lince_preferencias")

class PreferenciasDataStore(context: Context) {
    private val datos = context.applicationContext.linceDataStore

    val modoTema: Flow<String?> = datos.data.map { it[CLAVE_MODO_TEMA] }
    val idioma: Flow<String?> = datos.data.map { it[CLAVE_IDIOMA] }
    val ultimaSincronizacion: Flow<String?> = datos.data.map { it[CLAVE_ULTIMA_SINCRONIZACION] }
    val token: Flow<String?> = datos.data.map { it[CLAVE_TOKEN] }
    val usuarioId: Flow<String?> = datos.data.map { it[CLAVE_USUARIO_ID] }

    suspend fun fijarModoTema(valor: String) {
        datos.edit { it[CLAVE_MODO_TEMA] = valor }
    }

    suspend fun fijarIdioma(valor: String) {
        datos.edit { it[CLAVE_IDIOMA] = valor }
    }

    suspend fun fijarUltimaSincronizacion(valor: String) {
        datos.edit { it[CLAVE_ULTIMA_SINCRONIZACION] = valor }
    }

    suspend fun fijarToken(valor: String?) {
        datos.edit {
            if (valor == null) it.remove(CLAVE_TOKEN) else it[CLAVE_TOKEN] = valor
        }
    }

    suspend fun fijarUsuarioId(valor: String?) {
        datos.edit {
            if (valor == null) it.remove(CLAVE_USUARIO_ID) else it[CLAVE_USUARIO_ID] = valor
        }
    }

    suspend fun limpiarSesion() {
        datos.edit {
            it.remove(CLAVE_TOKEN)
            it.remove(CLAVE_USUARIO_ID)
        }
    }

    suspend fun tutorialVisto(clave: String): Boolean =
        datos.data.map { it[booleanPreferencesKey(clave)] ?: false }.first()

    suspend fun fijarTutorialVisto(clave: String, valor: Boolean) {
        datos.edit { it[booleanPreferencesKey(clave)] = valor }
    }

    suspend fun registrarLlegadaConRevision(servicioId: String, motivo: String) {
        datos.edit { set -> set[CLAVE_LLEGADAS_REVISION] = (set[CLAVE_LLEGADAS_REVISION] ?: emptySet()) + ("$servicioId:$motivo") }
    }

    suspend fun listarLlegadasPendientes(): List<Pair<String, String>> {
        val pares = datos.data.first()[CLAVE_LLEGADAS_REVISION] ?: emptySet()
        return pares.map { val (id, motivo) = it.split(":", limit = 2); Pair(id, motivo) }
    }

    suspend fun obtenerConteoLlegadasPendientes(): Int = listarLlegadasPendientes().size

    suspend fun limpiarLlegadaConRevision(servicioId: String) {
        val actuales = datos.data.first()[CLAVE_LLEGADAS_REVISION] ?: emptySet()
        val sinEste = actuales.filter { !it.startsWith(servicioId + ":") }.toSet()
        datos.edit { it[CLAVE_LLEGADAS_REVISION] = sinEste }
    }

    suspend fun limpiarTodasLasLlegadasPendientes() {
        datos.edit { it[CLAVE_LLEGADAS_REVISION] = emptySet() }
    }

    private companion object {
        val CLAVE_MODO_TEMA = stringPreferencesKey("modo_tema")
        val CLAVE_IDIOMA = stringPreferencesKey("idioma")
        val CLAVE_ULTIMA_SINCRONIZACION = stringPreferencesKey("ultima_sincronizacion")
        val CLAVE_TOKEN = stringPreferencesKey("token_sesion")
        val CLAVE_USUARIO_ID = stringPreferencesKey("usuario_id_sesion")
        val CLAVE_LLEGADAS_REVISION = stringSetPreferencesKey("llegadas_revision")
    }
}

object Preferencias {
    @Volatile private var instancia: PreferenciasDataStore? = null

    fun obtener(context: Context): PreferenciasDataStore = instancia ?: synchronized(this) {
        instancia ?: PreferenciasDataStore(context.applicationContext).also { instancia = it }
    }
}
