package com.diverger.mig_android_sdk.support

/**
 * Single source of the SDK's URLs. Everything goes through the web gateway of Madrid in Game
 * (`<origin>/api/...`); direct Directus access (`/cms`) is closed since 2026-09.
 */
object EnvironmentManager {
    private const val ORIGIN_PRE = "https://premig.randomkesports.com"
    private const val ORIGIN_PRO = "https://webesports.madridingame.es"

    @Volatile
    private var isProduction: Boolean = true

    /** Web origin: also the value of the `Origin` header required on mutations. */
    fun getOrigin(): String = if (isProduction) ORIGIN_PRO else ORIGIN_PRE

    /** `POST|GET|DELETE` of the member session. */
    fun getSessionUrl(): String = "${getOrigin()}/api/member/session/"

    /** Base for Directus-like data paths (`items/`, `files`, `flows/`). */
    fun getDataBaseUrl(): String = "${getOrigin()}/api/data/"

    /** Base for collection items. */
    fun getBaseUrl(): String = "${getDataBaseUrl()}items/"

    /** Base for file assets: append the file id. */
    fun getAssetsBaseUrl(): String = "${getDataBaseUrl()}assets/"

    /** Base for `files` (upload). */
    fun getFilesBaseUrl(): String = getDataBaseUrl()

    fun getFlowTriggerUrl(flowId: String): String = "${getDataBaseUrl()}flows/trigger/$flowId"

    /** Web server root (static resources of the web app). */
    fun getBaseServerUrl(): String = getOrigin()

    fun isProduction(): Boolean = isProduction

    fun setEnvironment(isProd: Boolean) {
        isProduction = isProd
    }
}
