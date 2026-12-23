package `in`.org.worg.cart.data.api

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Abstraction for storing WorgCart BFF session tokens and Room delta-sync cursors.
 * Production code MUST use [KeystoreEncryptedTokenStorage]; [InMemoryTokenStorage]
 * is intended for JVM unit tests and uninitialized preview sessions.
 */
interface TokenStorage {
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun getAccessTokenExpiresAtEpochSec(): Long
    fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long)
    fun clearTokens()

    fun getSyncCursor(resourceKey: String): String?
    fun saveSyncCursor(resourceKey: String, cursorIsoUtc: String)
}

/**
 * Thread-safe in-memory token store for JVM unit tests and fallback before Android Context init.
 */
class InMemoryTokenStorage : TokenStorage {
    @Volatile
    private var accessToken: String? = null

    @Volatile
    private var refreshToken: String? = null

    @Volatile
    private var expiresAtEpochSec: Long = 0L

    private val syncCursors = mutableMapOf<String, String>()

    @Synchronized
    override fun getAccessToken(): String? = accessToken

    @Synchronized
    override fun getRefreshToken(): String? = refreshToken

    @Synchronized
    override fun getAccessTokenExpiresAtEpochSec(): Long = expiresAtEpochSec

    @Synchronized
    override fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
        this.expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresInSeconds.coerceAtLeast(0L)
    }

    @Synchronized
    override fun clearTokens() {
        accessToken = null
        refreshToken = null
        expiresAtEpochSec = 0L
    }

    @Synchronized
    override fun getSyncCursor(resourceKey: String): String? = syncCursors[resourceKey]

    @Synchronized
    override fun saveSyncCursor(resourceKey: String, cursorIsoUtc: String) {
        syncCursors[resourceKey] = cursorIsoUtc
    }
}

/**
 * Android Keystore-backed AES-256-GCM encrypted token storage.
 * All tokens are encrypted with a hardware/Keystore-protected key and a unique
 * 12-byte GCM IV per write before persisting to private SharedPreferences.
 */
class KeystoreEncryptedTokenStorage(context: Context) : TokenStorage {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    override fun getAccessToken(): String? = readDecrypted(KEY_ACCESS_TOKEN)

    @Synchronized
    override fun getRefreshToken(): String? = readDecrypted(KEY_REFRESH_TOKEN)

    @Synchronized
    override fun getAccessTokenExpiresAtEpochSec(): Long =
        prefs.getLong(KEY_EXPIRES_AT, 0L)

    @Synchronized
    override fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long) {
        val expiresAt = (System.currentTimeMillis() / 1000L) + expiresInSeconds.coerceAtLeast(0L)
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encrypt(accessToken))
            .putString(KEY_REFRESH_TOKEN, encrypt(refreshToken))
            .putLong(KEY_EXPIRES_AT, expiresAt)
            .apply()
    }

    @Synchronized
    override fun clearTokens() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .apply()
    }

    @Synchronized
    override fun getSyncCursor(resourceKey: String): String? =
        prefs.getString("$KEY_CURSOR_PREFIX$resourceKey", null)

    @Synchronized
    override fun saveSyncCursor(resourceKey: String, cursorIsoUtc: String) {
        prefs.edit()
            .putString("$KEY_CURSOR_PREFIX$resourceKey", cursorIsoUtc)
            .apply()
    }

    private fun readDecrypted(key: String): String? {
        val encoded = prefs.getString(key, null) ?: return null
        return runCatching { decrypt(encoded) }.getOrNull()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > GCM_IV_LENGTH_BYTES) { "Invalid encrypted token payload" }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "worgcart_bff_tokens_v1"
        private const val PREFS_NAME = "worgcart_secure_session"
        private const val KEY_ACCESS_TOKEN = "enc_access_token"
        private const val KEY_REFRESH_TOKEN = "enc_refresh_token"
        private const val KEY_EXPIRES_AT = "access_token_expires_at"
        private const val KEY_CURSOR_PREFIX = "sync_cursor_"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}
