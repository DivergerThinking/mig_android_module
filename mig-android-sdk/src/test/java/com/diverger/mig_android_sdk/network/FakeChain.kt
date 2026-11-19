package com.diverger.mig_android_sdk.network

import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.TimeUnit

/** Interceptor chain that answers with scripted status codes and records what was sent. */
class FakeChain(
    private val request: Request,
    private val codes: ArrayDeque<Int>,
) : Interceptor.Chain {
    val sent = mutableListOf<Request>()

    override fun request(): Request = request
    override fun proceed(request: Request): Response {
        sent += request
        return response(request, codes.removeFirstOrNull() ?: 200)
    }

    override fun connection(): Connection? = null
    override fun call(): Call = throw UnsupportedOperationException()
    override fun connectTimeoutMillis(): Int = 0
    override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    override fun readTimeoutMillis(): Int = 0
    override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    override fun writeTimeoutMillis(): Int = 0
    override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

    companion object {
        fun response(request: Request, code: Int, body: String = "{}"): Response = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("status $code")
            .body(body.toResponseBody())
            .build()
    }
}
