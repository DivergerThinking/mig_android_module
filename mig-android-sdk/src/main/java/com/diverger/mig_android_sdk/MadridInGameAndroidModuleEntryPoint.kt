package com.diverger.mig_android_sdk

import android.content.Context
import android.content.Intent
import com.diverger.mig_android_sdk.auth.MIGIdTokenProvider
import com.diverger.mig_android_sdk.data.UserManager
import com.diverger.mig_android_sdk.network.MigHttp
import com.diverger.mig_android_sdk.support.EnvironmentManager

object MadridInGameAndroidModuleEntryPoint {
    /**
     * Opens the Madrid in Game esports module for the user signed in on the host app.
     *
     * The SDK exchanges [idToken] for a web session and, when that session expires, calls
     * [idTokenProvider] to get a fresh token. The user's identity (email, name, DNI…) comes
     * from that session, so the host does not pass it.
     *
     * ```
     * MadridInGameAndroidModuleEntryPoint.launch(
     *     context = this,
     *     idToken = authResult.account.idToken,
     *     idTokenProvider = { forceRefresh -> msal.acquireIdTokenSilently(forceRefresh) },
     * )
     * ```
     *
     * @param idToken Azure AD B2C `id_token` of the current MSAL session, unmodified.
     * @param idTokenProvider Called by the SDK when it needs a new `id_token`. Throw if the user must sign in again.
     * @param logoMIG Drawable resource shown in the module header.
     * @param qrMiddleLogo Drawable resource drawn in the middle of reservation QR codes.
     * @param isPreRelease `true` to use the PRE environment.
     */
    fun launch(
        context: Context,
        idToken: String,
        idTokenProvider: MIGIdTokenProvider,
        logoMIG: Int? = null,
        qrMiddleLogo: Int? = null,
        isPreRelease: Boolean = false,
    ) {
        configure(idToken, idTokenProvider, logoMIG, qrMiddleLogo, isPreRelease)
        val intent = Intent(context, MIGSDKActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    /** Shared by [launch] and the [MadridInGameAndroidModule] composable. Credentials stay in memory only. */
    internal fun configure(
        idToken: String,
        idTokenProvider: MIGIdTokenProvider,
        logoMIG: Int?,
        qrMiddleLogo: Int?,
        isPreRelease: Boolean,
    ) {
        EnvironmentManager.setEnvironment(!isPreRelease)
        MigHttp.reset()
        UserManager.clear()
        UserManager.logo = logoMIG
        UserManager.qr_logo = qrMiddleLogo
        MigHttp.session.provider = idTokenProvider
        MIGLaunchState.initialIdToken = idToken
    }
}

/** Initial token of the current launch. Never put in an Intent/Bundle: it would outlive the process. */
internal object MIGLaunchState {
    @Volatile
    var initialIdToken: String? = null

    /** Returns the initial token once; later sessions are opened with the provider. */
    fun consumeInitialIdToken(): String? = initialIdToken.also { initialIdToken = null }
}
