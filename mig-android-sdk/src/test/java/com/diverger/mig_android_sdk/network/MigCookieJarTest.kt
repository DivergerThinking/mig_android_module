package com.diverger.mig_android_sdk.network

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MigCookieJarTest {
    private val jar = MigCookieJar()
    private val pro = "https://webesports.madridingame.es/api/member/session/".toHttpUrl()

    private fun parse(header: String) = Cookie.parse(pro, header)!!

    @Test
    fun `keeps every cookie of a response, including a deletion`() {
        jar.saveFromResponse(pro, listOf(parse("ingame-registration=x; Path=/; Max-Age=600")))

        jar.saveFromResponse(
            pro,
            listOf(
                parse("ingame-member-session=sealed; Path=/; HttpOnly; Secure; SameSite=Lax; Max-Age=3600"),
                parse("ingame-registration=; Path=/; Max-Age=0"),
            ),
        )

        val sent = jar.loadForRequest("https://webesports.madridingame.es/api/data/items/teams/".toHttpUrl())
        assertEquals(listOf("ingame-member-session"), sent.map { it.name })
    }

    @Test
    fun `a new session replaces the previous one`() {
        jar.saveFromResponse(pro, listOf(parse("ingame-member-session=old; Path=/; Secure; Max-Age=3600")))
        jar.saveFromResponse(pro, listOf(parse("ingame-member-session=new; Path=/; Secure; Max-Age=3600")))

        assertEquals(listOf("new"), jar.loadForRequest(pro).map { it.value })
    }

    @Test
    fun `cookies never travel to another host`() {
        jar.saveFromResponse(pro, listOf(parse("ingame-member-session=s; Path=/; Secure; Max-Age=3600")))

        assertTrue(jar.loadForRequest("https://premig.randomkesports.com/api/data/items/teams/".toHttpUrl()).isEmpty())
    }

    @Test
    fun `clear forgets the member`() {
        jar.saveFromResponse(pro, listOf(parse("ingame-member-session=s; Path=/; Secure; Max-Age=3600")))
        jar.clear()

        assertFalse(jar.hasCookie("ingame-member-session"))
    }
}
