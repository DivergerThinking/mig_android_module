package com.diverger.mig_android_sdk.data

import com.diverger.mig_android_sdk.network.MigHttp

import com.diverger.mig_android_sdk.support.EnvironmentManager
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class AppParametersResponse(val data: AppParameters)

data class AppParameters(
    val id: Int,
    @SerializedName("reservesSingleLimit") val reservesSingleLimit: Int,
    @SerializedName("trainingsTeamLimit") val trainingsTeamLimit: Int,
    @SerializedName("teamNewsLimit") val teamNewsLimit: Int,
    @SerializedName("maxTeamPlayers") val maxTeamPlayers: Int
)

interface ParametersServiceApi {
    @GET("parameters")
    suspend fun getParameters(
    ): AppParametersResponse
}

object ParametersService {
    private val service: ParametersServiceApi by lazy {
        Retrofit.Builder()
            .client(MigHttp.client)
            .baseUrl(EnvironmentManager.getBaseUrl())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ParametersServiceApi::class.java)
    }

    suspend fun fetchParameters(): Result<AppParameters> {
        return withContext(Dispatchers.IO) {
            try {
                val response = service.getParameters()
                Result.success(response.data)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
