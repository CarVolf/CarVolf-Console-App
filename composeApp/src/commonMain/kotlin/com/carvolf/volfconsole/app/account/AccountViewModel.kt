package com.carvolf.volfconsole.app.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.signin.BiometricLock
import com.carvolf.volfconsole.app.signin.TrustedDevice
import com.carvolf.volfconsole.app.signin.UnlockResult
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.Me
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.FingerprintSignIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.carvolf.volfconsole.shared.settings.ThemeChoice
import com.carvolf.volfconsole.shared.settings.ThemeSetting

sealed interface AccountState {
    /** The debug demo: no session, so nothing to read. */
    data object NoSession : AccountState
    data object Loading : AccountState
    data class Ready(val me: Me) : AccountState
    data class Failed(val message: String) : AccountState
}

class AccountViewModel(
    private val auth: AuthRepository,
    private val lock: BiometricLock,
    private val device: TrustedDevice,
    private val theme: ThemeSetting,
    private val fingerprint: FingerprintSignIn,
) : ViewModel() {
    private val _state = MutableStateFlow<AccountState>(AccountState.Loading)
    val state: StateFlow<AccountState> = _state

    /** "Unlock with fingerprint" is offered only on phones that can do it. */
    val biometricAvailable: Boolean = lock.isAvailable()
    val biometricEnabled: StateFlow<Boolean> = lock.enabled

    /** The fingerprint can also sign in, not only open the app: the server has this phone's key. */
    val fingerprintSignsIn: StateFlow<Boolean> = fingerprint.ready

    /** Light or Dark, for Account → Appearance; saved on the phone straight away. */
    val themeChoice: StateFlow<ThemeChoice> = theme.choice

    fun setTheme(choice: ThemeChoice) = theme.set(choice)

    private val _biometricMessage = MutableStateFlow<String?>(null)
    val biometricMessage: StateFlow<String?> = _biometricMessage
    private var biometricBusy = false

    /** The email this phone is trusted for (it skips the authenticator code at sign-in), or null. */
    private val _trustedEmail = MutableStateFlow(device.email())
    val trustedEmail: StateFlow<String?> = _trustedEmail

    init {
        if (auth.signedIn.value) load() else _state.value = AccountState.NoSession
    }

    fun load() = run { auth.me() }

    /** Switching on asks for the fingerprint first; switching off needs nothing, the session stays signed in. */
    fun setBiometric(on: Boolean) {
        if (biometricBusy) return
        _biometricMessage.value = null
        if (!on) {
            lock.disable()
            viewModelScope.launch { fingerprint.turnOff() }
            return
        }
        biometricBusy = true
        viewModelScope.launch {
            when (val result = lock.enable()) {
                // The same fingerprint then signs in when a session has ended.
                UnlockResult.Unlocked -> (auth.current.value?.user?.email ?: auth.lastEmail)?.let { fingerprint.enrol(it) }
                UnlockResult.Cancelled -> Unit
                is UnlockResult.Failed -> _biometricMessage.value = result.message
                is UnlockResult.SignInAgain -> _biometricMessage.value = result.message
            }
            biometricBusy = false
        }
    }

    /**
     * Stops trusting this phone: deletes the kept device token and its key, so the next sign-in asks for an
     * authenticator code. The session stays signed in. The screen confirms first.
     */
    fun forgetThisPhone() {
        device.forget()
        _trustedEmail.value = device.email()
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }

    private fun run(block: suspend () -> Me) {
        _state.value = AccountState.Loading
        viewModelScope.launch {
            _state.value = try {
                AccountState.Ready(block())
            } catch (e: ApiException) {
                AccountState.Failed(e.message)
            }
        }
    }
}
