package com.carvolf.volfconsole.android

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.annotation.RequiresApi
import com.carvolf.volfconsole.app.signin.TrustedDevice
import com.carvolf.volfconsole.app.signin.TrustedOpen
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

/**
 * [TrustedDevice] on Android 11 (API 30) and later. The device token is AES-GCM encrypted with a random key, and that
 * key is wrapped with an RSA key pair in the Android Keystore whose private half only works right after the person's
 * fingerprint or screen lock, and dies when fingerprints are added or removed. Saving needs only the public half, so
 * the renewed token after each trusted sign-in is sealed without a second prompt; opening needs the prompt.
 *
 * Its own key and preferences, apart from fingerprint unlock's ([KeystoreSessionStore]): switching that off or
 * signing out doesn't touch the trusted device, and the reverse.
 */
class AndroidTrustedDevice(context: Context, private val prompter: BiometricPrompter) : TrustedDevice {
    private val prefs = context.getSharedPreferences("carvolf_trusted_device", Context.MODE_PRIVATE)

    override fun isAvailable(): Boolean = prompter.isAvailable()

    override fun email(): String? = prefs.getString(EMAIL, null)?.takeIf { prefs.getString(TOKEN, null) != null }

    override fun save(email: String, token: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !isAvailable()) return false
        return try {
            val publicKey = publicKey() ?: run {
                createKey()
                publicKey()
            } ?: return false
            val aesKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
            val aes = Cipher.getInstance(AES_TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, aesKey) }
            val sealed = aes.doFinal(token.toByteArray(Charsets.UTF_8))
            val wrapped = Cipher.getInstance(RSA_TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, publicKey, OAEP) }.doFinal(aesKey.encoded)
            prefs.edit()
                .putString(EMAIL, TrustedDevice.normalize(email))
                .putString(TOKEN, encode(sealed))
                .putString(IV, encode(aes.iv))
                .putString(WRAPPED_KEY, encode(wrapped))
                .apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun open(): TrustedOpen {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return TrustedOpen.Gone
        val cipher = try {
            val key = keyStore().getKey(KEY_ALIAS, null) as? PrivateKey ?: throw IllegalStateException("No trusted-device key.")
            Cipher.getInstance(RSA_TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key, OAEP) }
        } catch (e: Exception) {
            // KeyPermanentlyInvalidatedException and friends: fingerprints or the screen lock changed.
            forget()
            return TrustedOpen.Gone
        }
        return when (val result = prompter.prompt(cipher, "Sign In to CarVolf Console", "Confirm it's you to skip the code")) {
            is BiometricPrompter.Result.Success -> read(result.cipher)?.let { TrustedOpen.Opened(it) } ?: run {
                forget()
                TrustedOpen.Gone
            }
            // An error (too many tries, say) is treated like closing the prompt: a code this time, the token kept.
            BiometricPrompter.Result.Cancelled, is BiometricPrompter.Result.Error -> TrustedOpen.Cancelled
        }
    }

    override fun forget() {
        prefs.edit().clear().apply()
        runCatching { keyStore().deleteEntry(KEY_ALIAS) }
    }

    private fun read(cipher: Cipher): String? = try {
        val aesKey = SecretKeySpec(cipher.doFinal(decode(prefs.getString(WRAPPED_KEY, null) ?: return null)), "AES")
        val aes = Cipher.getInstance(AES_TRANSFORMATION)
        aes.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(128, decode(prefs.getString(IV, null) ?: return null)))
        String(aes.doFinal(decode(prefs.getString(TOKEN, null) ?: return null)), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }

    /** A software copy of the public key: encrypting with it needs no prompt. */
    private fun publicKey(): PublicKey? {
        val certificate = keyStore().getCertificate(KEY_ALIAS) ?: return null
        return KeyFactory.getInstance(certificate.publicKey.algorithm).generatePublic(X509EncodedKeySpec(certificate.publicKey.encoded))
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun createKey() {
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE).apply {
            initialize(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build(),
            )
        }.generateKeyPair()
    }

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "carvolf_trusted_device_key"
        const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
        const val RSA_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"

        // SHA-256 for the digest and SHA-1 for MGF1: the combination every Android Keystore supports.
        val OAEP = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT)

        const val EMAIL = "email"
        const val TOKEN = "token"
        const val IV = "token_iv"
        const val WRAPPED_KEY = "wrapped_key"
    }
}

private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)
