package com.carvolf.volfconsole.shared.auth

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.CodeMethod
import com.carvolf.volfconsole.shared.api.Me
import com.carvolf.volfconsole.shared.api.SignedIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** How the password step ended. */
sealed interface SignInStart {
    /**
     * The usual case: a code is needed for [challenge] (in memory only). [deviceRefused] is true when a trusted-device
     * token was sent and the server didn't take it (renewed elsewhere, forgotten, expired): forget it.
     */
    data class CodeNeeded(val challenge: String, val deviceRefused: Boolean) : SignInStart {
        override fun toString() = "CodeNeeded(deviceRefused=$deviceRefused)"
    }

    /** A trusted phone: signed in without a code. [deviceToken] replaces the one sent, which no longer works. */
    data class SignedIn(val deviceToken: String?) : SignInStart {
        override fun toString() = "SignedIn(…)"
    }
}

/**
 * Two-step sign-in, sign-out and the current person. The token itself stays in [SessionStore]; the challenge between
 * the two steps stays with the caller, in memory only, and so does any trusted-device token (the caller keeps it
 * sealed behind the fingerprint or screen lock).
 */
class AuthRepository(private val api: ApiClient, private val session: SessionStore) {
    val signedIn = session.signedIn

    private val _current = MutableStateFlow<Me?>(null)

    /** The last /me read for this session (null until read, and after sign-out). */
    val current: StateFlow<Me?> = _current

    /**
     * The person signed out or chose the password themselves, so sign-in doesn't ask for the fingerprint until they
     * tap it. False after a session that ended on its own, and when the app starts again.
     */
    var leftOnPurpose: Boolean = false
        private set

    /** The email of the last sign-in on this phone, or null. */
    val lastEmail: String? get() = session.lastEmail()

    /**
     * Step one: email and password, with this phone's [deviceToken] when it is trusted for this email. Usually signs
     * nobody in and returns the challenge for [completeSignIn]; on a trusted phone the server signs in straight away
     * and the session is stored. Remembers the email once the password is accepted.
     */
    suspend fun startSignIn(email: String, password: String, deviceToken: String? = null): SignInStart {
        val step = api.passwordStep(email.trim(), password, deviceToken)
        session.saveLastEmail(email.trim())
        val token = step.token
        if (!step.twoFactorRequired && token != null) {
            store(token)
            return SignInStart.SignedIn(step.deviceToken)
        }
        val challenge = step.challenge ?: throw ApiException(200, ApiException.UNEXPECTED, "The server sent an answer the app can't read. Update the app.")
        return SignInStart.CodeNeeded(challenge, deviceRefused = deviceToken != null)
    }

    /**
     * Step two: the code. Stores the new session, replacing any earlier one on this phone. With [trustDevice] (an
     * authenticator code only) returns the server's trusted-device token, or null when the server doesn't offer one.
     */
    suspend fun completeSignIn(challenge: String, method: CodeMethod, code: String, trustDevice: Boolean = false): String? {
        val result = api.codeStep(method, challenge, code.trim(), trustDevice)
        store(result.token)
        return result.deviceToken.takeIf { trustDevice && method == CodeMethod.Authenticator }
    }

    /** Stores a session from a fingerprint sign-in ([FingerprintSignIn]). */
    internal fun startSession(signedIn: SignedIn) {
        session.saveLastEmail(signedIn.user.email)
        store(signedIn.token)
    }

    private fun store(token: String) {
        leftOnPurpose = false
        session.clear()
        _current.value = null
        session.saveToken(token)
    }

    suspend fun me(): Me = api.me().also { _current.value = it }

    /**
     * Forgets the session on this phone only, without the server. For a session that can't be used here any more
     * (a fingerprint-locked one the person chose not to unlock); it expires on the server on its own.
     */
    fun forgetOnThisDevice() {
        leftOnPurpose = true
        session.clear()
        _current.value = null
    }

    /** Ends the session on the server when it can; forgets it on the device either way. */
    suspend fun signOut() {
        leftOnPurpose = true
        try {
            api.signOut()
        } catch (_: ApiException) {
            // Offline or already expired: the token is dropped locally below, and it expires on the server.
        } finally {
            session.clear()
            _current.value = null
        }
    }
}
