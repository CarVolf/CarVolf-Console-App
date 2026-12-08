package com.carvolf.volfconsole.android

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import com.carvolf.volfconsole.app.signin.BiometricLock
import com.carvolf.volfconsole.app.signin.UnlockResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import javax.crypto.Cipher
import kotlin.coroutines.resume

/**
 * [BiometricLock] on Android 11 (API 30) and later, with the platform BiometricPrompt: a strong biometric, with the
 * phone PIN, pattern or password as the fallback. Older Android versions don't offer it, because a Keystore key
 * that also accepts the PIN needs API 30. [currentActivity] is the activity the prompt shows over.
 */
class AndroidBiometricLock(
    private val context: Context,
    private val store: KeystoreSessionStore,
    private val currentActivity: () -> Activity?,
) : BiometricLock {
    override val enabled: StateFlow<Boolean> = store.biometricEnabled
    override val locked: StateFlow<Boolean> = store.locked

    override fun isAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        // A phone that refuses the check (a SecurityException, say) just doesn't offer the option: never a crash.
        return try {
            manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun enable(): UnlockResult {
        if (!isAvailable()) return UnlockResult.Failed("Add a fingerprint in your phone's settings first.")
        if (store.token() == null) return UnlockResult.Failed("Sign in first.")
        val cipher = try {
            store.enableCipher()
        } catch (e: Exception) {
            return UnlockResult.Failed("This phone couldn't set up fingerprint unlock.")
        }
        return when (val result = prompt(cipher, "Turn On Fingerprint Unlock", "Confirm it's you")) {
            is PromptResult.Success -> if (store.completeEnable()) UnlockResult.Unlocked else UnlockResult.Failed("Fingerprint unlock couldn't be turned on. Try again.")
            PromptResult.Cancelled -> UnlockResult.Cancelled
            is PromptResult.Error -> UnlockResult.Failed(result.message)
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
        return when (val result = prompt(cipher, "Unlock CarVolf Console", null)) {
            is PromptResult.Success -> if (store.completeUnlock(result.cipher)) {
                UnlockResult.Unlocked
            } else {
                store.dropLock()
                UnlockResult.SignInAgain(CHANGED)
            }
            PromptResult.Cancelled -> UnlockResult.Cancelled
            is PromptResult.Error -> UnlockResult.Failed(result.message)
        }
    }

    override fun disable() = store.disableBiometric()

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun prompt(cipher: Cipher, title: String, subtitle: String?): PromptResult = withContext(Dispatchers.Main) {
        val activity = currentActivity() ?: return@withContext PromptResult.Error("Open the app and try again.")
        suspendCancellableCoroutine<PromptResult> { continuation ->
            val cancel = CancellationSignal()
            // A cancellation handler must never throw: an exception here crashes the app, not just the prompt.
            continuation.invokeOnCancellation { runCatching { cancel.cancel() } }
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .apply { if (subtitle != null) setSubtitle(subtitle) }
                .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
                .build()
            prompt.authenticate(
                BiometricPrompt.CryptoObject(cipher),
                cancel,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val opened = result.cryptoObject?.cipher
                        if (continuation.isActive) {
                            continuation.resume(if (opened != null) PromptResult.Success(opened) else PromptResult.Error("Try again."))
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (!continuation.isActive) return
                        val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        continuation.resume(if (cancelled) PromptResult.Cancelled else PromptResult.Error(errString.toString()))
                    }

                    // A finger that didn't match: the prompt stays open and says so itself.
                    override fun onAuthenticationFailed() = Unit
                },
            )
        }
    }

    private sealed interface PromptResult {
        data class Success(val cipher: Cipher) : PromptResult
        data object Cancelled : PromptResult
        data class Error(val message: String) : PromptResult
    }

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
