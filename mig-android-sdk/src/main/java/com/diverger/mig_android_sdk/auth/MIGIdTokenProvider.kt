package com.diverger.mig_android_sdk.auth

/**
 * Source of Azure AD B2C id_tokens supplied by the host app.
 *
 * The SDK calls it when its web session must be (re)established. Return the raw `id_token`
 * from MSAL (`IAuthenticationResult.account.idToken`). When [forceRefresh] is `true` the
 * previous token was rejected, so ask MSAL for a fresh one (`acquireTokenSilent` with
 * `forceRefresh(true)`). Throw if the user must sign in again: the SDK will show its
 * "session expired" screen and will not retry in a loop.
 */
fun interface MIGIdTokenProvider {
    suspend fun getIdToken(forceRefresh: Boolean): String
}
