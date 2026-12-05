package cl.apiavengers.lince.backend.db

import cl.apiavengers.lince.backend.Config
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

object Db {
    init {
        Class.forName("org.sqlite.JDBC")
    }

    fun inicializar() {
        File(Config.rutaDb).absoluteFile.parentFile?.mkdirs()
        usar { conexion ->
            // Migración segura: solo agrega columnas que falten
            conexion.migrarColumnasHitos()
            Esquema.ddl.forEach { sql ->
                conexion.createStatement().use { it.execute(sql) }
            }
            // Vuelve a ejecutar DDL para que cree la tabla si no existía
            // (las columnas nuevas ya habrán sido añadidas si faltaban)
            Semilla.aplicar(conexion)
        }
    }

    fun Connection.migrarColumnasHitos() {
        // Obtener nombres de columnas existentes usando createStatement
        val columnasExistentes = mutableSetOf<String>()
        createStatement().use { st ->
            st.executeQuery("PRAGMA table_info(hitos)").use { rs ->
                while (rs.next()) {
                    columnasExistentes.add(rs.getString("name")?.lowercase() ?: "")
                }
            }
        }

        // En una base nueva, hitos todavía no existe; el DDL la creará después.
        if (columnasExistentes.isEmpty()) return

        // Columnas nuevas que pueden faltar
        val necesarias = mutableListOf(
            "evento_cliente_id",
            "capturado_en",
            "origen_offline",
            "estado_revision",
            "motivos_revision",
            "revisado_por",
            "revisado_en",
            "nota_revision"
        )

        // Agregar solo las que no existen
        necesarias.filter { !columnasExistentes.contains(it) }.forEach { col ->
            when (col) {
                "origen_offline" -> createStatement().use { it.execute("ALTER TABLE hitos ADD COLUMN origen_offline INTEGER NOT NULL DEFAULT 0") }
                "estado_revision" -> createStatement().use { it.execute("ALTER TABLE hitos ADD COLUMN estado_revision TEXT NOT NULL DEFAULT 'OK'") }
                else -> createStatement().use { it.execute("ALTER TABLE hitos ADD COLUMN $col TEXT") }
            }
        }
    }

    fun <T> usar(bloque: (Connection) -> T): T =
        DriverManager.getConnection("jdbc:sqlite:${Config.rutaDb}").use { conexion ->
            conexion.createStatement().use { it.execute("PRAGMA foreign_keys = ON") }
            conexion.createStatement().use { it.execute("PRAGMA journal_mode = WAL") }
            bloque(conexion)
        }
}

fun Connection.actualizar(sql: String, vararg parametros: Any?): Int =
    prepareStatement(sql).use { sentencia ->
        parametros.forEachIndexed { indice, valor ->
            sentencia.setObject(indice + 1, valor)
        }
        sentencia.executeUpdate()
    }

fun <T> Connection.consultar(
    sql: String,
    vararg parametros: Any?,
    mapa: (ResultSet) -> T
): List<T> = prepareStatement(sql).use { sentencia ->
    parametros.forEachIndexed { indice, valor ->
        sentencia.setObject(indice + 1, valor)
    }
    sentencia.executeQuery().use { filas ->
        buildList {
            while (filas.next()) add(mapa(filas))
        }
    }
}

fun <T> Connection.consultarUno(
    sql: String,
    vararg parametros: Any?,
    mapa: (ResultSet) -> T
): T? = consultar(sql, *parametros, mapa = mapa).firstOrNull()
