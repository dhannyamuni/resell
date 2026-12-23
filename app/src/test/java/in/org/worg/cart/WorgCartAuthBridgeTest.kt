package `in`.org.worg.cart

import `in`.org.worg.cart.data.auth.InMemoryWorgCartTokenStore
import `in`.org.worg.cart.data.auth.WorgCartAddressDto
import `in`.org.worg.cart.data.auth.WorgCartAuthApi
import `in`.org.worg.cart.data.auth.WorgCartAuthExchangeRequest
import `in`.org.worg.cart.data.auth.WorgCartAuthException
import `in`.org.worg.cart.data.auth.WorgCartAuthInterceptor
import `in`.org.worg.cart.data.auth.WorgCartAuthRepository
import `in`.org.worg.cart.data.auth.WorgCartLogoutRequest
import `in`.org.worg.cart.data.auth.WorgCartLogoutResponse
import `in`.org.worg.cart.data.auth.WorgCartRefreshRequest
import `in`.org.worg.cart.data.auth.WorgCartTokenAuthenticator
import `in`.org.worg.cart.data.auth.WorgCartTokenResponse
import `in`.org.worg.cart.data.auth.WorgCartUserDto
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.HttpException
import retrofit2.Response as RetrofitResponse
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class WorgCartAuthBridgeTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private fun buildResponse(
        url: String,
        code: Int,
        bearerToken: String? = null,
        priorResponse: Response? = null,
        includeBody: Boolean = true
    ): Response {
        val reqBuilder = Request.Builder().url(url)
        if (bearerToken != null) {
            reqBuilder.header(WorgCartAuthInterceptor.HEADER_AUTHORIZATION, "Bearer $bearerToken")
        }
        val builder = Response.Builder()
            .request(reqBuilder.build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 401) "Unauthorized" else "OK")
            .priorResponse(priorResponse)
        if (includeBody) {
            builder.body("{}".toResponseBody("application/json".toMediaType()))
        }
        return builder.build()
    }

    private fun httpError(status: Int, jsonBody: String): HttpException {
        val errBody = jsonBody.toResponseBody("application/json".toMediaType())
        return HttpException(RetrofitResponse.error<Any>(status, errBody))
    }

    private class FakeWorgCartAuthApi(
        var onExchange: (WorgCartAuthExchangeRequest) -> WorgCartTokenResponse = {
            WorgCartTokenResponse(
                accessToken = "access_new",
                refreshToken = "refresh_new",
                expiresIn = 1200L,
                user = sampleUser(roles = listOf("customer"))
            )
        },
        var onLogout: (WorgCartLogoutRequest) -> WorgCartLogoutResponse = {
            WorgCartLogoutResponse(success = true, message = "Logged out")
        },
        var onGetMe: () -> WorgCartUserDto = {
            sampleUser(roles = listOf("customer"))
        }
    ) : WorgCartAuthApi {
        var lastExchangeRequest: WorgCartAuthExchangeRequest? = null
        var lastLogoutRequest: WorgCartLogoutRequest? = null
        var getMeCalls: Int = 0

        override suspend fun exchangeToken(request: WorgCartAuthExchangeRequest): WorgCartTokenResponse {
            lastExchangeRequest = request
            return onExchange(request)
        }

        override fun refreshTokenCall(request: WorgCartRefreshRequest): Call<WorgCartTokenResponse> {
            throw UnsupportedOperationException("Not used directly in unit tests")
        }

        override suspend fun logout(request: WorgCartLogoutRequest): WorgCartLogoutResponse {
            lastLogoutRequest = request
            return onLogout(request)
        }

        override suspend fun getMe(): WorgCartUserDto {
            getMeCalls++
            return onGetMe()
        }
    }

    // -----------------------------------------------------------------------
    // WorgCartTokenAuthenticator tests
    // -----------------------------------------------------------------------

    @Test
    fun authenticator_concurrent401_triggersSingleFlightRefresh() {
        val tokenStore = InMemoryWorgCartTokenStore(fixedDeviceId = "device-uuid-1")
        tokenStore.saveTokens(
            accessToken = "stale_access",
            refreshToken = "old_refresh",
            expiresInSeconds = 1200L
        )

        val refreshCount = AtomicInteger(0)
        val sessionExpiredCount = AtomicInteger(0)
        val authenticator = WorgCartTokenAuthenticator(
            tokenStore = tokenStore,
            refreshCall = { refreshToken, deviceId ->
                assertEquals("old_refresh", refreshToken)
                assertEquals("device-uuid-1", deviceId)
                refreshCount.incrementAndGet()
                Thread.sleep(80)
                WorgCartTokenResponse(
                    accessToken = "fresh_access",
                    refreshToken = "fresh_refresh",
                    expiresIn = 1200L
                )
            },
            onSessionExpired = { sessionExpiredCount.incrementAndGet() }
        )

        val threadCount = 5
        val pool = Executors.newFixedThreadPool(threadCount)
        val startGate = CountDownLatch(1)
        val doneGate = CountDownLatch(threadCount)
        val retryHeaders = java.util.Collections.synchronizedList(mutableListOf<String?>())

        repeat(threadCount) {
            pool.submit {
                startGate.await()
                val req = authenticator.authenticate(
                    route = null,
                    response = buildResponse(
                        url = "https://worg.org.in/wp-json/worgcart/v1/me",
                        code = 401,
                        bearerToken = "stale_access"
                    )
                )
                retryHeaders.add(req?.header(WorgCartAuthInterceptor.HEADER_AUTHORIZATION))
                doneGate.countDown()
            }
        }

        startGate.countDown()
        assertTrue(doneGate.await(5, TimeUnit.SECONDS))
        pool.shutdown()

        assertEquals(1, refreshCount.get())
        assertEquals(0, sessionExpiredCount.get())
        assertEquals(threadCount, retryHeaders.size)
        retryHeaders.forEach { header ->
            assertEquals("Bearer fresh_access", header)
        }
        assertEquals("fresh_access", tokenStore.getAccessToken())
        assertEquals("fresh_refresh", tokenStore.getRefreshToken())
    }

    @Test
    fun authenticator_stopsAtMaxRetryCount() {
        val tokenStore = InMemoryWorgCartTokenStore()
        tokenStore.saveTokens("stale_access", "valid_refresh", 1200L)

        val refreshCount = AtomicInteger(0)
        val authenticator = WorgCartTokenAuthenticator(
            tokenStore = tokenStore,
            refreshCall = { _, _ ->
                refreshCount.incrementAndGet()
                WorgCartTokenResponse("next_access", "next_refresh", expiresIn = 1200L)
            }
        )

        val prior = buildResponse(
            url = "https://worg.org.in/wp-json/worgcart/v1/orders",
            code = 401,
            bearerToken = "older_access",
            includeBody = false
        )
        val second = buildResponse(
            url = "https://worg.org.in/wp-json/worgcart/v1/orders",
            code = 401,
            bearerToken = "stale_access",
            priorResponse = prior
        )

        val result = authenticator.authenticate(null, second)
        assertNull(result)
        assertEquals(0, refreshCount.get())
    }

    @Test
    fun authenticator_skipsAuthEndpoints() {
        val tokenStore = InMemoryWorgCartTokenStore()
        tokenStore.saveTokens("stale_access", "valid_refresh", 1200L)

        val refreshCount = AtomicInteger(0)
        val authenticator = WorgCartTokenAuthenticator(
            tokenStore = tokenStore,
            refreshCall = { _, _ ->
                refreshCount.incrementAndGet()
                WorgCartTokenResponse("next", "next", expiresIn = 1200L)
            }
        )

        val exchangeResp = buildResponse("https://worg.org.in/wp-json/worgcart/v1/auth/exchange", 401, "stale_access")
        val refreshResp = buildResponse("https://worg.org.in/wp-json/worgcart/v1/auth/refresh", 401, "stale_access")

        assertNull(authenticator.authenticate(null, exchangeResp))
        assertNull(authenticator.authenticate(null, refreshResp))
        assertEquals(0, refreshCount.get())
    }

    @Test
    fun authenticator_failedRefreshClearsTokensAndSignalsExpired() {
        val tokenStore = InMemoryWorgCartTokenStore()
        tokenStore.saveTokens("stale_access", "expired_refresh", 1200L)

        val expiredCount = AtomicInteger(0)
        val authenticator = WorgCartTokenAuthenticator(
            tokenStore = tokenStore,
            refreshCall = { _, _ -> null },
            onSessionExpired = { expiredCount.incrementAndGet() }
        )

        val result = authenticator.authenticate(
            null,
            buildResponse("https://worg.org.in/wp-json/worgcart/v1/me", 401, "stale_access")
        )

        assertNull(result)
        assertEquals(1, expiredCount.get())
        assertNull(tokenStore.getAccessToken())
        assertNull(tokenStore.getRefreshToken())
    }

    @Test
    fun authenticator_missingRefreshTokenClearsSessionAndSignalsExpired() {
        val tokenStore = InMemoryWorgCartTokenStore()
        val expiredCount = AtomicInteger(0)
        val authenticator = WorgCartTokenAuthenticator(
            tokenStore = tokenStore,
            refreshCall = { _, _ ->
                WorgCartTokenResponse("should_not_happen", "none", expiresIn = 1200L)
            },
            onSessionExpired = { expiredCount.incrementAndGet() }
        )

        val result = authenticator.authenticate(
            null,
            buildResponse("https://worg.org.in/wp-json/worgcart/v1/me", 401, "stale_access")
        )

        assertNull(result)
        assertEquals(1, expiredCount.get())
    }

    // -----------------------------------------------------------------------
    // WorgCartAuthRepository tests
    // -----------------------------------------------------------------------

    @Test
    fun repository_linkCurrentFirebaseUser_savesTokensAndReturnsServerRoles() = runBlocking {
        val tokenStore = InMemoryWorgCartTokenStore(fixedDeviceId = "dev-123")
        val api = FakeWorgCartAuthApi(
            onExchange = { req ->
                assertEquals("fb_id_token_abc", req.idToken)
                assertEquals("dev-123", req.deviceId)
                WorgCartTokenResponse(
                    accessToken = "jwt_access",
                    refreshToken = "opaque_refresh",
                    expiresIn = 1800L,
                    user = sampleUser(roles = listOf("vendor"))
                )
            }
        )
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = tokenStore,
            firebaseIdTokenProvider = { "fb_id_token_abc" },
            firebaseSignOut = {}
        )

        val result = repo.linkCurrentFirebaseUser()
        assertTrue(result.isSuccess)
        val user = result.getOrThrow()
        assertEquals(listOf("vendor"), user.roles)
        assertEquals("vendor", user.primaryRole())
        assertEquals("jwt_access", tokenStore.getAccessToken())
        assertEquals("opaque_refresh", tokenStore.getRefreshToken())
        assertEquals(0, api.getMeCalls)
    }

    @Test
    fun repository_linkCurrentFirebaseUser_failsWhenNoFirebaseUser() = runBlocking {
        val repo = WorgCartAuthRepository(
            publicAuthApi = FakeWorgCartAuthApi(),
            authedAuthApi = FakeWorgCartAuthApi(),
            tokenStore = InMemoryWorgCartTokenStore(),
            firebaseIdTokenProvider = { null },
            firebaseSignOut = {}
        )

        val result = repo.linkCurrentFirebaseUser()
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as WorgCartAuthException
        assertEquals(WorgCartAuthException.CODE_NO_FIREBASE_USER, ex.code)
    }

    @Test
    fun repository_exchangeMaps403EmailUnverified() = runBlocking {
        val api = FakeWorgCartAuthApi(
            onExchange = {
                throw httpError(403, """{"code":"email_unverified","message":"Email address is not verified."}""")
            }
        )
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = InMemoryWorgCartTokenStore(),
            firebaseIdTokenProvider = { "fb_token" },
            firebaseSignOut = {}
        )

        val result = repo.exchangeFirebaseIdToken("fb_token")
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as WorgCartAuthException
        assertTrue(ex.isEmailUnverified)
        assertEquals(WorgCartAuthException.CODE_EMAIL_UNVERIFIED, ex.code)
        assertEquals(403, ex.httpStatus)
        assertTrue(ex.message.contains("verify", ignoreCase = true))
    }

    @Test
    fun repository_exchangeFallsBackToGetMeWhenUserOmitted() = runBlocking {
        val api = FakeWorgCartAuthApi(
            onExchange = {
                WorgCartTokenResponse(
                    accessToken = "jwt_only",
                    refreshToken = "refresh_only",
                    expiresIn = 1200L,
                    user = null
                )
            },
            onGetMe = { sampleUser(roles = listOf("reseller")) }
        )
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = InMemoryWorgCartTokenStore(),
            firebaseSignOut = {}
        )

        val result = repo.exchangeFirebaseIdToken("fb_token")
        assertTrue(result.isSuccess)
        assertEquals(1, api.getMeCalls)
        assertEquals("reseller", result.getOrThrow().primaryRole())
    }

    @Test
    fun repository_exchangeMapsNetworkIoException() = runBlocking {
        val api = FakeWorgCartAuthApi(
            onExchange = { throw IOException("No route to host") }
        )
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = InMemoryWorgCartTokenStore(),
            firebaseSignOut = {}
        )

        val result = repo.exchangeFirebaseIdToken("fb_token")
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as WorgCartAuthException
        assertEquals(WorgCartAuthException.CODE_NETWORK_ERROR, ex.code)
    }

    @Test
    fun repository_fetchCurrentUser_requiresStoredTokens() = runBlocking {
        val api = FakeWorgCartAuthApi()
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = InMemoryWorgCartTokenStore(),
            firebaseSignOut = {}
        )

        val result = repo.fetchCurrentUser()
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as WorgCartAuthException
        assertEquals(WorgCartAuthException.CODE_SESSION_EXPIRED, ex.code)
        assertEquals(0, api.getMeCalls)
    }

    @Test
    fun repository_fetchCurrentUser_maps401ToSessionExpired() = runBlocking {
        val tokenStore = InMemoryWorgCartTokenStore()
        tokenStore.saveTokens("bad_access", "bad_refresh", 1200L)
        val api = FakeWorgCartAuthApi(
            onGetMe = { throw httpError(401, """{"code":"jwt_expired","message":"Token expired"}""") }
        )
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = tokenStore,
            firebaseSignOut = {}
        )

        val result = repo.fetchCurrentUser()
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as WorgCartAuthException
        assertEquals(401, ex.httpStatus)
        assertTrue(ex.message.contains("expired", ignoreCase = true))
    }

    @Test
    fun repository_signOut_revokesAndClearsEvenWhenOffline() = runBlocking {
        val tokenStore = InMemoryWorgCartTokenStore()
        tokenStore.saveTokens("jwt_access", "opaque_refresh", 1200L)
        val firebaseSignOuts = AtomicInteger(0)
        val api = FakeWorgCartAuthApi(
            onLogout = { throw IOException("Offline") }
        )
        val repo = WorgCartAuthRepository(
            publicAuthApi = api,
            authedAuthApi = api,
            tokenStore = tokenStore,
            firebaseSignOut = { firebaseSignOuts.incrementAndGet() }
        )

        val result = repo.signOut(all = true)
        assertTrue(result.isSuccess)
        assertEquals("opaque_refresh", api.lastLogoutRequest?.refreshToken)
        assertEquals(true, api.lastLogoutRequest?.all)
        assertNull(tokenStore.getAccessToken())
        assertNull(tokenStore.getRefreshToken())
        assertEquals(1, firebaseSignOuts.get())
    }

    @Test(expected = IllegalArgumentException::class)
    fun repository_createRejectsHttpBaseUrl() {
        WorgCartAuthRepository.create(
            baseUrl = "http://worg.org.in",
            tokenStore = InMemoryWorgCartTokenStore()
        )
    }

    // -----------------------------------------------------------------------
    // Role & Address DTO mapping tests
    // -----------------------------------------------------------------------

    @Test
    fun userDto_mapsRolesAndBillingAddressToWooCustomer() {
        val admin = sampleUser(roles = listOf("customer", "administrator")).toWooCustomer()
        assertEquals("administrator", admin.role)
        assertFalse(admin.isResellerMode)

        assertEquals("shop_manager", sampleUser(roles = listOf("shop_manager")).primaryRole())
        assertEquals("vendor", sampleUser(roles = listOf("vendor")).primaryRole())
        assertEquals("vendor_pending", sampleUser(roles = listOf("vendor_pending")).primaryRole())
        assertEquals("reseller_pending", sampleUser(roles = listOf("reseller_pending")).primaryRole())
        assertEquals("customer", sampleUser(roles = emptyList()).primaryRole())

        val reseller = sampleUser(roles = listOf("reseller")).toWooCustomer()
        assertEquals("reseller", reseller.role)
        assertTrue(reseller.isResellerMode)
        assertTrue(reseller.isConnected)
        assertEquals("Chennai", reseller.billing.city)
        assertEquals("600001", reseller.billing.postcode)
        assertEquals("+91 9876543210", reseller.billing.phone)
    }

    // -----------------------------------------------------------------------
    // Interceptor & logging safety tests
    // -----------------------------------------------------------------------

    @Test
    fun authInterceptor_attachesBearerAndAppCheckAndHonorsSkipAuth() {
        val tokenStore = InMemoryWorgCartTokenStore()
        tokenStore.saveTokens("secret_jwt", "secret_refresh", 1200L)

        val interceptor = WorgCartAuthInterceptor(
            tokenStore = tokenStore,
            appCheckTokenProvider = { "appcheck_tok" }
        )

        val capturedRequests = mutableListOf<Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                capturedRequests.add(req)
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        client.newCall(Request.Builder().url("https://worg.org.in/wp-json/worgcart/v1/me").build())
            .execute()
            .close()

        client.newCall(
            Request.Builder()
                .url("https://worg.org.in/wp-json/worgcart/v1/auth/exchange")
                .header(WorgCartAuthInterceptor.HEADER_SKIP_AUTH, "true")
                .build()
        ).execute().close()

        assertEquals(2, capturedRequests.size)
        assertEquals("Bearer secret_jwt", capturedRequests[0].header("Authorization"))
        assertEquals("appcheck_tok", capturedRequests[0].header("X-Firebase-AppCheck"))
        assertNull(capturedRequests[1].header("Authorization"))
        assertNull(capturedRequests[1].header(WorgCartAuthInterceptor.HEADER_SKIP_AUTH))
        assertEquals("appcheck_tok", capturedRequests[1].header("X-Firebase-AppCheck"))
    }

    @Test
    fun safeLoggingInterceptor_gatesLevelByDebugFlag() {
        val debugLogger = WorgCartAuthInterceptor.createSafeLoggingInterceptor(isDebug = true)
        val releaseLogger = WorgCartAuthInterceptor.createSafeLoggingInterceptor(isDebug = false)

        assertEquals(HttpLoggingInterceptor.Level.BASIC, debugLogger.level)
        assertEquals(HttpLoggingInterceptor.Level.NONE, releaseLogger.level)
    }

    companion object {
        private fun sampleUser(roles: List<String>) = WorgCartUserDto(
            id = 42,
            email = "member@worg.org.in",
            displayName = "Selva Rani",
            firstName = "Selva",
            lastName = "Rani",
            avatarUrl = "https://worg.org.in/avatar.png",
            roles = roles,
            billing = WorgCartAddressDto(
                firstName = "Selva",
                lastName = "Rani",
                address1 = "12 Silk Street",
                city = "Chennai",
                state = "TN",
                postcode = "600001",
                country = "IN",
                email = "member@worg.org.in",
                phone = "+91 9876543210"
            )
        )
    }
}
