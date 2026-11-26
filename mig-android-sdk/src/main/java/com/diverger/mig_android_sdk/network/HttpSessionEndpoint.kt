package com.diverger.mig_android_sdk.network

import com.diverger.mig_android_sdk.auth.GatewayErrorEnvelope
import com.diverger.mig_android_sdk.auth.MIGAuthError
import com.diverger.mig_android_sdk.auth.SessionEndpoint
import com.diverger.mig_android_sdk.auth.SessionOpenResult
import com.diverger.mig_android_sdk.auth.SessionResponse
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/** `POST /api/member/session/` with `{"idToken": ...}`. The cookie lands in the client's jar. */
internal class HttpSessionEndpoint(
    private val client: OkHttpClient,
    private val sessionUrl: () -> String,
    private val gson: Gson = Gson(),
) : SessionEndpoint {

    override fun open(idToken: String): SessionOpenResult {
        val body = gson.toJson(mapOf("idToken" to idToken)).toRequestBody(JSON)
        val request = Request.Builder()
            .url(sessionUrl())
            .post(body)
            .header("Accept", "application/json")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val profile = runCatching { gson.fromJson(text, SessionResponse::class.java)?.user }.getOrNull()
                    if (profile != null) SessionOpenResult.Success(profile)
                    else SessionOpenResult.Failure(MIGAuthError.Unexpected)
                } else {
                    val code = runCatching { gson.fromJson(text, GatewayErrorEnvelope::class.java)?.code }.getOrNull()
                    SessionOpenResult.Failure(MIGAuthError.fromSessionStatus(response.code, code))
                }
            }
        } catch (e: IOException) {
            runCatching { android.util.Log.w("MIGNetwork", "POST ${request.url.host}/api/member/session/ failed: ${e.javaClass.simpleName}: ${e.message}") }
            SessionOpenResult.Failure(MIGAuthError.ServiceUnavailable)
        }
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
