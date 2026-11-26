package com.diverger.mig_android_sdk.network

import android.content.Context
import coil.ImageLoader
import com.diverger.mig_android_sdk.auth.MigSessionManager
import com.diverger.mig_android_sdk.support.EnvironmentManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Single HTTP stack of the SDK: one OkHttp client (standard TLS validation), one private cookie
 * jar holding the member session, and the interceptors of the gateway contract.
 * Every Retrofit service and image request must go through here.
 */
internal object MigHttp {
    val cookieJar = MigCookieJar()

    /** Without session renewal: used to open the session itself. */
    private val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(GatewayRequestInterceptor { EnvironmentManager.getOrigin() })
            .addInterceptor(GatewayWriteInterceptor())
            .addInterceptor(RateLimitInterceptor())
            .addInterceptor(StatusLoggingInterceptor())
            .build()
    }

    val session: MigSessionManager by lazy {
        MigSessionManager(HttpSessionEndpoint(baseClient, EnvironmentManager::getSessionUrl))
    }

    val client: OkHttpClient by lazy {
        baseClient.newBuilder()
            .apply { interceptors().add(1, SessionRenewInterceptor(session)) }
            .build()
    }

    fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Volatile
    private var imageLoader: ImageLoader? = null

    /** Coil loader sharing the session cookie (some assets are private). */
    fun imageLoader(context: Context): ImageLoader = imageLoader ?: synchronized(this) {
        imageLoader ?: ImageLoader.Builder(context.applicationContext)
            .okHttpClient(client)
            .build()
            .also { imageLoader = it }
    }

    /** Forget the current member (new launch, environment change). */
    fun reset() {
        cookieJar.clear()
        session.clear()
    }
}
