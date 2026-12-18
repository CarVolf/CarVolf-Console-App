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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.crypto.Cipher
import kotlin.coroutines.resume

/**
 * The platform BiometricPrompt on Android 11 (API 30) and later, shared by fingerprint unlock and the trusted-device
 * token: a strong biometric, with the phone PIN, pattern or password as the fallback, unlocking a Keystore [Cipher].
 * Older Android versions don't offer it, because a Keystore key that also accepts the PIN needs API 30.
 * [currentActivity] is the activity the prompt shows over.
 */
class BiometricPrompter(private val context: Context, private val currentActivity: () -> Activity?) {
    fun isAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        // A phone that refuses the check (a SecurityException, say) just doesn't offer the option: never a crash.
        return try {
            manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (e: Exception) {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    suspend fun prompt(cipher: Cipher, title: String, subtitle: String?): Result = withContext(Dispatchers.Main) {
        val activity = currentActivity() ?: return@withContext Result.Error("Open the app and try again.")
        suspendCancellableCoroutine<Result> { continuation ->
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
                            continuation.resume(if (opened != null) Result.Success(opened) else Result.Error("Try again."))
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (!continuation.isActive) return
                        val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        continuation.resume(if (cancelled) Result.Cancelled else Result.Error(errString.toString()))
                    }

                    // A finger that didn't match: the prompt stays open and says so itself.
                    override fun onAuthenticationFailed() = Unit
                },
            )
        }
    }

    sealed interface Result {
        data class Success(val cipher: Cipher) : Result
        data object Cancelled : Result
        data class Error(val message: String) : Result
    }
}
