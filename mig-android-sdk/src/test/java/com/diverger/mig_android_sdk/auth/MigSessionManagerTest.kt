package com.diverger.mig_android_sdk.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MigSessionManagerTest {
    private val profile = SessionProfile(id = "user-1")

    private class ScriptedEndpoint(vararg results: SessionOpenResult) : SessionEndpoint {
        private val queue = ArrayDeque(results.toList())
        val tokens = mutableListOf<String>()
        override fun open(idToken: String): SessionOpenResult {
            tokens += idToken
            return queue.removeFirstOrNull() ?: SessionOpenResult.Success(SessionProfile(id = "user-1"))
        }
    }

    private fun countingProvider(counter: AtomicInteger, token: String = "fresh") =
        MIGIdTokenProvider { forceRefresh ->
            assertTrue("renewal must force a fresh token", forceRefresh)
            counter.incrementAndGet()
            token
        }

    @Test
    fun `establish opens the session and bumps the generation`() {
        val endpoint = ScriptedEndpoint()
        val manager = MigSessionManager(endpoint)

        val result = manager.establish("initial")

        assertEquals(profile, result)
        assertEquals(listOf("initial"), endpoint.tokens)
        assertEquals(1, manager.generation)
    }

    @Test
    fun `establish rethrows the mapped server error`() {
        val manager = MigSessionManager(ScriptedEndpoint(SessionOpenResult.Failure(MIGAuthError.IdentityLinkRequired)))
        try {
            manager.establish("initial")
            fail("expected IdentityLinkRequired")
        } catch (error: MIGAuthError) {
            assertEquals(MIGAuthError.IdentityLinkRequired, error)
        }
    }

    @Test
    fun `blank token is a session expired error without calling the server`() {
        val endpoint = ScriptedEndpoint()
        try {
            MigSessionManager(endpoint).establish(" ")
            fail("expected SessionExpired")
        } catch (error: MIGAuthError) {
            assertEquals(MIGAuthError.SessionExpired, error)
        }
        assertTrue(endpoint.tokens.isEmpty())
    }

    @Test
    fun `renew asks the host once and reopens the session`() {
        val calls = AtomicInteger()
        val endpoint = ScriptedEndpoint()
        val manager = MigSessionManager(endpoint).apply { provider = countingProvider(calls) }
        manager.establish("initial")
        val seen = manager.generation

        assertTrue(manager.renew(seen))
        assertEquals(1, calls.get())
        assertEquals(listOf("initial", "fresh"), endpoint.tokens)
        assertEquals(seen + 1, manager.generation)
    }

    @Test
    fun `a caller that saw an old generation reuses the session renewed by another one`() {
        val calls = AtomicInteger()
        val manager = MigSessionManager(ScriptedEndpoint()).apply { provider = countingProvider(calls) }
        manager.establish("initial")
        val seen = manager.generation

        assertTrue(manager.renew(seen))
        assertTrue(manager.renew(seen))

        assertEquals(1, calls.get())
    }

    @Test
    fun `concurrent 401s trigger a single renewal`() {
        val calls = AtomicInteger()
        val manager = MigSessionManager(ScriptedEndpoint()).apply { provider = countingProvider(calls) }
        manager.establish("initial")
        val seen = manager.generation
        val pool = Executors.newFixedThreadPool(8)
        val start = CountDownLatch(1)
        val results = (1..8).map { pool.submit<Boolean> { start.await(); manager.renew(seen) } }

        start.countDown()

        assertTrue(results.all { it.get(5, TimeUnit.SECONDS) })
        assertEquals(1, calls.get())
        pool.shutdownNow()
    }

    @Test
    fun `provider failure ends the session as expired`() {
        val manager = MigSessionManager(ScriptedEndpoint()).apply {
            provider = MIGIdTokenProvider { throw IllegalStateException("MSAL needs interaction") }
        }
        manager.establish("initial")

        assertFalse(manager.renew(manager.generation))
        assertEquals(MIGAuthError.SessionExpired, manager.failure.value)
    }

    @Test
    fun `missing provider ends the session as expired`() {
        val manager = MigSessionManager(ScriptedEndpoint())
        manager.establish("initial")

        assertFalse(manager.renew(manager.generation))
        assertEquals(MIGAuthError.SessionExpired, manager.failure.value)
    }

    @Test
    fun `rejected renewal token ends the session`() {
        val manager = MigSessionManager(
            ScriptedEndpoint(
                SessionOpenResult.Success(SessionProfile(id = "user-1")),
                SessionOpenResult.Failure(MIGAuthError.SessionExpired),
            ),
        ).apply { provider = countingProvider(AtomicInteger()) }
        manager.establish("initial")

        assertFalse(manager.renew(manager.generation))
        assertEquals(MIGAuthError.SessionExpired, manager.failure.value)
    }

    @Test
    fun `transient server error fails the renewal but keeps the module alive`() {
        val manager = MigSessionManager(
            ScriptedEndpoint(
                SessionOpenResult.Success(SessionProfile(id = "user-1")),
                SessionOpenResult.Failure(MIGAuthError.ServiceUnavailable),
            ),
        ).apply { provider = countingProvider(AtomicInteger()) }
        manager.establish("initial")

        assertFalse(manager.renew(manager.generation))
        assertNull(manager.failure.value)
    }

    @Test
    fun `session is stale after 55 minutes`() {
        var now = 0L
        val manager = MigSessionManager(ScriptedEndpoint(), clock = { now })
        assertFalse("no session yet", manager.isStale())

        manager.establish("initial")
        now = MigSessionManager.STALE_AFTER_MS
        assertFalse(manager.isStale())

        now += 1
        assertTrue(manager.isStale())
    }
}
