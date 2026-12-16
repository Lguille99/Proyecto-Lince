package cl.apiavengers.lince.datos.local

import cl.apiavengers.lince.modelo.RegistroOperativo
import cl.apiavengers.lince.modelo.TipoRegistro

class RepositorioRegistros(
    private val dao: RegistroOperativoDao
) {
    fun registrar(
        servicioId: String,
        tipo: TipoRegistro,
        categoria: String,
        descripcion: String,
        estado: String,
        autorId: String,
        autorNombre: String,
        autorRol: String,
        fechaHora: String,
        evidencia: String? = null,
        datos: String = ""
    ): RegistroOperativo {
        val entidad = RegistroOperativoEntity(
            servicioId = servicioId,
            tipo = tipo.name,
            categoria = categoria,
            descripcion = descripcion,
            estado = estado,
            autorId = autorId,
            autorNombre = autorNombre,
            autorRol = autorRol,
            fechaHora = fechaHora,
            evidencia = evidencia,
            datos = datos
        )
        val id = dao.insertar(entidad)
        return entidad.copy(id = id).aModelo()
    }

    fun listar(): List<RegistroOperativo> = dao.listar().map { it.aModelo() }

    fun listarDe(servicioId: String): List<RegistroOperativo> =
        dao.listarDe(servicioId).map { it.aModelo() }
}

private fun RegistroOperativoEntity.aModelo(): RegistroOperativo = RegistroOperativo(
    id = id,
    servicioId = servicioId,
    tipo = runCatching { TipoRegistro.valueOf(tipo) }.getOrDefault(TipoRegistro.BITACORA),
    categoria = categoria,
    descripcion = descripcion,
    estado = estado,
    autorNombre = autorNombre,
    autorRol = autorRol,
    fechaHora = fechaHora,
    evidencia = evidencia,
    datos = datos
)
