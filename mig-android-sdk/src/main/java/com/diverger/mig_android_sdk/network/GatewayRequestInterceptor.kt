package com.diverger.mig_android_sdk.network

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Adapts every request to the web gateway contract:
 * - `/api/...` paths end with `/` (otherwise Next.js answers 308, which OkHttp won't follow for POST);
 * - mutations carry `Origin: <web origin>` (otherwise 403 FORBIDDEN_ORIGIN);
 * - no `Authorization` header ever leaves the SDK (auth is the session cookie).
 */
internal class GatewayRequestInterceptor(private val origin: () -> String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(prepare(chain.request(), origin()))

    companion object {
        private val SAFE_METHODS = setOf("GET", "HEAD", "OPTIONS")

        fun prepare(request: Request, origin: String): Request {
            val builder = request.newBuilder().removeHeader("Authorization")
            val path = request.url.encodedPath
            if (path.startsWith("/api/") && !path.endsWith("/")) {
                builder.url(request.url.newBuilder().encodedPath("$path/").build())
            }
            if (request.method.uppercase() !in SAFE_METHODS) {
                builder.header("Origin", origin.trimEnd('/'))
            }
            return builder.build()
        }
    }
}
