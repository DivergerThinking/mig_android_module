package com.diverger.mig_android_sdk.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking

/** Exchanges an id_token for the web session cookie. Implemented over HTTP in production. */
internal fun interface SessionEndpoint {
    fun open(idToken: String): SessionOpenResult
}

internal sealed class SessionOpenResult {
    data class Success(val profile: SessionProfile) : SessionOpenResult()
    data class Failure(val error: MIGAuthError) : SessionOpenResult()
}

/**
 * Owns the member web session (`ingame-member-session` cookie, 1 h TTL).
 *
 * Renewal is single-flight: every request records [generation] before being sent; when several
 * of them get a 401 at once, only the first one asks the host for a new id_token and the rest
 * just retry with the session it created.
 */
internal class MigSessionManager(
    private val endpoint: SessionEndpoint,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    @Volatile
    var provider: MIGIdTokenProvider? = null

    @Volatile
    var generation: Long = 0
        private set

    @Volatile
    private var establishedAt: Long = 0

    @Volatile
    private var hasSession = false

    private val lock = Any()

    private val _failure = MutableStateFlow<MIGAuthError?>(null)

    /** Set when the session is lost for good (host could not provide a valid token). */
    val failure: StateFlow<MIGAuthError?> = _failure.asStateFlow()

    /** Opens a session with [idToken]. Throws [MIGAuthError] on failure. */
    fun establish(idToken: String): SessionProfile = synchronized(lock) {
        if (idToken.isBlank()) throw MIGAuthError.SessionExpired
        when (val result = endpoint.open(idToken)) {
            is SessionOpenResult.Success -> {
                generation += 1
                establishedAt = clock()
                hasSession = true
                _failure.value = null
                result.profile
            }
            is SessionOpenResult.Failure -> throw result.error
        }
    }

    /**
     * Asks the host for a fresh id_token and reopens the session, unless another caller already
     * did it after [seenGeneration]. Returns `true` when a valid session is available.
     */
    fun renew(seenGeneration: Long): Boolean = synchronized(lock) {
        if (generation != seenGeneration && hasSession) return true
        val currentProvider = provider ?: return fail(MIGAuthError.SessionExpired)
        val token = try {
            runBlocking { currentProvider.getIdToken(forceRefresh = true) }
        } catch (_: Exception) {
            return fail(MIGAuthError.SessionExpired)
        }
        return try {
            establish(token)
            true
        } catch (error: MIGAuthError) {
            // Only a definitive rejection ends the session; network errors may recover on retry.
            if (error.isRetryable) false else fail(error)
        }
    }

    /** The server session lasts 1 h; renew a bit earlier to avoid a failed request. */
    fun isStale(): Boolean = hasSession && clock() - establishedAt > STALE_AFTER_MS

    fun clear() = synchronized(lock) {
        hasSession = false
        establishedAt = 0
        generation += 1
        _failure.value = null
    }

    private fun fail(error: MIGAuthError): Boolean {
        _failure.value = error
        return false
    }

    companion object {
        const val STALE_AFTER_MS = 55 * 60 * 1000L
    }
}
