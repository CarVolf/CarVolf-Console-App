package com.carvolf.volfconsole.shared.auth

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.CodeMethod
import com.carvolf.volfconsole.shared.api.Me
import com.carvolf.volfconsole.shared.api.PasswordStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Two-step sign-in, sign-out and the current person. The token itself stays in [SessionStore]; the challenge between
 * the two steps stays with the caller, in memory only.
 */
class AuthRepository(private val api: ApiClient, private val session: SessionStore) {
    val signedIn = session.signedIn

    private val _current = MutableStateFlow<Me?>(null)

    /** The last /me read for this session (null until read, and after sign-out). */
    val current: StateFlow<Me?> = _current

    /** The email of the last sign-in on this phone, or null. */
    val lastEmail: String? get() = session.lastEmail()

    /** Step one: email and password. Signs nobody in; returns the challenge for [completeSignIn]. Remembers the email once the password is accepted. */
    suspend fun startSignIn(email: String, password: String): PasswordStep =
        api.passwordStep(email.trim(), password).also { session.saveLastEmail(email.trim()) }

    /** Step two: the code. Stores the new session, replacing any earlier one on this phone. */
    suspend fun completeSignIn(challenge: String, method: CodeMethod, code: String) {
        val result = api.codeStep(method, challenge, code.trim())
        session.clear()
        _current.value = null
        session.saveToken(result.token)
    }

    suspend fun me(): Me = api.me().also { _current.value = it }

    /**
     * Forgets the session on this phone only, without the server. For a session that can't be used here any more
     * (a fingerprint-locked one the person chose not to unlock); it expires on the server on its own.
     */
    fun forgetOnThisDevice() {
        session.clear()
        _current.value = null
    }

    /** Ends the session on the server when it can; forgets it on the device either way. */
    suspend fun signOut() {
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
