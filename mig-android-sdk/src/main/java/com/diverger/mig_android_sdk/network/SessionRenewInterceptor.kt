package com.diverger.mig_android_sdk.network

import com.diverger.mig_android_sdk.auth.MigSessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 401 on a data call → ask the host for a new id_token, reopen the session once and replay the
 * request once. Never loops: a second 401 is returned to the caller as is.
 * Also renews proactively when the session is close to its 1 h expiry.
 */
internal class SessionRenewInterceptor(private val session: MigSessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath.startsWith(SESSION_PATH)) return chain.proceed(request)

        if (session.isStale()) session.renew(session.generation)

        val generation = session.generation
        val response = chain.proceed(request)
        if (response.code != 401) return response
        if (!session.renew(generation)) return response

        response.close()
        // Cookies are attached after application interceptors, so the replay carries the new session.
        return chain.proceed(request)
    }

    companion object {
        const val SESSION_PATH = "/api/member/session"
    }
}
