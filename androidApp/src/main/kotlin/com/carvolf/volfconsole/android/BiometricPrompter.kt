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
import java.security.Signature
import javax.crypto.Cipher
import kotlin.coroutines.resume

/**
 * The platform BiometricPrompt on Android 11 (API 30) and later. Fingerprint unlock and the trusted-device token take a
 * strong biometric, with the phone PIN, pattern or password as the fallback, to unlock a Keystore [Cipher]. Fingerprint
 * sign-in takes the strong biometric only, to unlock a [Signature].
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
    suspend fun prompt(cipher: Cipher, title: String, subtitle: String?): Result =
        when (val answer = ask(BiometricPrompt.CryptoObject(cipher), title, subtitle, orPhonePin = true)) {
            is Answer.Success -> answer.opened.cipher?.let { Result.Success(it) } ?: Result.Error("Try again.")
            Answer.Cancelled -> Result.Cancelled
            is Answer.Error -> Result.Error(answer.message)
        }

    @RequiresApi(Build.VERSION_CODES.R)
    suspend fun promptToSign(signature: Signature, title: String): SignResult =
        when (val answer = ask(BiometricPrompt.CryptoObject(signature), title, null, orPhonePin = false)) {
            is Answer.Success -> answer.opened.signature?.let { SignResult.Success(it) } ?: SignResult.Error("Try again.")
            Answer.Cancelled -> SignResult.Cancelled
            is Answer.Error -> SignResult.Error(answer.message)
        }

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun ask(crypto: BiometricPrompt.CryptoObject, title: String, subtitle: String?, orPhonePin: Boolean): Answer = withContext(Dispatchers.Main) {
        val activity = currentActivity() ?: return@withContext Answer.Error("Open the app and try again.")
        suspendCancellableCoroutine<Answer> { continuation ->
            val cancel = CancellationSignal()
            // A cancellation handler must never throw: an exception here crashes the app, not just the prompt.
            continuation.invokeOnCancellation { runCatching { cancel.cancel() } }
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .apply { if (subtitle != null) setSubtitle(subtitle) }
                .apply {
                    if (orPhonePin) {
                        setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
                    } else {
                        setAllowedAuthenticators(BIOMETRIC_STRONG)
                        // Required without the phone PIN, which has its own button there.
                        setNegativeButton("Cancel", activity.mainExecutor) { _, _ -> if (continuation.isActive) continuation.resume(Answer.Cancelled) }
                    }
                }
                .build()
            prompt.authenticate(
                crypto,
                cancel,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val opened = result.cryptoObject
                        if (continuation.isActive) {
                            continuation.resume(if (opened != null) Answer.Success(opened) else Answer.Error("Try again."))
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (!continuation.isActive) return
                        val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        continuation.resume(if (cancelled) Answer.Cancelled else Answer.Error(errString.toString()))
                    }

                    // A finger that didn't match: the prompt stays open and says so itself.
                    override fun onAuthenticationFailed() = Unit
                },
            )
        }
    }

    private sealed interface Answer {
        data class Success(val opened: BiometricPrompt.CryptoObject) : Answer
        data object Cancelled : Answer
        data class Error(val message: String) : Answer
    }

    sealed interface SignResult {
        data class Success(val signature: Signature) : SignResult
        data object Cancelled : SignResult
        data class Error(val message: String) : SignResult
    }

    sealed interface Result {
        data class Success(val cipher: Cipher) : Result
        data object Cancelled : Result
        data class Error(val message: String) : Result
    }
}
