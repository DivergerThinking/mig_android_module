package com.diverger.mig_android_sdk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.diverger.mig_android_sdk.auth.MIGAuthError
import com.diverger.mig_android_sdk.auth.MigSessionManager
import com.diverger.mig_android_sdk.data.TextContentApi
import com.diverger.mig_android_sdk.data.User
import com.diverger.mig_android_sdk.data.UserManager
import com.diverger.mig_android_sdk.network.MigHttp
import com.diverger.mig_android_sdk.support.LocalizationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MIGSDKViewModel internal constructor(
    private val session: MigSessionManager,
    private val initialIdToken: () -> String?,
) : ViewModel() {

    constructor() : this(MigHttp.session, MIGLaunchState::consumeInitialIdToken)

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<MIGAuthError?>(null)
    val error: StateFlow<MIGAuthError?> = _error.asStateFlow()

    init {
        // A session lost mid-use (host could not refresh the token) ends the module.
        viewModelScope.launch {
            session.failure.filterNotNull().collect { _error.value = it }
        }
        start()
    }

    fun retry() = start()

    /** Missing provider = process recreated without the host's configuration. */
    private suspend fun hostToken(): String {
        val provider = session.provider ?: throw MIGAuthError.SessionExpired
        return try {
            provider.getIdToken(forceRefresh = false)
        } catch (_: Exception) {
            throw MIGAuthError.SessionExpired
        }
    }

    private fun start() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val profile = withContext(Dispatchers.IO) {
                    val token = initialIdToken() ?: hostToken()
                    session.establish(token)
                }
                launch {
                    runCatching { TextContentApi.fetchTextContent() }
                        .onSuccess { LocalizationManager.load(it) } // non-fatal: strings.xml is the fallback
                }
                UserManager.initialize(profile).getOrThrow()
                _user.value = UserManager.getUser()
            } catch (e: Exception) {
                runCatching { android.util.Log.w("MIGNetwork", "Module start failed: ${e.javaClass.simpleName}: ${e.message}") }
                _error.value = MIGAuthError.from(e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
