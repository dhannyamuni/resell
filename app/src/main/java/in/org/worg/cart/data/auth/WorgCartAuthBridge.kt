package `in`.org.worg.cart.data.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.firebase.auth.FirebaseAuth
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import `in`.org.worg.cart.BuildConfig
import `in`.org.worg.cart.data.api.AppCheckTokenProvider
import `in`.org.worg.cart.data.api.TokenStorage
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooCustomerAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// ---------------------------------------------------------------------------
// Moshi DTOs matching `worgcart-auth-bridge.php` contract
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class WorgCartAuthExchangeRequest(
    @Json(name = "id_token") val idToken: String,
    @Json(name = "device_id") val deviceId: String
)

@JsonClass(generateAdapter = true)
data class WorgCartRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "device_id") val deviceId: String
)

@JsonClass(generateAdapter = true)
data class WorgCartLogoutRequest(
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "all") val all: Boolean = false
)

@JsonClass(generateAdapter = true)
data class WorgCartAddressDto(
    @Json(name = "first_name") val firstName: String = "",
    @Json(name = "last_name") val lastName: String = "",
    @Json(name = "address_1") val address1: String = "",
    @Json(name = "address_2") val address2: String = "",
    @Json(name = "city") val city: String = "",
    @Json(name = "state") val state: String = "",
    @Json(name = "postcode") val postcode: String = "",
    @Json(name = "country") val country: String = "IN",
    @Json(name = "email") val email: String = "",
    @Json(name = "phone") val phone: String = ""
)

@JsonClass(generateAdapter = true)
data class WorgCartUserDto(
    @Json(name = "id") val id: Int,
    @Json(name = "email") val email: String = "",
    @Json(name = "display_name") val displayName: String = "",
    @Json(name = "first_name") val firstName: String = "",
    @Json(name = "last_name") val lastName: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "roles") val roles: List<String> = emptyList(),
    @Json(name = "billing") val billing: WorgCartAddressDto? = null
) {
    fun primaryRole(): String {
        val normalized = roles.map { it.lowercase() }.toSet()
        return when {
            "administrator" in normalized -> "administrator"
            "shop_manager" in normalized -> "shop_manager"
            "vendor" in normalized -> "vendor"
            "reseller" in normalized -> "reseller"
            "vendor_pending" in normalized -> "vendor_pending"
            "reseller_pending" in normalized -> "reseller_pending"
            else -> "customer"
        }
    }

    fun toWooCustomer(): WooCustomer {
        val parts = displayName.trim().split(" ", limit = 2)
        val resolvedFirst = firstName.ifBlank { parts.getOrNull(0).orEmpty() }
        val resolvedLast = lastName.ifBlank { parts.getOrNull(1).orEmpty() }
        val primary = primaryRole()
        val billingAddr = billing?.let {
            WooCustomerAddress(
                firstName = it.firstName.ifBlank { resolvedFirst },
                lastName = it.lastName.ifBlank { resolvedLast },
                address1 = it.address1,
                address2 = it.address2,
                city = it.city,
                state = it.state,
                postcode = it.postcode,
                country = it.country.ifBlank { "IN" },
                email = it.email.ifBlank { email },
                phone = it.phone
            )
        } ?: WooCustomerAddress(
            firstName = resolvedFirst,
            lastName = resolvedLast,
            email = email
        )

        return WooCustomer(
            id = id,
            email = email,
            firstName = resolvedFirst,
            lastName = resolvedLast,
            username = email.substringBefore("@").ifBlank { "user_$id" },
            role = primary,
            avatarUrl = avatarUrl.orEmpty(),
            billing = billingAddr,
            shipping = billingAddr,
            isConnected = true,
            isResellerMode = true,
            roles = roles
        )
    }
}

@JsonClass(generateAdapter = true)
data class WorgCartTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "token_type") val tokenType: String = "Bearer",
    @Json(name = "expires_in") val expiresIn: Long = 1200L,
    @Json(name = "user") val user: WorgCartUserDto? = null
)

@JsonClass(generateAdapter = true)
data class WorgCartLogoutResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class WorgCartAuthErrorDto(
    @Json(name = "code") val code: String? = null,
    @Json(name = "message") val message: String? = null
)

class WorgCartAuthException(
    val code: String,
    val httpStatus: Int?,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause) {
    val isEmailUnverified: Boolean
        get() = code == CODE_EMAIL_UNVERIFIED || httpStatus == 403 && message.contains("verif", ignoreCase = true)

    companion object {
        const val CODE_EMAIL_UNVERIFIED = "email_unverified"
        const val CODE_NO_FIREBASE_USER = "no_firebase_user"
        const val CODE_SESSION_EXPIRED = "session_expired"
        const val CODE_NETWORK_ERROR = "network_error"
        const val CODE_AUTH_ERROR = "auth_error"
    }
}

// ---------------------------------------------------------------------------
// Retrofit API interface matching `worgcart-auth-bridge.php`
// ---------------------------------------------------------------------------

interface WorgCartAuthApi {

    @Headers("${WorgCartAuthInterceptor.HEADER_SKIP_AUTH}: true")
    @POST("wp-json/worgcart/v1/auth/exchange")
    suspend fun exchangeToken(
        @Body request: WorgCartAuthExchangeRequest
    ): WorgCartTokenResponse

    @Headers("${WorgCartAuthInterceptor.HEADER_SKIP_AUTH}: true")
    @POST("wp-json/worgcart/v1/auth/refresh")
    fun refreshTokenCall(
        @Body request: WorgCartRefreshRequest
    ): Call<WorgCartTokenResponse>

    @POST("wp-json/worgcart/v1/auth/logout")
    suspend fun logout(
        @Body request: WorgCartLogoutRequest
    ): WorgCartLogoutResponse

    @GET("wp-json/worgcart/v1/me")
    suspend fun getMe(): WorgCartUserDto
}

// ---------------------------------------------------------------------------
// Token storage & privacy-safe UUID device_id provider
// ---------------------------------------------------------------------------

interface WorgCartTokenStore {
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun getExpiresAtEpochSec(): Long
    fun getDeviceId(): String
    fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long)
    fun clear()

    fun getSyncCursor(resourceKey: String): String? = null
    fun saveSyncCursor(resourceKey: String, cursorIsoUtc: String) {}
}

/**
 * Thread-safe in-memory token store for JVM unit tests and preview fallbacks.
 */
class InMemoryWorgCartTokenStore(
    private val fixedDeviceId: String = UUID.randomUUID().toString()
) : WorgCartTokenStore {

    @Volatile
    private var accessToken: String? = null

    @Volatile
    private var refreshToken: String? = null

    @Volatile
    private var expiresAtEpochSec: Long = 0L

    private val cursors = mutableMapOf<String, String>()

    @Synchronized
    override fun getAccessToken(): String? = accessToken

    @Synchronized
    override fun getRefreshToken(): String? = refreshToken

    @Synchronized
    override fun getExpiresAtEpochSec(): Long = expiresAtEpochSec

    override fun getDeviceId(): String = fixedDeviceId

    @Synchronized
    override fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
        this.expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresInSeconds.coerceAtLeast(0L)
    }

    @Synchronized
    override fun clear() {
        accessToken = null
        refreshToken = null
        expiresAtEpochSec = 0L
    }

    @Synchronized
    override fun getSyncCursor(resourceKey: String): String? = cursors[resourceKey]

    @Synchronized
    override fun saveSyncCursor(resourceKey: String, cursorIsoUtc: String) {
        cursors[resourceKey] = cursorIsoUtc
    }
}

/**
 * Android Keystore-backed [EncryptedSharedPreferences] token store.
 * Persists a random UUID `device_id` (no hardware IMEI/SSAID) and encrypts
 * `access_token` and `refresh_token` at rest with AES-256-GCM / AES-256-SIV.
 */
class EncryptedWorgCartTokenStore(context: Context) : WorgCartTokenStore {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        createOrRecoverEncryptedPrefs()
    }

    private fun createOrRecoverEncryptedPrefs(): SharedPreferences {
        return try {
            createEncryptedPrefs()
        } catch (_: Exception) {
            // If Android Keystore keys were invalidated (e.g. restored backup), reset the encrypted store cleanly.
            runCatching {
                appContext.deleteSharedPreferences(PREFS_NAME)
                val keyStore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                if (keyStore.containsAlias(MasterKey.DEFAULT_MASTER_KEY_ALIAS)) {
                    keyStore.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                }
            }
            createEncryptedPrefs()
        }
    }

    private fun createEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    @Synchronized
    override fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    @Synchronized
    override fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    @Synchronized
    override fun getExpiresAtEpochSec(): Long = prefs.getLong(KEY_EXPIRES_AT, 0L)

    @Synchronized
    override fun getDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    @Synchronized
    override fun saveTokens(accessToken: String, refreshToken: String, expiresInSeconds: Long) {
        val expiresAt = (System.currentTimeMillis() / 1000L) + expiresInSeconds.coerceAtLeast(0L)
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_EXPIRES_AT, expiresAt)
            .apply()
    }

    @Synchronized
    override fun clear() {
        // Keep device_id and sync cursors; wipe all session credentials.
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

    companion object {
        const val PREFS_NAME = "worgcart_auth_encrypted_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at_epoch_sec"
        private const val KEY_DEVICE_ID = "device_id_uuid"
        private const val KEY_CURSOR_PREFIX = "sync_cursor_"
    }
}

/**
 * Adapter bridging [WorgCartTokenStore] to the legacy [TokenStorage] interface so
 * `WooCommerceApiService` and `WorgCartAuthRepository` always share one encrypted store.
 */
class WorgCartTokenStoreAdapter(
    val delegate: WorgCartTokenStore
) : TokenStorage {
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

// ---------------------------------------------------------------------------
// OkHttp Interceptor & Single-Flight 401 Authenticator
// ---------------------------------------------------------------------------

class WorgCartAuthInterceptor(
    private val tokenStore: WorgCartTokenStore,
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
            val token = tokenStore.getAccessToken()
            if (!token.isNullOrBlank()) {
                builder.header(HEADER_AUTHORIZATION, "Bearer $token")
            }
        }

        val appCheck = appCheckTokenProvider.getTokenOrNull()
        if (!appCheck.isNullOrBlank()) {
            builder.header(HEADER_APP_CHECK, appCheck)
        }

        return chain.proceed(builder.build())
    }

    companion object {
        const val HEADER_AUTHORIZATION = "Authorization"
        const val HEADER_APP_CHECK = "X-Firebase-AppCheck"
        const val HEADER_SKIP_AUTH = "X-Skip-Auth"
        private const val USER_AGENT = "WorgCart-Android/1.0"

        /**
         * Returns `Level.BASIC` in debug builds and `Level.NONE` in release builds.
         * Never logs `Authorization`, `X-Firebase-AppCheck`, cookies, or request bodies.
         */
        fun createSafeLoggingInterceptor(isDebug: Boolean = BuildConfig.DEBUG): HttpLoggingInterceptor {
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

/**
 * Thread-safe single-flight OkHttp [Authenticator] for rotating JWT refresh tokens on 401.
 *
 * Uses a dedicated authenticator-free [refreshAuthApi] client to prevent refresh recursion.
 */
class WorgCartTokenAuthenticator(
    private val tokenStore: WorgCartTokenStore,
    private val refreshCall: (refreshToken: String, deviceId: String) -> WorgCartTokenResponse?,
    private val onSessionExpired: () -> Unit = {}
) : Authenticator {

    private val lock = Any()

    constructor(
        tokenStore: WorgCartTokenStore,
        refreshAuthApi: WorgCartAuthApi,
        onSessionExpired: () -> Unit = {}
    ) : this(
        tokenStore = tokenStore,
        refreshCall = { refreshToken, deviceId ->
            val response = refreshAuthApi.refreshTokenCall(
                WorgCartRefreshRequest(refreshToken = refreshToken, deviceId = deviceId)
            ).execute()
            if (response.isSuccessful) response.body() else null
        },
        onSessionExpired = onSessionExpired
    )

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        val path = request.url.encodedPath

        // Never attempt refresh on auth endpoints or past the retry cap.
        if (path.contains("/auth/") || responseCount(response) >= MAX_RETRY_COUNT) {
            return null
        }

        val failedToken = request.header(WorgCartAuthInterceptor.HEADER_AUTHORIZATION)
            ?.removePrefix("Bearer ")
            ?.trim()

        synchronized(lock) {
            val currentAccess = tokenStore.getAccessToken()
            // Another in-flight request already refreshed while we waited for the lock.
            if (!currentAccess.isNullOrBlank() && currentAccess != failedToken) {
                return request.newBuilder()
                    .header(WorgCartAuthInterceptor.HEADER_AUTHORIZATION, "Bearer $currentAccess")
                    .build()
            }

            val refreshToken = tokenStore.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                tokenStore.clear()
                onSessionExpired()
                return null
            }

            val rotated = runCatching {
                refreshCall(refreshToken, tokenStore.getDeviceId())
            }.getOrNull()

            return if (rotated != null && rotated.accessToken.isNotBlank()) {
                tokenStore.saveTokens(
                    accessToken = rotated.accessToken,
                    refreshToken = rotated.refreshToken,
                    expiresInSeconds = rotated.expiresIn
                )
                request.newBuilder()
                    .header(WorgCartAuthInterceptor.HEADER_AUTHORIZATION, "Bearer ${rotated.accessToken}")
                    .build()
            } else {
                tokenStore.clear()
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
        const val MAX_RETRY_COUNT = 2
    }
}

// ---------------------------------------------------------------------------
// Firebase ID Token Provider & Auth Repository
// ---------------------------------------------------------------------------

fun interface FirebaseIdTokenProvider {
    suspend fun getFreshIdToken(): String?
}

class DefaultFirebaseIdTokenProvider : FirebaseIdTokenProvider {
    override suspend fun getFreshIdToken(): String? {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return null
        return suspendCancellableCoroutine { cont ->
            user.getIdToken(true)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.token)
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resumeWithException(error)
                }
        }
    }
}

/**
 * Coordinates Firebase Sign-In -> WordPress JWT token exchange, session restoration,
 * and server-side logout against `worgcart-auth-bridge.php`.
 */
class WorgCartAuthRepository(
    private val publicAuthApi: WorgCartAuthApi,
    private val authedAuthApi: WorgCartAuthApi,
    val tokenStore: WorgCartTokenStore,
    private val firebaseIdTokenProvider: FirebaseIdTokenProvider = DefaultFirebaseIdTokenProvider(),
    private val firebaseSignOut: () -> Unit = {
        runCatching { FirebaseAuth.getInstance().signOut() }
    },
    private val moshi: Moshi = provideMoshi()
) {

    fun hasRefreshToken(): Boolean = !tokenStore.getRefreshToken().isNullOrBlank()

    fun hasAccessToken(): Boolean = !tokenStore.getAccessToken().isNullOrBlank()

    /**
     * Fetches a fresh Firebase ID token (`getIdToken(true)`) and exchanges it via
     * `POST wp-json/worgcart/v1/auth/exchange` for a rotating WorgCart token pair.
     */
    suspend fun linkCurrentFirebaseUser(): Result<WorgCartUserDto> = withContext(Dispatchers.IO) {
        val idToken = try {
            firebaseIdTokenProvider.getFreshIdToken()
        } catch (e: Exception) {
            return@withContext Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_AUTH_ERROR,
                    httpStatus = null,
                    message = e.localizedMessage ?: "Unable to verify Firebase sign-in.",
                    cause = e
                )
            )
        }

        if (idToken.isNullOrBlank()) {
            return@withContext Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_NO_FIREBASE_USER,
                    httpStatus = null,
                    message = "No active Firebase account found. Please sign in first."
                )
            )
        }

        exchangeFirebaseIdToken(idToken)
    }

    suspend fun exchangeFirebaseIdToken(idToken: String): Result<WorgCartUserDto> = withContext(Dispatchers.IO) {
        try {
            val tokenResponse = publicAuthApi.exchangeToken(
                WorgCartAuthExchangeRequest(
                    idToken = idToken,
                    deviceId = tokenStore.getDeviceId()
                )
            )
            tokenStore.saveTokens(
                accessToken = tokenResponse.accessToken,
                refreshToken = tokenResponse.refreshToken,
                expiresInSeconds = tokenResponse.expiresIn
            )
            val user = tokenResponse.user ?: authedAuthApi.getMe()
            Result.success(user)
        } catch (e: HttpException) {
            Result.failure(parseHttpException(e))
        } catch (e: IOException) {
            Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_NETWORK_ERROR,
                    httpStatus = null,
                    message = "Network error connecting to WorgCart. Please check your connection and try again.",
                    cause = e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_AUTH_ERROR,
                    httpStatus = null,
                    message = e.localizedMessage ?: "Sign-in could not be completed.",
                    cause = e
                )
            )
        }
    }

    /**
     * Fetches the authenticated WooCommerce profile via `GET wp-json/worgcart/v1/me`.
     * Automatically triggers single-flight refresh via [WorgCartTokenAuthenticator] if 401.
     */
    suspend fun fetchCurrentUser(): Result<WorgCartUserDto> = withContext(Dispatchers.IO) {
        if (!hasAccessToken() && !hasRefreshToken()) {
            return@withContext Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_SESSION_EXPIRED,
                    httpStatus = 401,
                    message = "Please sign in to continue."
                )
            )
        }
        try {
            Result.success(authedAuthApi.getMe())
        } catch (e: HttpException) {
            Result.failure(parseHttpException(e))
        } catch (e: IOException) {
            Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_NETWORK_ERROR,
                    httpStatus = null,
                    message = "Unable to reach WorgCart right now.",
                    cause = e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                WorgCartAuthException(
                    code = WorgCartAuthException.CODE_AUTH_ERROR,
                    httpStatus = null,
                    message = e.localizedMessage ?: "Unable to restore session.",
                    cause = e
                )
            )
        }
    }

    /**
     * Revokes the current (or all) server refresh token(s), wipes local encrypted tokens,
     * and signs out of Firebase.
     */
    suspend fun signOut(all: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        val refreshToken = tokenStore.getRefreshToken()
        try {
            if (!refreshToken.isNullOrBlank() || all) {
                authedAuthApi.logout(
                    WorgCartLogoutRequest(
                        refreshToken = refreshToken,
                        all = all
                    )
                )
            }
        } catch (_: Exception) {
            // Always clear local credentials even if server logout fails while offline.
        } finally {
            tokenStore.clear()
            firebaseSignOut()
        }
        Result.success(Unit)
    }

    private fun parseHttpException(exception: HttpException): WorgCartAuthException {
        val status = exception.code()
        val rawBody = runCatching { exception.response()?.errorBody()?.string() }.getOrNull()
        val parsed = rawBody?.takeIf { it.isNotBlank() }?.let {
            runCatching {
                moshi.adapter(WorgCartAuthErrorDto::class.java).fromJson(it)
            }.getOrNull()
        }

        val code = parsed?.code?.takeIf { it.isNotBlank() } ?: when (status) {
            403 -> WorgCartAuthException.CODE_EMAIL_UNVERIFIED
            401 -> WorgCartAuthException.CODE_SESSION_EXPIRED
            else -> WorgCartAuthException.CODE_AUTH_ERROR
        }

        val friendlyMessage = when {
            code == WorgCartAuthException.CODE_EMAIL_UNVERIFIED ||
                (status == 403 && (parsed?.message?.contains("verif", ignoreCase = true) == true)) -> {
                "Please verify your email address before signing in to WorgCart."
            }
            status == 401 -> "Your session has expired. Please sign in again."
            status == 429 -> "Too many sign-in attempts. Please wait a moment and try again."
            !parsed?.message.isNullOrBlank() -> parsed!!.message!!
            else -> "Authentication failed (HTTP $status)."
        }

        return WorgCartAuthException(
            code = code,
            httpStatus = status,
            message = friendlyMessage,
            cause = exception
        )
    }

    companion object {
        fun provideMoshi(): Moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        fun create(
            baseUrl: String,
            tokenStore: WorgCartTokenStore,
            appCheckTokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { null },
            onSessionExpired: () -> Unit = {},
            isDebug: Boolean = BuildConfig.DEBUG,
            moshi: Moshi = provideMoshi()
        ): WorgCartAuthRepository {
            val normalizedUrl = baseUrl.trim().removeSuffix("/").let {
                require(it.startsWith("https://", ignoreCase = true)) {
                    "WorgCart auth bridge requires an HTTPS base URL."
                }
                "$it/"
            }

            // Dedicated Retrofit/OkHttp client WITHOUT authenticator for /auth/exchange & /auth/refresh.
            val publicClient = OkHttpClient.Builder()
                .addInterceptor(WorgCartAuthInterceptor(tokenStore, appCheckTokenProvider))
                .addInterceptor(WorgCartAuthInterceptor.createSafeLoggingInterceptor(isDebug))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val publicAuthApi = Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(publicClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WorgCartAuthApi::class.java)

            val authedClient = OkHttpClient.Builder()
                .addInterceptor(WorgCartAuthInterceptor(tokenStore, appCheckTokenProvider))
                .addInterceptor(WorgCartAuthInterceptor.createSafeLoggingInterceptor(isDebug))
                .authenticator(
                    WorgCartTokenAuthenticator(
                        tokenStore = tokenStore,
                        refreshAuthApi = publicAuthApi,
                        onSessionExpired = onSessionExpired
                    )
                )
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val authedAuthApi = Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(authedClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WorgCartAuthApi::class.java)

            return WorgCartAuthRepository(
                publicAuthApi = publicAuthApi,
                authedAuthApi = authedAuthApi,
                tokenStore = tokenStore,
                moshi = moshi
            )
        }
    }
}
