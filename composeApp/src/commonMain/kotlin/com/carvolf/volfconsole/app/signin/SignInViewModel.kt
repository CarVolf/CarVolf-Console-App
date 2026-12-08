package com.carvolf.volfconsole.app.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInState(
    val busy: Boolean = false,
    val error: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
)

/** Password sign-in only. Fingerprint unlock is switched on from Account and opens an existing session; see [BiometricLock]. */
class SignInViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = _state

    val email = TextFieldState()

    /** Held as TextFieldState so the secure field never copies the password into plain Strings it keeps. */
    val password = TextFieldState()

    fun onEmailChanged() = _state.update { if (it.emailError == null && it.error == null) it else it.copy(emailError = null, error = null) }
    fun onPasswordChanged() = _state.update { if (it.passwordError == null && it.error == null) it else it.copy(passwordError = null, error = null) }

    fun signIn() {
        val current = _state.value
        if (current.busy) return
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
                auth.signIn(emailValue, passwordValue)
                password.clearText()
                _state.update {
                    it.copy(
                        busy = false,
                        error = null,
                        emailError = null,
                        passwordError = null,
                    )
                }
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
}
