package cl.apiavengers.lince.datos.backend

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface BackendApi {
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequestBackend): Response<LoginResponseBackend>

    @POST("api/v1/hitos")
    suspend fun crearHito(
        @Header("Authorization") bearer: String,
        @Body request: HitoRequestBackend
    ): Response<HitoBackend>

    @POST("api/v1/hitos/check-in")
    suspend fun checkIn(
        @Header("Authorization") bearer: String,
        @Body request: CheckInRequestBackend
    ): Response<HitoBackend>

    @POST("api/v1/hitos/check-out")
    suspend fun checkOut(
        @Header("Authorization") bearer: String,
        @Body request: CheckOutRequestBackend
    ): Response<HitoBackend>

    @GET("api/v1/disponibilidad")
    suspend fun listarDisponibilidad(
        @Header("Authorization") bearer: String
    ): Response<List<DisponibilidadBackend>>

    @POST("api/v1/disponibilidad")
    suspend fun bloquearDisponibilidad(
        @Header("Authorization") bearer: String,
        @Body request: DisponibilidadRequestBackend
    ): Response<DisponibilidadBackend>

    @retrofit2.http.DELETE("api/v1/disponibilidad/{id}")
    suspend fun eliminarDisponibilidad(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): Response<Unit>

    @POST("api/v1/incidencias")
    suspend fun crearIncidencia(
        @Header("Authorization") bearer: String,
        @Body request: IncidenciaRequestBackend
    ): Response<IncidenciaBackend>

    @GET("api/v1/coordinacion/servicios/{servicioId}/ultima-posicion")
    suspend fun ultimaPosicion(
        @Header("Authorization") bearer: String,
        @Path("servicioId") servicioId: String
    ): Response<Any>

    @GET("api/v1/coordinacion/revisiones")
    suspend fun listarRevisiones(
        @Header("Authorization") bearer: String,
        @Query("estado") estado: String = "REQUIERE_REVISION",
        @Query("servicioId") servicioId: String? = null
    ): Response<List<HitoBackend>>

    @PATCH("api/v1/coordinacion/hitos/{hitoId}/revision")
    suspend fun resolverRevision(
        @Header("Authorization") bearer: String,
        @Path("hitoId") hitoId: String,
        @Body body: ResolverRevisionRequestBackend
    ): Response<HitoBackend>
}
