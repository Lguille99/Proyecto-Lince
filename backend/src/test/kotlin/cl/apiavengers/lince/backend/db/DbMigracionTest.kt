package cl.apiavengers.lince.backend.db

import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertTrue

class DbMigracionTest {
    @Test
    fun `inicializacion de esquema vacio crea hitos sin migrarla antes`() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conexion ->
            with(Db) { conexion.migrarColumnasHitos() }
            Esquema.ddl.forEach { sql ->
                conexion.createStatement().use { it.execute(sql) }
            }

            val columnas = mutableSetOf<String>()
            conexion.createStatement().use { st ->
                st.executeQuery("PRAGMA table_info(hitos)").use { rs ->
                    while (rs.next()) columnas += rs.getString("name").lowercase()
                }
            }

            assertTrue("evento_cliente_id" in columnas)
        }
    }
}
