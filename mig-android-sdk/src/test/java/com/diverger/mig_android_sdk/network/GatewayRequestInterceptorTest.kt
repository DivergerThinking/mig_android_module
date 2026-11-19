package com.diverger.mig_android_sdk.network

import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GatewayRequestInterceptorTest {
    private val origin = "https://webesports.madridingame.es"

    @Test
    fun `GET gets a trailing slash, keeps the query and has no Origin`() {
        val request = Request.Builder()
            .url("$origin/api/data/items/competitions?fields=id&filter[season][_eq]=2026")
            .build()

        val prepared = GatewayRequestInterceptor.prepare(request, origin)

        assertEquals("/api/data/items/competitions/", prepared.url.encodedPath)
        assertEquals("id", prepared.url.queryParameter("fields"))
        assertNull(prepared.header("Origin"))
    }

    @Test
    fun `mutations carry the web origin`() {
        for (method in listOf("POST", "PATCH", "DELETE")) {
            val request = Request.Builder()
                .url("$origin/api/data/items/gaming_space_reserves/12")
                .method(method, "{}".toRequestBody())
                .build()

            val prepared = GatewayRequestInterceptor.prepare(request, "$origin/")

            assertEquals(origin, prepared.header("Origin"))
            assertEquals("/api/data/items/gaming_space_reserves/12/", prepared.url.encodedPath)
        }
    }

    @Test
    fun `Authorization never leaves the SDK`() {
        val request = Request.Builder()
            .url("$origin/api/data/items/users/1/")
            .header("Authorization", "Bearer legacy")
            .build()

        assertNull(GatewayRequestInterceptor.prepare(request, origin).header("Authorization"))
    }

    @Test
    fun `paths outside the api are untouched`() {
        val request = Request.Builder().url("$origin/_next/static/media/rules.png").build()

        assertEquals("/_next/static/media/rules.png", GatewayRequestInterceptor.prepare(request, origin).url.encodedPath)
    }
}
