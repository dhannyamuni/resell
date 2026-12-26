package `in`.org.worg.cart.data.api

import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Result of calling `POST /wp-json/worgcart/v1/auth/refresh`.
 */
data class RefreshedTokenPair(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long
)

/**
 * Synchronous callback used by [TokenRefreshAuthenticator] to rotate the refresh token
 * and obtain a new short-lived access JWT. Must use a separate non-authenticated client
 * so it cannot trigger recursive 401 refreshes.
 */
fun interface TokenRefresher {
    fun refresh(refreshToken: String): RefreshedTokenPair?
}

/**
 * Single-flight OkHttp [Authenticator] for handling HTTP 401 responses.
 * Production code uses [in.org.worg.cart.data.auth.WorgCartTokenAuthenticator];
 * this class is retained for compatibility with legacy unit tests and helpers.
 *
 * Guarantees:
 * - Never attempts to refresh on `/auth/` endpoints (prevents recursion on bad credentials).
 * - Caps retry depth to avoid infinite loops.
 * - Uses a synchronized lock so concurrent 401 responses share a single refresh call.
 * - Clears tokens and triggers [onSessionExpired] if refresh fails.
 */
class TokenRefreshAuthenticator(
    private val tokenStorage: TokenStorage,
    private val tokenRefresher: TokenRefresher,
    private val onSessionExpired: () -> Unit = {}
) : Authenticator {

    private val refreshLock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        val path = request.url.encodedPath

        // Never attempt token refresh on authentication endpoints or after retry cap.
        if (path.contains("/auth/") || responseCount(response) >= MAX_RETRY_COUNT) {
            return null
        }

        val failedAuthHeader = request.header(AuthInterceptor.HEADER_AUTHORIZATION)
        val failedToken = failedAuthHeader?.removePrefix("Bearer ")?.trim()

        synchronized(refreshLock) {
            val latestToken = tokenStorage.getAccessToken()

            // Another thread already refreshed the token while we waited on the lock.
            if (!latestToken.isNullOrBlank() && latestToken != failedToken) {
                return request.newBuilder()
                    .header(AuthInterceptor.HEADER_AUTHORIZATION, "Bearer $latestToken")
                    .build()
            }

            val currentRefreshToken = tokenStorage.getRefreshToken()
            if (currentRefreshToken.isNullOrBlank()) {
                tokenStorage.clearTokens()
                onSessionExpired()
                return null
            }

            val refreshed = runCatching { tokenRefresher.refresh(currentRefreshToken) }.getOrNull()
            return if (refreshed != null && refreshed.accessToken.isNotBlank()) {
                tokenStorage.saveTokens(
                    accessToken = refreshed.accessToken,
                    refreshToken = refreshed.refreshToken,
                    expiresInSeconds = refreshed.expiresInSeconds
                )
                request.newBuilder()
                    .header(AuthInterceptor.HEADER_AUTHORIZATION, "Bearer ${refreshed.accessToken}")
                    .build()
            } else {
                tokenStorage.clearTokens()
                onSessionExpired()
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        private const val MAX_RETRY_COUNT = 2
    }
}
