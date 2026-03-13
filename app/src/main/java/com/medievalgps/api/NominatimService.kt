package com.medievalgps.api

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class NominatimResult(
    val neighbourhood: String,
    val suburb: String,
    val city: String,
    val county: String,
    val country: String,
    val displayName: String
)

private data class NominatimResponse(
    @SerializedName("display_name") val displayName: String,
    val address: NominatimAddress
)

private data class NominatimAddress(
    val neighbourhood: String?,
    val quarter: String?,
    val suburb: String?,
    val city: String?,
    val town: String?,
    val village: String?,
    val county: String?,
    val state: String?,
    val country: String?
)

private interface NominatimApi {
    @GET("reverse")
    suspend fun reverse(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "json",
        @Query("zoom") zoom: Int = 16,
        @Query("addressdetails") addressdetails: Int = 1
    ): NominatimResponse
}

object NominatimService {

    private val api: NominatimApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "MedievalGPS/1.0 (Android; contact@medievalgps.app)")
                    .build()
                chain.proceed(request)
            }
            .build()

        Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NominatimApi::class.java)
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): NominatimResult? {
        return try {
            val response = api.reverse(latitude, longitude)
            val addr = response.address
            NominatimResult(
                neighbourhood = addr.neighbourhood ?: addr.quarter ?: "",
                suburb = addr.suburb ?: "",
                city = addr.city ?: addr.town ?: addr.village ?: "",
                county = addr.county ?: addr.state ?: "",
                country = addr.country ?: "",
                displayName = response.displayName
            )
        } catch (e: Exception) {
            null
        }
    }
}
