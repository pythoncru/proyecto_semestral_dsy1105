package cl.duoc.bitacoraescolar.data.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface FeriadosApiService {
    @GET("api/v3/PublicHolidays/{year}/CL")
    suspend fun obtenerFeriados(
        @Path("year") year: Int = 2026
    ): Response<List<FeriadoDto>>
}