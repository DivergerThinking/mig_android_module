package com.diverger.mig_android_sdk.network

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response

/** Logs method + path + status only. Bodies, queries and headers carry PII/credentials. */
internal class StatusLoggingInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        runCatching { Log.d(TAG, "${request.method} ${request.url.encodedPath} ${response.code}") }
        return response
    }

    private companion object {
        const val TAG = "MIGNetwork"
    }
}
