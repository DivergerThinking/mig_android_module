package com.diverger.mig_android_sdk.data

import com.diverger.mig_android_sdk.network.MigHttp

import android.util.Log
import com.diverger.mig_android_sdk.support.EnvironmentManager
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.lang.Exception

// --------------------------- INTERFAZ API ---------------------------
interface WeekTimeApiService {
    @GET("gaming_space_week_times")
    suspend fun getWeekTimes(
        @Query("filter[value][_eq]") dayValue: Int,
        @Query("fields") fields: String = "*,times.gaming_space_times_id.time,times.gaming_space_times_id.id,times.gaming_space_times_id.value",
    ): WeekTimeResponse
}

// --------------------------- SERVICIO DE SEMANA ---------------------------
object WeekTimeService {
    private val BASE_URL = EnvironmentManager.getBaseUrl()

    private val api: WeekTimeApiService by lazy {
        Retrofit.Builder()
            .client(MigHttp.client)
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeekTimeApiService::class.java)
    }

    suspend fun fetchWeekTimeByDay(dayValue: Int): Result<List<GamingSpaceTime>> {
        return try {
            val response = withContext(Dispatchers.IO) {
                api.getWeekTimes(dayValue)
            }
            val times = response.data.flatMap { weekData ->
                weekData.times.map { it.gamingSpaceTime }
            }.sortedBy { it.time } // Sort chronologically by "HH:mm" string

            Result.success(times)
        } catch (e: Exception) {
            Log.e("WeekTimeService", "Error obteniendo horarios: ${e.message}")
            Result.failure(e)
        }
    }
}

// --------------------------- MODELOS DE RESPUESTA ---------------------------
data class WeekTimeResponse(
    val data: List<WeekData>
)

data class WeekData(
    val id: Int,
    val weekday: String,
    val value: Int,
    val times: List<GamingTime>
)

data class GamingTime(
    @SerializedName("gaming_space_times_id") val gamingSpaceTime: GamingSpaceTime
)