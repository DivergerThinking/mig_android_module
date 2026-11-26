package com.diverger.mig_android_sdk.network

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer

/**
 * Fields the web gateway accepts on each write (`madrid-ingame/client/lib/server/security/gateway-member*.ts`).
 * Any other field makes the gateway answer 403 FORBIDDEN, so they are dropped before sending.
 * Call sites already send the right bodies; this is the safety net that keeps the SDK and the gateway in sync.
 */
internal object GatewayWritePolicy {
    private val reserveCreate = setOf("date", "user", "slot", "team", "training", "times", "companion_of")
    private val training = setOf("team", "notes", "time", "start_date", "type", "players", "reserves")
    private val inscription = setOf("id_user", "id_team", "id_tournament", "alias", "email")
    private val dni = setOf("user", "dni", "dni_front", "dni_back")

    private val rules: Map<Pair<String, String>, Set<String>> = mapOf(
        ("gaming_space_reserves" to "POST") to reserveCreate,
        ("gaming_space_reserves" to "PATCH") to setOf("qrImage", "status"),
        ("trainings" to "POST") to training,
        ("trainings" to "PATCH") to training,
        ("tournament_inscriptions" to "POST") to inscription,
        ("tournament_inscriptions" to "PATCH") to inscription,
        ("users" to "PATCH") to setOf("username", "avatar", "address", "dni"),
        ("users_dni" to "POST") to dni,
        ("users_dni" to "PATCH") to dni,
    )

    private val ITEMS_PATH = Regex("^/api/data/items/([a-z_]+)(?:/[^/]+)?/?$")

    fun collectionOf(path: String): String? = ITEMS_PATH.find(path)?.groupValues?.get(1)

    /** Returns the names of the removed fields (never their values). */
    fun sanitize(collection: String, method: String, body: JsonObject): List<String> {
        val allowed = rules[collection to method.uppercase()] ?: return emptyList()
        val removed = body.keySet().filter { it !in allowed }.toMutableList()
        // A reservation can only be PATCHed to "cancelled"; any other status is rejected.
        if (collection == "gaming_space_reserves" && method.equals("PATCH", true) &&
            body.get("status")?.takeIf { it.isJsonPrimitive }?.asString.let { it != null && it != "cancelled" }
        ) removed += "status"
        removed.forEach { body.remove(it) }
        return removed
    }
}

internal class GatewayWriteInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(sanitize(chain.request()))

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        fun sanitize(request: Request): Request {
            val method = request.method.uppercase()
            if (method != "POST" && method != "PATCH") return request
            val collection = GatewayWritePolicy.collectionOf(request.url.encodedPath) ?: return request
            val body = request.body ?: return request
            if (body.contentType()?.subtype != "json") return request
            val text = Buffer().also { body.writeTo(it) }.readUtf8()
            val json = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return request
            val removed = GatewayWritePolicy.sanitize(collection, method, json)
            if (removed.isEmpty()) return request
            runCatching { Log.w("MIGNetwork", "Dropped fields not accepted by the gateway on $method $collection: $removed") }
            return request.newBuilder().method(request.method, json.toString().toRequestBody(JSON)).build()
        }
    }
}
