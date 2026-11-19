package com.diverger.mig_android_sdk.network

import okhttp3.Interceptor
import okhttp3.Response

/** 429 → progressive backoff (1 s, 2 s, 4 s), then hand the 429 to the caller. */
internal class RateLimitInterceptor(
    private val sleep: (Long) -> Unit = Thread::sleep,
    private val delaysMs: List<Long> = listOf(1_000, 2_000, 4_000),
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        for (delay in delaysMs) {
            if (response.code != 429) return response
            response.close()
            sleep(delay)
            response = chain.proceed(chain.request())
        }
        return response
    }
}
