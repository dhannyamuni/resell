package `in`.org.worg.cart.data.api

import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor

/**
 * Provides the current Firebase App Check token (if configured) without coupling
 * the network layer directly to Firebase SDK initialization.
 */
fun interface AppCheckTokenProvider {
    fun getTokenOrNull(): String?
}

/**
 * OkHttp Interceptor for the WorgCart zero-trust BFF (/wp-json/worgcart/v1/...).
 *
 * Responsibilities:
 * - Attaches `Authorization: Bearer <jwt>` from [TokenStorage] on protected routes.
 * - Attaches `X-Firebase-AppCheck: <token>` when supplied by [AppCheckTokenProvider].
 * - Strips the internal `X-Skip-Auth` marker header so it never leaves the device.
 */
class AuthInterceptor(
    private val tokenStorage: TokenStorage,
    private val appCheckTokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { null }
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val skipAuth = original.header(HEADER_SKIP_AUTH) == "true"

        val builder = original.newBuilder()
            .removeHeader(HEADER_SKIP_AUTH)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)

        if (!skipAuth && original.header(HEADER_AUTHORIZATION).isNullOrBlank()) {
            val accessToken = tokenStorage.getAccessToken()
            if (!accessToken.isNullOrBlank()) {
                builder.header(HEADER_AUTHORIZATION, "Bearer $accessToken")
            }
        }

        val appCheckToken = appCheckTokenProvider.getTokenOrNull()
        if (!appCheckToken.isNullOrBlank()) {
            builder.header(HEADER_APP_CHECK, appCheckToken)
        }

        return chain.proceed(builder.build())
    }

    companion object {
        const val HEADER_AUTHORIZATION = "Authorization"
        const val HEADER_APP_CHECK = "X-Firebase-AppCheck"
        const val HEADER_SKIP_AUTH = "X-Skip-Auth"
        private const val USER_AGENT = "WorgCart-Android/1.0"

        /**
         * Creates an [HttpLoggingInterceptor] that is completely disabled in release builds
         * and uses BASIC (never BODY) in debug builds with sensitive headers redacted.
         */
        fun createSafeLoggingInterceptor(isDebug: Boolean): HttpLoggingInterceptor {
            return HttpLoggingInterceptor().apply {
                redactHeader(HEADER_AUTHORIZATION)
                redactHeader(HEADER_APP_CHECK)
                redactHeader("Cookie")
                redactHeader("Set-Cookie")
                level = if (isDebug) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
        }
    }
}
