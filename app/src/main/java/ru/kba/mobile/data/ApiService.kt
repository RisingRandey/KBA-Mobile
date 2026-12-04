package ru.kba.mobile.data

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface KbaApi {
    @POST("check_auth/")
    suspend fun login(@Body body: Map<String, String>): AuthResponse

    @GET("video_analytics_cctv_paginatios/")
    suspend fun stores(
        @Query("page") page: Int,
        @Query("size") size: Int
    ): StorePage

    @GET("analytics/cctv_screenshots_latest/{store}/")
    suspend fun screenshots(@Path("store") store: String): List<ScreenshotDto>
}

object ApiFactory {
    private const val BASE_URL = "https://kba.krasnoe-beloe.ru:1082/api/"

    fun create(authStore: AuthStore): KbaApi {
        val authInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Accept", "application/json")
                .apply {
                    authStore.authorizationHeader()?.let { header("Authorization", it) }
                }
                .build()
            chain.proceed(request)
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .build()
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KbaApi::class.java)
    }
}
