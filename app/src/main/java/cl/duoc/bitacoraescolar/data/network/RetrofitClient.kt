package cl.duoc.bitacoraescolar.data.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // 10.0.2.2 apunta al localhost (127.0.0.1) de tu PC desde el emulador Android
    private const val BASE_URL = "http://10.0.2.2:8080/"

    val apiService: BitacoraApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BitacoraApiService::class.java)
    }
}