package com.carvolf.volfconsole.android

import android.app.Activity
import com.carvolf.volfconsole.app.signin.BiometricLock
import com.carvolf.volfconsole.app.signin.UnlockResult
import kotlinx.coroutines.flow.StateFlow
import java.lang.ref.WeakReference

/**
 * [BiometricLock] on Android 11 (API 30) and later, through [BiometricPrompter]: a strong biometric, with the phone
 * PIN, pattern or password as the fallback.
 */
class AndroidBiometricLock(
    private val store: KeystoreSessionStore,
    private val prompter: BiometricPrompter,
) : BiometricLock {
    override val enabled: StateFlow<Boolean> = store.biometricEnabled
    override val locked: StateFlow<Boolean> = store.locked

    override fun isAvailable(): Boolean = prompter.isAvailable()

    override suspend fun enable(): UnlockResult {
        if (!isAvailable()) return UnlockResult.Failed("Add a fingerprint in your phone's settings first.")
        if (store.token() == null) return UnlockResult.Failed("Sign in first.")
        val cipher = try {
            store.enableCipher()
        } catch (e: Exception) {
            return UnlockResult.Failed("This phone couldn't set up fingerprint unlock.")
        }
        return when (val result = prompter.prompt(cipher, "Turn On Fingerprint Unlock", "Confirm it's you")) {
            is BiometricPrompter.Result.Success -> if (store.completeEnable()) UnlockResult.Unlocked else UnlockResult.Failed("Fingerprint unlock couldn't be turned on. Try again.")
            BiometricPrompter.Result.Cancelled -> UnlockResult.Cancelled
            is BiometricPrompter.Result.Error -> UnlockResult.Failed(result.message)
        }
    }

    override suspend fun unlock(): UnlockResult {
        val cipher = try {
            store.unlockCipher()
        } catch (e: Exception) {
            // KeyPermanentlyInvalidatedException and friends: fingerprints or the screen lock changed.
            store.dropLock()
            return UnlockResult.SignInAgain(CHANGED)
        }
        return when (val result = prompter.prompt(cipher, "Unlock CarVolf Console", null)) {
            is BiometricPrompter.Result.Success -> if (store.completeUnlock(result.cipher)) {
                UnlockResult.Unlocked
            } else {
                store.dropLock()
                UnlockResult.SignInAgain(CHANGED)
            }
            BiometricPrompter.Result.Cancelled -> UnlockResult.Cancelled
            is BiometricPrompter.Result.Error -> UnlockResult.Failed(result.message)
        }
    }

    override fun disable() = store.disableBiometric()

    private companion object {
        const val CHANGED = "Your phone's fingerprints or screen lock changed, so sign in with your password once."
    }
}

/** The activity in front, for [AndroidBiometricLock]'s prompt. Weak, so a finished activity can be collected. */
class ActivityTracker {
    private var current = WeakReference<Activity>(null)
    fun get(): Activity? = current.get()?.takeUnless { it.isFinishing || it.isDestroyed }
    fun set(activity: Activity) {
        current = WeakReference(activity)
    }
    fun clear(activity: Activity) {
        if (current.get() === activity) current = WeakReference(null)
    }
}
