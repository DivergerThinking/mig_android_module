package com.diverger.migtestandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.diverger.mig_android_sdk.MadridInGameAndroidModuleEntryPoint
import com.diverger.mig_android_sdk.auth.MIGIdTokenProvider

/**
 * Demo host. Reads a B2C id_token of a PRE test account from local.properties:
 *
 *     mig.test.idToken=<id_token>
 *     mig.test.isPre=true
 *
 * A real host gets the token from MSAL and refreshes it in the provider. Here the provider can
 * only hand back the same token, so once it expires (~1 h) paste a new one.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val idToken = BuildConfig.MIG_TEST_ID_TOKEN
        MadridInGameAndroidModuleEntryPoint.launch(
            context = this,
            idToken = idToken,
            idTokenProvider = MIGIdTokenProvider { idToken },
            logoMIG = R.drawable.logo_mig,
            qrMiddleLogo = R.drawable.qr_middle_logo,
            isPreRelease = BuildConfig.MIG_TEST_IS_PRE,
        )
        finish()
    }
}
