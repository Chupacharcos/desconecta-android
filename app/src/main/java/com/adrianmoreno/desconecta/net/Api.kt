package com.adrianmoreno.desconecta.net

import com.adrianmoreno.desconecta.BuildConfig
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/** Fila de uso que se envía al cerebro de IA (mismo formato que la demo web). */
data class UsageRow(val day: Int, val app: String, val minutes: Double)

data class AnalyzeRequest(
    val usage: List<UsageRow>,
    @SerializedName("target_dow") val targetDow: Int,
    @SerializedName("goal_reduction") val goalReduction: Double = 0.30,
    val limits: Map<String, Double>? = null,
)

data class AppForecast(
    val app: String,
    val category: String,
    @SerializedName("is_ocio") val isOcio: Boolean,
    @SerializedName("forecast_min") val forecastMin: Double,
    @SerializedName("limit_min") val limitMin: Double?,
    val crosses: Boolean,
    @SerializedName("cross_time") val crossTime: String,
    @SerializedName("adaptive_limit_min") val adaptiveLimitMin: Double?,
)

data class Trigger(val factor: String, val impact: Double)
data class Binge(val probability: Double, val level: String, val triggers: List<Trigger>)
data class Forecast(
    @SerializedName("total_min") val totalMin: Double,
    @SerializedName("ocio_total_min") val ocioTotalMin: Double,
)
data class Adaptive(
    @SerializedName("recent_ocio_avg") val recentOcioAvg: Double,
    @SerializedName("goal_ocio") val goalOcio: Double,
    @SerializedName("recommended_today") val recommendedToday: Double,
    val explanation: String,
)
data class AnalyzeResponse(
    @SerializedName("target_dow_name") val targetDowName: String,
    val forecast: Forecast,
    val binge: Binge,
    val adaptive: Adaptive,
    val apps: List<AppForecast>,
)

interface DesconectaApi {
    @POST("api/desconecta/analyze")
    suspend fun analyze(@Body body: AnalyzeRequest): AnalyzeResponse
}

object ApiClient {
    val api: DesconectaApi by lazy {
        val log = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .addInterceptor(log)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DesconectaApi::class.java)
    }
}
