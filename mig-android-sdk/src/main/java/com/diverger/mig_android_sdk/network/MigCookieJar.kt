package com.diverger.mig_android_sdk.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * In-memory cookie store, private to the SDK (never shared with the host, never persisted).
 * OkHttp hands every `Set-Cookie` header of a response to [saveFromResponse], so a response that
 * sets the session and clears an auxiliary cookie keeps both updates.
 */
internal class MigCookieJar(private val clock: () -> Long = System::currentTimeMillis) : CookieJar {
    private val cookies = mutableListOf<Cookie>()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (cookie in cookies) {
            this.cookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
            if (cookie.expiresAt > clock()) this.cookies.add(cookie)
        }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = clock()
        cookies.removeAll { it.expiresAt <= now }
        return cookies.filter { it.matches(url) }
    }

    @Synchronized
    fun clear() = cookies.clear()

    @Synchronized
    fun hasCookie(name: String): Boolean = cookies.any { it.name == name && it.expiresAt > clock() }
}
