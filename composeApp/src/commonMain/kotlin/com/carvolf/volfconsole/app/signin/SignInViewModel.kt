package com.carvolf.volfconsole.app.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.CodeMethod
import com.carvolf.volfconsole.shared.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which step of the sign-in is on screen. */
enum class SignInStep { Password, Code }

data class SignInState(
    val step: SignInStep = SignInStep.Password,
    val method: CodeMethod = CodeMethod.Authenticator,
    val busy: Boolean = false,
    val error: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val codeError: String? = null,
)

/**
 * Two-step sign-in, as console accounts require: email and password, then a code from the authenticator app (or a
 * backup code). The password step returns a short-lived challenge that this view model keeps in memory only and
 * sends back with the code; it is never stored, logged or shown. Nothing here trusts the device: every sign-in asks
 * for a code. Fingerprint unlock is separate, switched on from Account, and only reopens an existing session
 * ([BiometricLock]).
 */
class SignInViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = _state

    /** Filled with the last sign-in's email on this phone. */
    val email = TextFieldState(auth.lastEmail.orEmpty())

    /** Held as TextFieldState so the secure field never copies the password into plain Strings it keeps. */
    val password = TextFieldState()

    val code = TextFieldState()

    /** The pending sign-in, between the two steps. In memory only. */
    private var challenge: String? = null

    fun onEmailChanged() = _state.update { if (it.emailError == null && it.error == null) it else it.copy(emailError = null, error = null) }
    fun onPasswordChanged() = _state.update { if (it.passwordError == null && it.error == null) it else it.copy(passwordError = null, error = null) }
    fun onCodeChanged() = _state.update { if (it.codeError == null && it.error == null) it else it.copy(codeError = null, error = null) }

    /**
     * [onPasswordAccepted] runs once the server accepts the password and before the field is cleared, so the screen
     * can ask Android's password manager to save it.
     */
    fun signIn(onPasswordAccepted: () -> Unit = {}) {
        if (_state.value.busy) return
        val emailValue = email.text.toString().trim()
        val passwordValue = password.text.toString()
        val emailError = if (emailValue.isBlank()) "Enter your email." else null
        val passwordError = if (passwordValue.isEmpty()) "Enter your password." else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _state.update { it.copy(busy = true, error = null, emailError = null, passwordError = null) }
        viewModelScope.launch {
            try {
                challenge = auth.startSignIn(emailValue, passwordValue).challenge
                onPasswordAccepted()
                password.clearText()
                code.clearText()
                _state.update { SignInState(step = SignInStep.Code) }
            } catch (e: ApiException) {
                password.clearText()
                _state.update {
                    it.copy(
                        busy = false,
                        error = e.message,
                        emailError = e.fieldErrors["email"]?.firstOrNull(),
                        passwordError = e.fieldErrors["password"]?.firstOrNull(),
                    )
                }
            }
        }
    }

    /** Switches between the authenticator code and a backup code. */
    fun useMethod(method: CodeMethod) {
        if (_state.value.busy) return
        code.clearText()
        _state.update { it.copy(method = method, codeError = null, error = null) }
    }

    fun verify() {
        val current = _state.value
        if (current.busy) return
        val pending = challenge ?: return backToPassword("That sign-in has expired. Enter your email and password again.")
        val value = code.text.toString().trim()
        val codeError = when (current.method) {
            CodeMethod.Authenticator -> if (value.length != 6) "Enter the 6-digit code." else null
            CodeMethod.BackupCode -> if (value.isEmpty()) "Enter a backup code." else null
        }
        if (codeError != null) {
            _state.update { it.copy(codeError = codeError) }
            return
        }

        _state.update { it.copy(busy = true, error = null, codeError = null) }
        viewModelScope.launch {
            try {
                auth.completeSignIn(pending, current.method, value)
                challenge = null
                code.clearText()
                // The app moves to the console as the session appears; nothing else to show here.
                _state.update { SignInState() }
            } catch (e: ApiException) {
                code.clearText()
                when (e.code) {
                    // Wrong code: try again on the same challenge (the server allows five).
                    ApiException.INVALID_CODE, ApiException.UNEXPECTED, ApiException.NETWORK ->
                        _state.update { it.copy(busy = false, codeError = if (e.code == ApiException.INVALID_CODE) e.message else null, error = if (e.code == ApiException.INVALID_CODE) null else e.message) }
                    // Expired, used up, locked, or no longer a console admin: start again from the password.
                    else -> backToPassword(e.message)
                }
            }
        }
    }

    /** Leaves the code step; the pending sign-in is dropped. */
    fun cancelCode() = backToPassword(null)

    private fun backToPassword(message: String?) {
        challenge = null
        code.clearText()
        _state.update { SignInState(error = message) }
    }

    override fun onCleared() {
        challenge = null
    }
}
