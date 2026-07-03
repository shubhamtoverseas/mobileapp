package ai.maidmatch.`object`

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive values (e.g. the auth token) before they are written to DataStore so they are
 * never persisted in plaintext. Uses an AES-256-GCM key held in the Android Keystore — the key
 * material never leaves the secure hardware / TEE and is not extractable.
 *
 * Output format: `enc:v1:` + Base64(IV ‖ ciphertext+tag). The version prefix lets [decrypt]
 * recognise its own output and transparently pass through legacy plaintext values, so users who
 * are already logged in stay logged in (their next token write re-stores it encrypted).
 */
object CryptoManager {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "maidmatch_secure_token_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12          // 96-bit IV recommended for GCM
    private const val TAG_LENGTH_BITS = 128
    private const val PREFIX = "enc:v1:"

    /**
     * Preference keys whose values are sensitive (credentials / PII) and must be encrypted at rest.
     * Every preferences wrapper (DataStoreUtils, BaseActivity) routes these through
     * [encryptIfSecure] / [decryptIfSecure] so the policy lives in exactly one place.
     */
    val SECURE_KEYS: Set<String> = setOf(
        Constants.PREFERENCE_KEY_USER_TOKEN,
        Constants.PREFERENCE_KEY_USER_DATA,
        Constants.PREFERENCE_KEY_USER_EMAIL,
        Constants.PREFERENCE_KEY_USER_MOBILE,
        Constants.PREFERENCE_KEY_USER_NAME,
        Constants.PREFERENCE_KEY_SUR_NAME,
        Constants.PREFERENCE_KEY_ADDRESS,
    )

    /** Encrypts [value] when [key] is sensitive; otherwise returns it unchanged (incl. null). */
    fun encryptIfSecure(key: String, value: String?): String? =
        if (value != null && key in SECURE_KEYS) encrypt(value) else value

    /** Decrypts [raw] when [key] is sensitive; otherwise returns it unchanged. */
    fun decryptIfSecure(key: String, raw: String): String =
        if (key in SECURE_KEYS) decrypt(raw) else raw

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    private fun getOrCreateKey(): SecretKey {
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    /** Returns the encrypted, prefixed representation of [plain]. Empty input is returned as-is. */
    fun encrypt(plain: String): String {
        if (plain.isEmpty()) return plain
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherText.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
            PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            // Never silently fall back to plaintext storage for a credential.
            Log.e("CryptoManager", "encrypt failed", e)
            throw e
        }
    }

    /**
     * Reverses [encrypt]. A value without the [PREFIX] is treated as legacy plaintext and returned
     * unchanged (migration path). A corrupt/undecryptable ciphertext returns "" so the caller is
     * forced to re-authenticate rather than use a bad token.
     */
    fun decrypt(stored: String): String {
        if (!stored.startsWith(PREFIX)) return stored
        return try {
            val combined = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val cipherText = combined.copyOfRange(IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("CryptoManager", "decrypt failed", e)
            ""
        }
    }
}
