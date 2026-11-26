package com.diverger.mig_android_sdk.network

import com.diverger.mig_android_sdk.data.NewReservationRequest
import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class GatewayWritePolicyTest {
    private val origin = "https://webesports.madridingame.es"
    private val json = "application/json; charset=utf-8".toMediaType()

    private fun send(method: String, path: String, body: String): Map<String, Any?> {
        val request = Request.Builder().url("$origin$path").method(method, body.toRequestBody(json)).build()
        val sent = GatewayWriteInterceptor.sanitize(request)
        val text = Buffer().also { sent.body!!.writeTo(it) }.readUtf8()
        @Suppress("UNCHECKED_CAST")
        return Gson().fromJson(text, Map::class.java) as Map<String, Any?>
    }

    @Test
    fun `reservation create keeps only the accepted fields`() {
        val sent = send("POST", "/api/data/items/gaming_space_reserves/",
            """{"id":null,"status":"active","slot":15,"date":"2026-12-10","user":"u","qrImage":null,"qrValue":null,"times":[{"gaming_space_times_id":{"id":13}}],"peripheral_loans":[]}""")

        assertEquals(setOf("slot", "date", "user", "times"), sent.keys)
    }

    @Test
    fun `the SDK reservation request needs no sanitizing`() {
        val body = Gson().toJson(NewReservationRequest(date = "2026-12-10", user = "u", slot = 15, times = NewReservationRequest.times(listOf(13)), companionOf = 7))
        val request = Request.Builder().url("$origin/api/data/items/gaming_space_reserves/").post(body.toRequestBody(json)).build()

        assertSame(request, GatewayWriteInterceptor.sanitize(request))
        assertEquals(setOf("date", "user", "slot", "times", "companion_of"), JsonParser.parseString(body).asJsonObject.keySet())
    }

    @Test
    fun `reservation patch only carries the QR or a cancellation`() {
        assertEquals(setOf("qrImage"), send("PATCH", "/api/data/items/gaming_space_reserves/7936/",
            """{"id":7936,"status":"active","slot":15,"date":"2026-12-10","qrImage":"f"}""").keys)
        assertEquals(setOf("status"), send("PATCH", "/api/data/items/gaming_space_reserves/7936", """{"status":"cancelled"}""").keys)
    }

    @Test
    fun `training and inscription drop status`() {
        assertEquals(setOf("type", "team", "players"), send("POST", "/api/data/items/trainings/",
            """{"status":"active","type":"virtual","team":"t","players":[{"users_id":"u"}]}""").keys)
        assertEquals(setOf("alias", "id_user", "id_tournament"), send("POST", "/api/data/items/tournament_inscriptions/",
            """{"alias":"a","status":"published","id_user":"u","id_tournament":3}""").keys)
    }

    @Test
    fun `profile patch keeps dni and avatar`() {
        assertEquals(setOf("dni"), send("PATCH", "/api/data/items/users/u/", """{"dni":"00000000T","email":"test@example.com"}""").keys)
    }

    @Test
    fun `reads, uploads, flows and unknown collections are untouched`() {
        val get = Request.Builder().url("$origin/api/data/items/trainings/").build()
        val flow = Request.Builder().url("$origin/api/data/flows/trigger/f/").post("""{"recordId":1}""".toRequestBody(json)).build()
        val news = Request.Builder().url("$origin/api/data/items/team_news/").post("""{"x":1}""".toRequestBody(json)).build()

        assertSame(get, GatewayWriteInterceptor.sanitize(get))
        assertSame(flow, GatewayWriteInterceptor.sanitize(flow))
        assertSame(news, GatewayWriteInterceptor.sanitize(news))
    }
}
