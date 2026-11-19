package com.diverger.mig_android_sdk.auth

import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class MIGAuthErrorTest {
    @Test
    fun `session status codes map to user errors`() {
        assertEquals(MIGAuthError.SessionExpired, MIGAuthError.fromSessionStatus(401, "INVALID_IDENTITY_TOKEN"))
        assertEquals(MIGAuthError.IdentityLinkRequired, MIGAuthError.fromSessionStatus(409, "IDENTITY_LINK_REQUIRED"))
        assertEquals(MIGAuthError.IdentityLinkRequired, MIGAuthError.fromSessionStatus(409, "IDENTITY_LINK_CONFLICT"))
        assertEquals(MIGAuthError.Unexpected, MIGAuthError.fromSessionStatus(403, "FORBIDDEN_ORIGIN"))
        assertEquals(MIGAuthError.Forbidden, MIGAuthError.fromSessionStatus(403, "FORBIDDEN"))
        assertEquals(MIGAuthError.ServiceUnavailable, MIGAuthError.fromSessionStatus(429, null))
        assertEquals(MIGAuthError.ServiceUnavailable, MIGAuthError.fromSessionStatus(503, "SESSION_NOT_CONFIGURED"))
        assertEquals(MIGAuthError.Unexpected, MIGAuthError.fromSessionStatus(400, "INVALID_BODY"))
    }

    @Test
    fun `throwables map to user errors`() {
        fun http(code: Int) = HttpException(Response.error<Any>(code, "{}".toResponseBody()))
        assertEquals(MIGAuthError.ServiceUnavailable, MIGAuthError.from(IOException("offline")))
        assertEquals(MIGAuthError.SessionExpired, MIGAuthError.from(http(401)))
        assertEquals(MIGAuthError.Forbidden, MIGAuthError.from(http(403)))
        assertEquals(MIGAuthError.IdentityLinkRequired, MIGAuthError.from(http(409)))
        assertEquals(MIGAuthError.ServiceUnavailable, MIGAuthError.from(http(502)))
        assertEquals(MIGAuthError.Unexpected, MIGAuthError.from(IllegalStateException()))
        assertEquals(MIGAuthError.Forbidden, MIGAuthError.from(MIGAuthError.Forbidden))
    }

    @Test
    fun `only transient errors offer a retry`() {
        assertTrue(MIGAuthError.ServiceUnavailable.isRetryable)
        assertFalse(MIGAuthError.SessionExpired.isRetryable)
        assertFalse(MIGAuthError.IdentityLinkRequired.isRetryable)
        assertFalse(MIGAuthError.Forbidden.isRetryable)
    }

    @Test
    fun `avatar id is extracted from the gateway path`() {
        assertEquals("abc", SessionProfile(id = "u", avatar = "/api/data/assets/abc").avatarId)
        assertEquals("abc", SessionProfile(id = "u", avatar = "/api/data/assets/abc/").avatarId)
        assertEquals("abc", SessionProfile(id = "u", avatar = "abc").avatarId)
        assertEquals(null, SessionProfile(id = "u", avatar = null).avatarId)
    }
}
