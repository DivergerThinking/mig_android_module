package com.diverger.mig_android_sdk.network

import com.diverger.mig_android_sdk.auth.MIGAuthError
import com.diverger.mig_android_sdk.auth.SessionOpenResult
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class HttpSessionEndpointTest {
    private val url = "https://webesports.madridingame.es/api/member/session/"
    private var sent: Request? = null

    private fun endpoint(code: Int, body: String) = HttpSessionEndpoint(
        OkHttpClient.Builder().addInterceptor { chain ->
            sent = chain.request()
            FakeChain.response(chain.request(), code, body)
        }.build(),
        sessionUrl = { url },
    )

    @Test
    fun `sends only the id token and parses the profile`() {
        val result = endpoint(200, """{"authenticated":true,"user":{"id":"u-1","status":"active","avatar":"/api/data/assets/f-9"}}""")
            .open("header.payload.signature")

        val profile = (result as SessionOpenResult.Success).profile
        assertEquals("u-1", profile.id)
        assertEquals("f-9", profile.avatarId)
        assertEquals("POST", sent!!.method)
        val body = Buffer().also { sent!!.body!!.writeTo(it) }.readUtf8()
        assertEquals("""{"idToken":"header.payload.signature"}""", body)
    }

    @Test
    fun `maps the gateway error code`() {
        val result = endpoint(409, """{"errors":[{"message":"IDENTITY_LINK_REQUIRED","extensions":{"code":"IDENTITY_LINK_REQUIRED"}}]}""")
            .open("token")

        assertEquals(MIGAuthError.IdentityLinkRequired, (result as SessionOpenResult.Failure).error)
    }

    @Test
    fun `success without a profile is unexpected`() {
        val result = endpoint(200, """{"authenticated":false}""").open("token")

        assertEquals(MIGAuthError.Unexpected, (result as SessionOpenResult.Failure).error)
    }

    @Test
    fun `network failure is a temporary error`() {
        val offline = HttpSessionEndpoint(
            OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build(),
            sessionUrl = { url },
        )

        assertEquals(MIGAuthError.ServiceUnavailable, (offline.open("token") as SessionOpenResult.Failure).error)
    }
}
