package com.carvolf.volfconsole.app.signin

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** How a fingerprint (or phone PIN) prompt ended. */
sealed interface UnlockResult {
    data object Unlocked : UnlockResult

    /** The person closed the prompt. Nothing changed; they can try again. */
    data object Cancelled : UnlockResult

    /** The locked session can't be opened any more (fingerprints changed, screen lock removed). It's gone; sign in again. */
    data class SignInAgain(val message: String) : UnlockResult

    data class Failed(val message: String) : UnlockResult
}

/**
 * "Unlock with fingerprint": the stored session token is sealed with a device key that only opens after the
 * person's fingerprint (or phone PIN), so the app asks for it when it opens. The password is never stored,
 * and the setting is switched on from Account, never the sign-in screen. With it on, FingerprintSignIn (shared) also
 * gets a new session once the old one has ended.
 * Platform code implements it (Android: Keystore and BiometricPrompt).
 */
interface BiometricLock {
    /** True when this device can do it: a strong biometric is enrolled and the OS supports a sealed key. */
    fun isAvailable(): Boolean

    /** The person switched it on for this phone. Stays on across sign-outs until switched off. */
    val enabled: StateFlow<Boolean>

    /** A sealed session is waiting for the fingerprint. */
    val locked: StateFlow<Boolean>

    /** Asks for the fingerprint, then seals the current session. */
    suspend fun enable(): UnlockResult

    /** Asks for the fingerprint, then opens the sealed session. */
    suspend fun unlock(): UnlockResult

    /** Switches it off: the session stays signed in, sealed only with the normal device key again. */
    fun disable()
}

/** For iOS (until it has one) and previews. */
object NoBiometricLock : BiometricLock {
    override fun isAvailable() = false
    override val enabled: StateFlow<Boolean> = MutableStateFlow(false)
    override val locked: StateFlow<Boolean> = MutableStateFlow(false)
    override suspend fun enable(): UnlockResult = UnlockResult.Failed("This device can't use fingerprint unlock.")
    override suspend fun unlock(): UnlockResult = UnlockResult.Unlocked
    override fun disable() = Unit
}
