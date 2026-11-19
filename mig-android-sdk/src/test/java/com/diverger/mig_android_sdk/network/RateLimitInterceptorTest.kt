package com.diverger.mig_android_sdk.network

import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test

class RateLimitInterceptorTest {
    private val slept = mutableListOf<Long>()
    private val interceptor = RateLimitInterceptor(sleep = { slept += it })
    private val request = Request.Builder().url("https://webesports.madridingame.es/api/data/items/teams/").build()

    @Test
    fun `429 backs off progressively until success`() {
        val chain = FakeChain(request, ArrayDeque(listOf(429, 429, 200)))

        assertEquals(200, interceptor.intercept(chain).code)
        assertEquals(listOf(1_000L, 2_000L), slept)
    }

    @Test
    fun `gives up after three retries`() {
        val chain = FakeChain(request, ArrayDeque(listOf(429, 429, 429, 429, 200)))

        assertEquals(429, interceptor.intercept(chain).code)
        assertEquals(4, chain.sent.size)
        assertEquals(listOf(1_000L, 2_000L, 4_000L), slept)
    }
}
