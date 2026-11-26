package com.diverger.mig_android_sdk.network

import com.diverger.mig_android_sdk.auth.MigSessionManager
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Lost session → ask the host for a new id_token, reopen the session once and replay the request once.
 * Never loops: a second failure is returned to the caller as is.
 *
 * The gateway treats a data call without a valid session as anonymous and answers **403**, not 401.
 * So a 403 is checked against `GET /api/member/session/`: only if that says 401 is the session renewed;
 * otherwise it is a genuine "forbidden" and goes back to the caller.
 * Also renews proactively when the session is close to its 1 h expiry.
 */
internal class SessionRenewInterceptor(private val session: MigSessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath.startsWith(SESSION_PATH)) return chain.proceed(request)

        if (session.isStale()) session.renew(session.generation)

        val generation = session.generation
        val response = chain.proceed(request)
        val lost = when (response.code) {
            401 -> true
            403 -> sessionLost(chain, request)
            else -> false
        }
        if (!lost || !session.renew(generation)) return response

        response.close()
        // Cookies are attached after application interceptors, so the replay carries the new session.
        return chain.proceed(request)
    }

    private fun sessionLost(chain: Interceptor.Chain, request: Request): Boolean {
        val probe = request.newBuilder().url(request.url.resolve(SESSION_PATH + "/")!!).get().build()
        return chain.proceed(probe).use { it.code == 401 }
    }

    companion object {
        const val SESSION_PATH = "/api/member/session"
    }
}
