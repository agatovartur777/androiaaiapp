package com.example.aichat.data.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.aichat.CrashLog
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts API keys before they are written to DataStore.
 *
 * The AES-256 key lives in the Android Keystore under [KEY_ALIAS] and never leaves it.
 * Stored form: "enc:" + Base64(IV + ciphertext), where IV is 12 random bytes made by the Keystore (AES/GCM, 128-bit tag).
 * A value without the prefix is an old plain key. Keystore failures never throw: they are written to CrashLog
 * (once per app start) and the app keeps working.
 */
class SecretCipher(private val context: Context) {

    companion object {
        const val KEY_ALIAS = "aichat_api_key"
        const val PREFIX = "enc:"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
    }

    @Volatile
    private var cachedKey: SecretKey? = null

    @Volatile
    private var encryptFailureReported = false

    @Volatile
    private var decryptFailureReported = false

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    /** The Keystore key, created on first use. */
    private fun secretKey(): SecretKey {
        cachedKey?.let { return it }
        synchronized(this) {
            cachedKey?.let { return it }
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            val key = existing ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
                init(
                    KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .setRandomizedEncryptionRequired(true)
                        .build()
                )
                generateKey()
            }
            cachedKey = key
            return key
        }
    }

    /**
     * Encrypts [plain]. An empty value and a value that is already encrypted are returned as they are,
     * so calling this twice is safe. If the Keystore fails, the plain value is returned (and reported once).
     */
    fun encrypt(plain: String): String {
        if (plain.isEmpty() || isEncrypted(plain)) return plain
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = cipher.iv
            val data = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.encodeToString(iv + data, Base64.NO_WRAP)
        } catch (e: Exception) {
            if (!encryptFailureReported) {
                encryptFailureReported = true
                report("Не удалось зашифровать API-ключ", e)
            }
            plain
        }
    }

    /**
     * Returns the plain key. A value without the prefix is an old plain key and is returned as it is.
     * Returns null when an encrypted value cannot be opened (the key was lost or damaged); the caller treats it as empty.
     */
    fun decrypt(value: String): String? {
        if (!isEncrypted(value)) return value
        return try {
            val all = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
            require(all.size > IV_BYTES) { "encrypted value is too short" }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(TAG_BITS, all.copyOfRange(0, IV_BYTES))
            )
            String(cipher.doFinal(all.copyOfRange(IV_BYTES, all.size)), Charsets.UTF_8)
        } catch (e: Exception) {
            if (!decryptFailureReported) {
                decryptFailureReported = true
                report("Не удалось расшифровать API-ключ: ключ потерян или повреждён. Введите ключ заново", e)
            }
            null
        }
    }

    private fun report(title: String, error: Throwable) {
        runCatching { CrashLog.note(context, title, error) }
    }
}
