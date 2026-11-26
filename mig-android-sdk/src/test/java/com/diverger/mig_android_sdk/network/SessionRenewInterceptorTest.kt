package com.diverger.mig_android_sdk.network

import com.diverger.mig_android_sdk.auth.MIGIdTokenProvider
import com.diverger.mig_android_sdk.auth.MigSessionManager
import com.diverger.mig_android_sdk.auth.SessionOpenResult
import com.diverger.mig_android_sdk.auth.SessionProfile
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class SessionRenewInterceptorTest {
    private val renewals = AtomicInteger()
    private val opened = AtomicInteger()
    private val session = MigSessionManager({ opened.incrementAndGet(); SessionOpenResult.Success(SessionProfile(id = "u")) }).apply {
        provider = MIGIdTokenProvider { renewals.incrementAndGet(); "fresh" }
        establish("initial")
    }
    private val interceptor = SessionRenewInterceptor(session)
    private fun request(path: String) = Request.Builder().url("https://webesports.madridingame.es$path").build()

    @Test
    fun `401 renews once and replays once`() {
        val chain = FakeChain(request("/api/data/items/trainings/"), ArrayDeque(listOf(401, 200)))

        val response = interceptor.intercept(chain)

        assertEquals(200, response.code)
        assertEquals(2, chain.sent.size)
        assertEquals(1, renewals.get())
    }

    @Test
    fun `a second 401 is returned without looping`() {
        val chain = FakeChain(request("/api/data/items/trainings/"), ArrayDeque(listOf(401, 401, 401)))

        val response = interceptor.intercept(chain)

        assertEquals(401, response.code)
        assertEquals(2, chain.sent.size)
        assertEquals(1, renewals.get())
    }

    @Test
    fun `403 with a lost session renews and replays`() {
        // data 403 → session probe 401 → renewal → replay 200
        val chain = FakeChain(request("/api/data/items/trainings/"), ArrayDeque(listOf(403, 401, 200)))

        val response = interceptor.intercept(chain)

        assertEquals(200, response.code)
        assertEquals(listOf("/api/data/items/trainings/", "/api/member/session/", "/api/data/items/trainings/"), chain.sent.map { it.url.encodedPath })
        assertEquals(1, renewals.get())
    }

    @Test
    fun `403 with a valid session is a real forbidden`() {
        // data 403 → session probe 200 → no renewal
        val chain = FakeChain(request("/api/data/items/trainings/"), ArrayDeque(listOf(403, 200)))

        assertEquals(403, interceptor.intercept(chain).code)
        assertEquals(2, chain.sent.size)
        assertEquals(0, renewals.get())
    }

    @Test
    fun `other errors pass through`() {
        for (code in listOf(200, 409, 500)) {
            val chain = FakeChain(request("/api/data/items/trainings/"), ArrayDeque(listOf(code)))
            assertEquals(code, interceptor.intercept(chain).code)
            assertEquals(1, chain.sent.size)
        }
        assertEquals(0, renewals.get())
    }

    @Test
    fun `the session endpoint itself is never renewed`() {
        val chain = FakeChain(request("/api/member/session/"), ArrayDeque(listOf(401)))

        assertEquals(401, interceptor.intercept(chain).code)
        assertEquals(0, renewals.get())
    }
}
