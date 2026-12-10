package com.carvolf.volfconsole.app.signin

/** How opening the trusted-device token ended. */
sealed interface TrustedOpen {
    data class Opened(val token: String) : TrustedOpen {
        override fun toString() = "Opened(…)"
    }

    /** The person closed the prompt. The token stays; this sign-in asks for a code. */
    data object Cancelled : TrustedOpen

    /** The token can't be opened any more (fingerprints or screen lock changed). It's forgotten; a code is needed. */
    data object Gone : TrustedOpen
}

/**
 * "Trust this phone": after an authenticator code the server can hand back a device token that replaces the code at
 * the next sign-in (password still needed) for 30 days, renewed at each use. The token is sealed with a device key
 * that only opens after the person's fingerprint or screen lock, so a phone and a password aren't enough on their own.
 * It is kept for one email, survives sign-out, and is never shown or logged. Platform code implements it (Android:
 * Keystore and BiometricPrompt).
 */
interface TrustedDevice {
    /** True when this phone can keep a token: a strong biometric is enrolled and the OS supports a sealed key. */
    fun isAvailable(): Boolean

    /** The email the kept token belongs to (trimmed, lower case), or null. Needs no prompt. */
    fun email(): String?

    /** Seals [token] for [email], replacing any earlier one. Needs no prompt. False if this phone couldn't keep it. */
    fun save(email: String, token: String): Boolean

    /** Asks for the fingerprint or screen lock, then opens the kept token. */
    suspend fun open(): TrustedOpen

    /** Forgets the token on this phone. */
    fun forget()

    companion object {
        /** How the server writes the email (trimmed, lower case), so a token is only sent for its own account. */
        fun normalize(email: String) = email.trim().lowercase()
    }
}

/** For iOS (until it has one) and previews. */
object NoTrustedDevice : TrustedDevice {
    override fun isAvailable() = false
    override fun email(): String? = null
    override fun save(email: String, token: String) = false
    override suspend fun open(): TrustedOpen = TrustedOpen.Gone
    override fun forget() = Unit
}
