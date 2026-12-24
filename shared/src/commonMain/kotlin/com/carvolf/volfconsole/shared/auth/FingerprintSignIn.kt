package com.carvolf.volfconsole.shared.auth

import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** How asking this phone's key for a signature ended. */
sealed interface KeySignature {
    /** ECDSA P-256 with SHA-256, DER, base64. */
    data class Signed(val signature: String) : KeySignature

    /** The person closed the prompt. */
    data object Cancelled : KeySignature

    /** The key can't be used any more (fingerprints changed). */
    data object Gone : KeySignature

    data class Failed(val message: String) : KeySignature
}

/**
 * This phone's sign-in key: a P-256 pair in secure hardware whose private half never leaves it and signs only right
 * after a strong fingerprint (never the phone PIN). Kept for one account. Platform code implements it.
 */
interface FingerprintKey {
    /** True when this phone can hold one: a strong biometric is enrolled and the OS supports it. */
    fun isAvailable(): Boolean

    /** The account the key signs in, once the server has it; null when there is none. */
    fun email(): String?

    /** The public half, base64 SPKI. */
    fun publicKey(): String?

    /** Makes a new pair in place of any earlier one and returns the public half. Needs no prompt. Null if it couldn't. */
    fun create(): String?

    /** The server took the key, for [email]. */
    fun keepFor(email: String)

    /** Asks for the fingerprint, then signs [message]. */
    suspend fun sign(message: String): KeySignature

    /** Deletes the key. */
    fun forget()
}

/** For iOS (until it has one) and previews. */
object NoFingerprintKey : FingerprintKey {
    override fun isAvailable() = false
    override fun email(): String? = null
    override fun publicKey(): String? = null
    override fun create(): String? = null
    override fun keepFor(email: String) = Unit
    override suspend fun sign(message: String): KeySignature = KeySignature.Gone
    override fun forget() = Unit
}

/** How a fingerprint sign-in ended. */
sealed interface FingerprintResult {
    data object SignedIn : FingerprintResult

    data object Cancelled : FingerprintResult

    /** The key has ended, here or on the server, and is forgotten: the password is needed once. */
    data object PasswordNeeded : FingerprintResult

    /** Offline, too many tries and so on. The key stays; try again. */
    data class Failed(val message: String) : FingerprintResult
}

/**
 * Signing in with the fingerprint alone. The console ends a session after 30 idle minutes; with this on, the phone
 * signs the server's one-time challenge and gets a new one, with no password or code. The server keeps the key 30
 * days, renewed at each sign-in, and drops it when the password changes, two-step sign-in is reset or the admin is
 * disabled. It is switched on and off with fingerprint unlock, in Account.
 */
class FingerprintSignIn(private val api: ApiClient, private val auth: AuthRepository, private val key: FingerprintKey) {
    private val _ready = MutableStateFlow(key.email() != null)

    /** This phone can sign in with the fingerprint. */
    val ready: StateFlow<Boolean> = _ready

    private val _justEnded = MutableStateFlow(false)

    /** The key ended and the password is needed once: sign-in says why. Cleared by the next sign-in key. */
    val justEnded: StateFlow<Boolean> = _justEnded

    suspend fun signIn(): FingerprintResult {
        val publicKey = key.publicKey()?.takeIf { key.email() != null } ?: return ended()
        val challenge = try {
            api.fingerprintChallenge(publicKey)
        } catch (e: ApiException) {
            // Only here does a refusal mean the key itself has ended.
            return if (e.code == ApiException.FINGERPRINT_REFUSED) ended() else FingerprintResult.Failed(e.message)
        }
        return try {
            when (val signed = key.sign(MESSAGE_PREFIX + challenge)) {
                is KeySignature.Signed -> {
                    auth.startSession(api.fingerprintSignIn(publicKey, challenge, signed.signature))
                    FingerprintResult.SignedIn
                }
                KeySignature.Cancelled -> FingerprintResult.Cancelled
                KeySignature.Gone -> ended()
                is KeySignature.Failed -> FingerprintResult.Failed(signed.message)
            }
        } catch (e: ApiException) {
            // Refused at this step it may only be a prompt left open past the challenge's two minutes: keep the key. If
            // it was revoked meanwhile, the next try's challenge says so.
            FingerprintResult.Failed(if (e.code == ApiException.FINGERPRINT_REFUSED) "That took too long. Try again." else e.message)
        }
    }

    /**
     * Gives the server a key for the signed-in [email], unless it already has this phone's. Never fails the caller: a
     * server without fingerprint sign-in, no connection, or a sign-in more than 15 minutes old (the server's rule, so a
     * stolen session can't make a key) just leaves it for after the next sign-in.
     */
    suspend fun enrol(email: String) {
        if (!key.isAvailable() || key.email()?.equals(email, ignoreCase = true) == true) return
        val publicKey = key.create() ?: return
        try {
            api.enrolFingerprint(publicKey)
            key.keepFor(email)
            _ready.value = true
            _justEnded.value = false
        } catch (_: ApiException) {
            forget()
        }
    }

    /** Switched off in Account. The key is deleted here even when the server can't be told; without it, it's no use there. */
    suspend fun turnOff() {
        val publicKey = key.publicKey()
        forget()
        if (publicKey == null || !auth.signedIn.value) return
        try {
            api.forgetFingerprint(publicKey)
        } catch (_: ApiException) {
            // It expires on the server on its own.
        }
    }

    private fun ended(): FingerprintResult {
        forget()
        _justEnded.value = true
        return FingerprintResult.PasswordNeeded
    }

    private fun forget() {
        key.forget()
        _ready.value = false
    }

    private companion object {
        /** Says what the signature is for (API-CarVolf fingerprint.ts). */
        const val MESSAGE_PREFIX = "carvolf-console-fingerprint-v1:"
    }
}
