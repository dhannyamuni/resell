package `in`.org.worg.cart.data.api

import android.content.Context
import `in`.org.worg.cart.data.auth.EncryptedWorgCartTokenStore

/**
 * Abstraction for storing WorgCart BFF session tokens and Room delta-sync cursors.
 * Production code uses [EncryptedWorgCartTokenStore] (via [WorgCartTokenStoreAdapter]);
 * [KeystoreEncryptedTokenStorage] delegates to the same single encrypted store so there
 * is only one token preferences file on disk (`worgcart_auth_encrypted_prefs.xml`).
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
 * Consolidated encrypted token storage backed by the single [EncryptedWorgCartTokenStore]
 * source of truth (`worgcart_auth_encrypted_prefs.xml`).
 */
class KeystoreEncryptedTokenStorage(context: Context) : TokenStorage {

    private val delegate = EncryptedWorgCartTokenStore(context.applicationContext)

    override fun getAccessToken(): String? = delegate.getAccessToken()
    override fun getRefreshToken(): String? = delegate.getRefreshToken()
    override fun getAccessTokenExpiresAtEpochSec(): Long = delegate.getExpiresAtEpochSec()

    override fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long) {
        delegate.saveTokens(accessToken, refreshToken, expiresInSeconds)
    }

    override fun clearTokens() = delegate.clear()
    override fun getSyncCursor(resourceKey: String): String? = delegate.getSyncCursor(resourceKey)

    override fun saveSyncCursor(resourceKey: String, cursorIsoUtc: String) {
        delegate.saveSyncCursor(resourceKey, cursorIsoUtc)
    }
}
