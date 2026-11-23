package cl.duoc.bitacoraescolar.data.network

import retrofit2.Response
import retrofit2.http.*

interface BitacoraApiService {

    @GET("api/registros")
    suspend fun listarRegistros(): Response<List<RegistroDto>>

    @GET("api/registros/{id}")
    suspend fun obtenerRegistroPorId(@Path("id") id: Long): Response<RegistroDto>

    @POST("api/registros")
    suspend fun crearRegistro(@Body registro: RegistroDto): Response<RegistroDto>

    @PUT("api/registros/{id}")
    suspend fun actualizarRegistro(
        @Path("id") id: Long,
        @Body registro: RegistroDto
    ): Response<RegistroDto>

    @DELETE("api/registros/{id}")
    suspend fun eliminarRegistro(@Path("id") id: Long): Response<Unit>
}