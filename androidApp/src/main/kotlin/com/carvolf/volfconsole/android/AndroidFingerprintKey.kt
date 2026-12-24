package com.carvolf.volfconsole.android

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.annotation.RequiresApi
import com.carvolf.volfconsole.shared.auth.FingerprintKey
import com.carvolf.volfconsole.shared.auth.KeySignature
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * [FingerprintKey] on Android 11 (API 30) and later: a P-256 key in the Android Keystore. Each signature needs its own
 * strong biometric; the phone PIN isn't accepted, because this key alone signs in. It dies when fingerprints are added
 * or removed. Only the account's email is kept beside it.
 */
class AndroidFingerprintKey(context: Context, private val prompter: BiometricPrompter) : FingerprintKey {
    private val prefs = context.getSharedPreferences("carvolf_fingerprint_sign_in", Context.MODE_PRIVATE)

    override fun isAvailable(): Boolean = prompter.isAvailable()

    override fun email(): String? = prefs.getString(EMAIL, null)

    override fun publicKey(): String? = try {
        keyStore().getCertificate(KEY_ALIAS)?.publicKey?.encoded?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
    } catch (e: Exception) {
        null
    }

    override fun create(): String? {
        forget()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !isAvailable()) return null
        return try {
            generate()
            publicKey()
        } catch (e: Exception) {
            null
        }
    }

    override fun keepFor(email: String) = prefs.edit().putString(EMAIL, email).apply()

    override suspend fun sign(message: String): KeySignature {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return KeySignature.Gone
        val signature = try {
            val key = keyStore().getKey(KEY_ALIAS, null) as? PrivateKey ?: return KeySignature.Gone
            Signature.getInstance("SHA256withECDSA").apply { initSign(key) }
        } catch (e: Exception) {
            // KeyPermanentlyInvalidatedException and friends: the fingerprints changed.
            return KeySignature.Gone
        }
        return when (val result = prompter.promptToSign(signature, "Sign In to CarVolf Console")) {
            is BiometricPrompter.SignResult.Success -> try {
                result.signature.update(message.toByteArray(Charsets.UTF_8))
                KeySignature.Signed(Base64.encodeToString(result.signature.sign(), Base64.NO_WRAP))
            } catch (e: Exception) {
                KeySignature.Failed("The fingerprint couldn't be used. Try again.")
            }
            BiometricPrompter.SignResult.Cancelled -> KeySignature.Cancelled
            is BiometricPrompter.SignResult.Error -> KeySignature.Failed(result.message)
        }
    }

    override fun forget() {
        prefs.edit().clear().apply()
        runCatching { keyStore().deleteEntry(KEY_ALIAS) }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun generate() {
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE).apply {
            initialize(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build(),
            )
        }.generateKeyPair()
    }

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "carvolf_fingerprint_sign_in_key"
        const val EMAIL = "email"
    }
}
