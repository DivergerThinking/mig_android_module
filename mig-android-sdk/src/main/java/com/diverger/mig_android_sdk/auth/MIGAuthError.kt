package com.diverger.mig_android_sdk.auth

import androidx.annotation.StringRes
import com.diverger.mig_android_sdk.R
import retrofit2.HttpException
import java.io.IOException

/** Session errors shown to the user. Each one maps to a localized message. */
sealed class MIGAuthError(@StringRes val messageRes: Int, val isRetryable: Boolean) : Exception() {
    /** The host could not provide a valid id_token, or the server rejected it. */
    object SessionExpired : MIGAuthError(R.string.auth_session_expired, isRetryable = false)

    /** The B2C identity exists but must be linked to a profile by Madrid in Game support (409). */
    object IdentityLinkRequired : MIGAuthError(R.string.auth_identity_link_required, isRetryable = false)

    /** Authenticated, but the operation is not allowed for this account (403). */
    object Forbidden : MIGAuthError(R.string.auth_forbidden, isRetryable = false)

    /** Network failure or server error (5xx/429). */
    object ServiceUnavailable : MIGAuthError(R.string.auth_service_unavailable, isRetryable = true)

    /** Contract violation on our side (e.g. FORBIDDEN_ORIGIN, malformed response). */
    object Unexpected : MIGAuthError(R.string.module_load_error, isRetryable = true)

    companion object {
        /** Maps a failed `POST /api/member/session/` to a user-facing error. */
        fun fromSessionStatus(status: Int, code: String?): MIGAuthError = when {
            status == 401 -> SessionExpired
            status == 409 -> IdentityLinkRequired
            status == 403 && code == "FORBIDDEN_ORIGIN" -> Unexpected
            status == 403 -> Forbidden
            status == 429 || status >= 500 -> ServiceUnavailable
            else -> Unexpected
        }

        fun from(throwable: Throwable): MIGAuthError = when (throwable) {
            is MIGAuthError -> throwable
            is IOException -> ServiceUnavailable
            is HttpException -> when {
                throwable.code() == 401 -> SessionExpired
                throwable.code() == 403 -> Forbidden
                throwable.code() == 409 -> IdentityLinkRequired
                throwable.code() == 429 || throwable.code() >= 500 -> ServiceUnavailable
                else -> Unexpected
            }
            else -> Unexpected
        }
    }
}
