package com.enos.enospte.data.network

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import com.google.gson.JsonObject

/** REST API strežnika informatikov, ki odčitke zapisuje v SQL bazo. */
interface ReadingApiService {
    @GET("api/users")
    suspend fun getUsers(): Response<List<ServerUser?>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ServerUser>

    @GET("api/reference-data")
    suspend fun getReferenceData(): Response<JsonObject>

    @POST("api/chip/deliveries")
    suspend fun postWoodchipDeliveries(
        @Body deliveries: List<ServerReadingChip>
    ): Response<ResponseBody>

    @POST("/api/inspections")
    suspend fun postInspections(
        @Body inspections: List<ServerReadingInspection>
    ): Response<ResponseBody>

    @POST("api/measures")
    suspend fun postReadings(
        @Body readings: List<ServerReading>
    ): Response<ResponseBody>

    companion object {
        /** Privzeti naslov strežnika (notranje omrežje ENOS); spremeni se v Nastavitvah. */
        const val DEFAULT_BASE_URL = "http://192.168.7.73:5000/"

        @Volatile
        private var cached: Pair<String, ReadingApiService>? = null

        /** Retrofit zahteva naslov s končno poševnico. */
        fun normalizeBaseUrl(url: String): String {
            val trimmed = url.trim()
            return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        }

        fun create(baseUrl: String): ReadingApiService {
            val url = normalizeBaseUrl(baseUrl)
            cached?.let { (cachedUrl, service) -> if (cachedUrl == url) return service }

            val service = Retrofit.Builder()
                .baseUrl(url)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ReadingApiService::class.java)

            cached = url to service
            return service
        }
    }
}
