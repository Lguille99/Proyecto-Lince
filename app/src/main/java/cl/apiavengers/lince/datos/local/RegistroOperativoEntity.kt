package cl.apiavengers.lince.datos.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "registros_operativos")
data class RegistroOperativoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val servicioId: String,
    val tipo: String,
    val categoria: String,
    val descripcion: String,
    val estado: String,
    val autorId: String,
    val autorNombre: String,
    val autorRol: String,
    val fechaHora: String,
    val evidencia: String? = null,
    val datos: String = ""
)

@Dao
interface RegistroOperativoDao {
    @Insert
    fun insertar(registro: RegistroOperativoEntity): Long

    @Query("SELECT * FROM registros_operativos ORDER BY fechaHora DESC, id DESC")
    fun listar(): List<RegistroOperativoEntity>

    @Query("SELECT * FROM registros_operativos WHERE servicioId = :servicioId ORDER BY fechaHora ASC, id ASC")
    fun listarDe(servicioId: String): List<RegistroOperativoEntity>
}
