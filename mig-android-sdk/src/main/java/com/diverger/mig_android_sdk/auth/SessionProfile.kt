package com.diverger.mig_android_sdk.auth

import com.google.gson.annotations.SerializedName

/** Body of `POST|GET /api/member/session/`. */
internal data class SessionResponse(
    val authenticated: Boolean?,
    val user: SessionProfile?,
)

/** Profile of the signed-in member as returned by the web session (SELF_FIELDS on the server). */
data class SessionProfile(
    val id: String,
    val status: String? = null,
    val username: String? = null,
    val email: String? = null,
    val dni: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    val phone: String? = null,
    /** The server returns a gateway path (`/api/data/assets/<id>`), not a bare file id. */
    val avatar: String? = null,
    @SerializedName("reserves_allowed") val reservesAllowed: Int? = null,
) {
    /** File id of the avatar, whatever form the server used. */
    val avatarId: String?
        get() = avatar?.trim()?.trimEnd('/')?.substringAfterLast('/')?.takeIf { it.isNotEmpty() }
}

/** Directus-style error envelope: `{"errors":[{"extensions":{"code":"..."}}]}`. */
internal data class GatewayErrorEnvelope(val errors: List<GatewayError>?) {
    data class GatewayError(val message: String?, val extensions: Extensions?)
    data class Extensions(val code: String?)

    val code: String? get() = errors?.firstOrNull()?.extensions?.code
}
