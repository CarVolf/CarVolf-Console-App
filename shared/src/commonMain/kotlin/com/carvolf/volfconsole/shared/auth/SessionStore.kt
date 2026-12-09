package com.carvolf.volfconsole.shared.auth

import kotlinx.coroutines.flow.StateFlow

/**
 * Where the session token lives. Platform code implements it:
 * Android encrypts with a Keystore key (androidApp), iOS will use the Keychain. Never plain storage.
 */
interface SessionStore {
    /** True while a token is stored. Turns false on sign-out or when the server answers 401. */
    val signedIn: StateFlow<Boolean>

    fun token(): String?

    fun saveToken(token: String)

    /** Forgets the token. */
    fun clear()

    /** The email of the last sign-in on this phone, to fill in next time. Not a secret; kept after sign-out. */
    fun lastEmail(): String? = null

    fun saveLastEmail(email: String) {}
}

/** In-memory store for tests and previews. */
class InMemorySessionStore : SessionStore {
    private val state = kotlinx.coroutines.flow.MutableStateFlow(false)
    override val signedIn: StateFlow<Boolean> = state
    private var token: String? = null

    override fun token() = token
    override fun saveToken(token: String) {
        this.token = token
        state.value = true
    }
    override fun clear() {
        token = null
        state.value = false
    }

    private var email: String? = null
    override fun lastEmail() = email
    override fun saveLastEmail(email: String) {
        this.email = email
    }
}
