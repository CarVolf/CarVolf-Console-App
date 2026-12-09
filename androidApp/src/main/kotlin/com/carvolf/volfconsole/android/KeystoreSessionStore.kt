package com.carvolf.volfconsole.android

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.annotation.RequiresApi
import com.carvolf.volfconsole.shared.auth.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

/**
 * The session token, encrypted with keys that never leave the Android Keystore. It is kept one of two ways:
 *
 * - **Normal:** AES-GCM with a key that needs nothing to use. If the key is gone (app data restored elsewhere,
 *   key invalidated) the token can't be read and the person signs in again.
 * - **Fingerprint-locked** ("Unlock with fingerprint" in Account): the token is AES-GCM encrypted with a random
 *   key, and that key is wrapped with an RSA key pair whose private half only works right after the person's
 *   fingerprint or phone PIN. Sealing needs only the public half, so a fresh sign-in is sealed without a prompt;
 *   opening needs the prompt. Once opened the token lives in memory until [lock] or the process ends.
 *
 * The fingerprint setting survives sign-out.
 */
class KeystoreSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences("carvolf_session", Context.MODE_PRIVATE)

    @Volatile private var unlockedToken: String? = null

    private val state = MutableStateFlow(readPlainToken() != null || hasLockedToken())
    override val signedIn: StateFlow<Boolean> = state

    private val lockedState = MutableStateFlow(hasLockedToken())

    /** A fingerprint-locked token is stored and not opened yet. */
    val locked: StateFlow<Boolean> = lockedState

    private val biometricState = MutableStateFlow(prefs.getBoolean(BIO_ENABLED, false))
    val biometricEnabled: StateFlow<Boolean> = biometricState

    override fun token(): String? = unlockedToken ?: readPlainToken()

    override fun saveToken(token: String) {
        if (biometricState.value && sealLocked(token)) {
            unlockedToken = token
            lockedState.value = false
        } else {
            savePlain(token)
        }
        state.value = true
    }

    /** Forgets the token. The fingerprint setting stays, so the next sign-in is locked again. */
    override fun clear() {
        prefs.edit { SESSION_KEYS.forEach(::remove) }
        unlockedToken = null
        lockedState.value = false
        state.value = false
    }

    /** The email only, in plain preferences: it is not a secret, and it stays after sign-out. */
    override fun lastEmail(): String? = prefs.getString(LAST_EMAIL, null)

    override fun saveLastEmail(email: String) = prefs.edit { putString(LAST_EMAIL, email) }

    /** Drops the opened token from memory: the next use asks for the fingerprint again. */
    fun lock() {
        if (!hasLockedToken() || unlockedToken == null) return
        unlockedToken = null
        lockedState.value = true
    }

    /**
     * A cipher for the fingerprint prompt that opens the locked token. Throws when the key can't be used any more
     * (fingerprints added or removed, screen lock removed); the caller then calls [dropLock].
     */
    @RequiresApi(Build.VERSION_CODES.R)
    fun unlockCipher(): Cipher {
        val key = keyStore().getKey(BIO_KEY_ALIAS, null) as? PrivateKey ?: throw IllegalStateException("No fingerprint key.")
        return Cipher.getInstance(RSA_TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key, OAEP) }
    }

    /** After the prompt succeeded with [unlockCipher]: opens the token. False when it can't be read. */
    fun completeUnlock(cipher: Cipher): Boolean {
        val token = try {
            val aesKey = SecretKeySpec(cipher.doFinal(decode(prefs.getString(BIO_WRAPPED_KEY, null) ?: return false)), "AES")
            val aes = Cipher.getInstance(AES_TRANSFORMATION)
            aes.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(128, decode(prefs.getString(BIO_IV, null) ?: return false)))
            String(aes.doFinal(decode(prefs.getString(BIO_TOKEN, null) ?: return false)), Charsets.UTF_8)
        } catch (e: Exception) {
            return false
        }
        unlockedToken = token
        lockedState.value = false
        return true
    }

    /**
     * A cipher for the prompt that confirms switching fingerprint unlock on. It makes a new key, so the key always
     * matches the fingerprints enrolled now.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    fun enableCipher(): Cipher {
        deleteBioKey()
        createBioKey()
        return unlockCipher()
    }

    /** After the prompt succeeded with [enableCipher]: seals the current token and switches the setting on. */
    fun completeEnable(): Boolean {
        val token = token() ?: return false
        if (!sealLocked(token)) return false
        unlockedToken = token
        prefs.edit {
            remove(TOKEN)
            remove(TOKEN_IV)
            putBoolean(BIO_ENABLED, true)
        }
        biometricState.value = true
        lockedState.value = false
        return true
    }

    /** Switches fingerprint unlock off. An opened session stays signed in, stored the normal way again. */
    fun disableBiometric() {
        val token = token()
        prefs.edit {
            BIO_SESSION_KEYS.forEach(::remove)
            putBoolean(BIO_ENABLED, false)
        }
        deleteBioKey()
        biometricState.value = false
        unlockedToken = null
        lockedState.value = false
        if (token != null) savePlain(token) else if (readPlainToken() == null) clear()
    }

    /** The locked token can't be opened any more: forget the session and the dead key. The setting stays on. */
    fun dropLock() {
        deleteBioKey()
        clear()
    }

    private fun hasLockedToken() = prefs.getString(BIO_TOKEN, null) != null

    /**
     * Seals [token] for fingerprint unlock with the public key; needs no prompt. Makes the key first when it's gone
     * (dropped after the fingerprints changed). False if there's no usable key; the caller stores it normally.
     */
    private fun sealLocked(token: String): Boolean {
        val publicKey = try {
            bioPublicKey() ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                createBioKey()
                bioPublicKey()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        } ?: return false
        return try {
            val aesKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
            val aes = Cipher.getInstance(AES_TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, aesKey) }
            val sealed = aes.doFinal(token.toByteArray(Charsets.UTF_8))
            val wrapped = Cipher.getInstance(RSA_TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, publicKey, OAEP) }.doFinal(aesKey.encoded)
            prefs.edit {
                putString(BIO_TOKEN, encode(sealed))
                putString(BIO_IV, encode(aes.iv))
                putString(BIO_WRAPPED_KEY, encode(wrapped))
                remove(TOKEN)
                remove(TOKEN_IV)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    /** A software copy of the public key: encrypting with it needs no fingerprint. */
    private fun bioPublicKey(): PublicKey? {
        val certificate = keyStore().getCertificate(BIO_KEY_ALIAS) ?: return null
        return KeyFactory.getInstance(certificate.publicKey.algorithm).generatePublic(X509EncodedKeySpec(certificate.publicKey.encoded))
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun createBioKey() {
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE).apply {
            initialize(
                KeyGenParameterSpec.Builder(BIO_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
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

    private fun deleteBioKey() {
        runCatching { keyStore().deleteEntry(BIO_KEY_ALIAS) }
    }

    private fun savePlain(token: String) {
        val cipher = Cipher.getInstance(AES_TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, plainKey()) }
        val sealed = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        prefs.edit {
            putString(TOKEN, encode(sealed))
            putString(TOKEN_IV, encode(cipher.iv))
            BIO_SESSION_KEYS.forEach(::remove)
        }
    }

    private fun readPlainToken(): String? {
        val sealed = prefs.getString(TOKEN, null) ?: return null
        val iv = prefs.getString(TOKEN_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, plainKey(), GCMParameterSpec(128, decode(iv)))
            String(cipher.doFinal(decode(sealed)), Charsets.UTF_8)
        } catch (e: Exception) {
            // Only the normal token is dropped; a fingerprint-locked one is never read here.
            prefs.edit {
                remove(TOKEN)
                remove(TOKEN_IV)
            }
            null
        }
    }

    private fun plainKey(): SecretKey {
        (keyStore().getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "carvolf_session_key"
        const val BIO_KEY_ALIAS = "carvolf_session_biometric_key"
        const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
        const val RSA_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"

        // SHA-256 for the digest and SHA-1 for MGF1: the combination every Android Keystore supports.
        val OAEP = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT)

        const val TOKEN = "token"
        const val TOKEN_IV = "token_iv"
        const val BIO_TOKEN = "bio_token"
        const val BIO_IV = "bio_token_iv"
        const val BIO_WRAPPED_KEY = "bio_wrapped_key"
        const val BIO_ENABLED = "bio_enabled"
        const val LAST_EMAIL = "last_email"

        val BIO_SESSION_KEYS = listOf(BIO_TOKEN, BIO_IV, BIO_WRAPPED_KEY)
        val SESSION_KEYS = listOf(TOKEN, TOKEN_IV) + BIO_SESSION_KEYS
    }
}

private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

private inline fun SharedPreferences.edit(block: SharedPreferences.Editor.() -> Unit) {
    edit().apply(block).apply()
}
