package `in`.org.worg.cart.data.api

import `in`.org.worg.cart.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import `in`.org.worg.cart.data.auth.WorgCartAuthApi
import `in`.org.worg.cart.data.auth.WorgCartAuthInterceptor
import `in`.org.worg.cart.data.auth.WorgCartTokenAuthenticator
import `in`.org.worg.cart.data.auth.WorgCartTokenStore
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Thin Retrofit interface for the WorgCart zero-trust WordPress BFF (`/wp-json/worgcart/v1/...`).
 *
 * The Android APK never holds WooCommerce consumer_key / consumer_secret credentials.
 * Authentication uses short-lived Bearer JWTs + rotating refresh tokens via [AuthInterceptor]
 * and [TokenRefreshAuthenticator], optionally accompanied by `X-Firebase-AppCheck`.
 */
interface WooCommerceApiService {

    // -----------------------------------------------------------------------
    // A. Public Catalog, Content & Storefronts
    // -----------------------------------------------------------------------

    @GET("wp-json/worgcart/v1/catalog/categories")
    suspend fun getCategories(
        @Query("updated_after") updatedAfter: String? = null
    ): BffCatalogCategoriesResponse

    @GET("wp-json/worgcart/v1/catalog/products")
    suspend fun getProducts(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 30,
        @Query("category") categoryId: Int? = null,
        @Query("search") search: String? = null,
        @Query("vendor_id") vendorId: Int? = null,
        @Query("sort") sort: String? = null,
        @Query("updated_after") updatedAfter: String? = null
    ): BffCatalogProductsResponse

    @GET("wp-json/worgcart/v1/catalog/products/{id}")
    suspend fun getProductById(
        @Path("id") productId: Int
    ): BffProductDto

    @GET("wp-json/worgcart/v1/vendors/{slug}")
    suspend fun getVendorStorefront(
        @Path("slug") slug: String
    ): BffVendorStorefrontDto

    @GET("wp-json/worgcart/v1/blog/posts")
    suspend fun getBlogPosts(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): BffPagedResponse<BffBlogPostDto>

    @GET("wp-json/worgcart/v1/blog/posts/{id}")
    suspend fun getBlogPostById(
        @Path("id") postId: Int
    ): BffBlogPostDto

    @GET("wp-json/worgcart/v1/store/public-config")
    suspend fun getPublicConfig(): BffPublicConfigResponse

    // -----------------------------------------------------------------------
    // B. Auth, Profile & Addresses
    // -----------------------------------------------------------------------

    @Headers("${AuthInterceptor.HEADER_SKIP_AUTH}: true")
    @POST("wp-json/worgcart/v1/auth/exchange")
    suspend fun exchangeFirebaseToken(
        @Body request: BffFirebaseExchangeRequest
    ): BffAuthTokenResponse

    @Headers("${AuthInterceptor.HEADER_SKIP_AUTH}: true")
    @POST("wp-json/worgcart/v1/auth/login")
    suspend fun login(
        @Body request: BffLoginRequest
    ): BffAuthTokenResponse

    /**
     * Synchronous refresh call used by [TokenRefreshAuthenticator] on a separate
     * unauthenticated client so concurrent 401s never recurse.
     */
    @Headers("${AuthInterceptor.HEADER_SKIP_AUTH}: true")
    @POST("wp-json/worgcart/v1/auth/refresh")
    fun refreshTokenCall(
        @Body request: BffRefreshRequest
    ): Call<BffAuthTokenResponse>

    @POST("wp-json/worgcart/v1/auth/logout")
    suspend fun logout(
        @Body request: BffLogoutRequest = BffLogoutRequest()
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/me")
    suspend fun getMe(): BffUserProfileDto

    @PATCH("wp-json/worgcart/v1/me")
    suspend fun updateMe(
        @Body request: BffUpdateProfileRequest
    ): BffUserProfileDto

    @POST("wp-json/worgcart/v1/me/password")
    suspend fun changePassword(
        @Body request: BffChangePasswordRequest
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/me/addresses")
    suspend fun getAddresses(): List<BffAddressDto>

    @PUT("wp-json/worgcart/v1/me/addresses")
    suspend fun upsertAddress(
        @Body address: BffAddressDto
    ): BffAddressDto

    @DELETE("wp-json/worgcart/v1/me/addresses/{key}")
    suspend fun deleteAddress(
        @Path("key") key: String
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/me/notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): BffPagedResponse<BffNotificationDto>

    @POST("wp-json/worgcart/v1/me/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") notificationId: String
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/me/wishlist")
    suspend fun getWishlist(): BffWishlistResponse

    @PUT("wp-json/worgcart/v1/me/wishlist")
    suspend fun replaceWishlist(
        @Body request: BffWishlistUpdateRequest
    ): BffWishlistResponse

    @PUT("wp-json/worgcart/v1/me/wishlist/{productId}")
    suspend fun addToWishlist(
        @Path("productId") productId: Int
    ): BffWishlistResponse

    @DELETE("wp-json/worgcart/v1/me/wishlist/{productId}")
    suspend fun removeFromWishlist(
        @Path("productId") productId: Int
    ): BffWishlistResponse

    // -----------------------------------------------------------------------
    // C. Cart Quote, Checkout, Orders, Invoices & Refunds
    // -----------------------------------------------------------------------

    @POST("wp-json/worgcart/v1/checkout/quote")
    suspend fun quoteCheckout(
        @Body request: BffCheckoutQuoteRequest
    ): BffCheckoutQuoteResponse

    @POST("wp-json/worgcart/v1/orders")
    suspend fun createOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: BffCreateOrderRequest
    ): BffCreateOrderResponse

    @GET("wp-json/worgcart/v1/orders")
    suspend fun getOrders(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("scope") scope: String? = null
    ): BffPagedResponse<BffOrderDto>

    @GET("wp-json/worgcart/v1/orders/{id}")
    suspend fun getOrderById(
        @Path("id") orderId: Int
    ): BffOrderDto

    @GET("wp-json/worgcart/v1/orders/{id}/invoice")
    suspend fun getOrderInvoice(
        @Path("id") orderId: Int
    ): BffInvoiceResponse

    @POST("wp-json/worgcart/v1/orders/{id}/refunds")
    suspend fun requestOrderRefund(
        @Path("id") orderId: Int,
        @Body request: BffRefundRequestPayload
    ): BffRefundRequestDto

    // -----------------------------------------------------------------------
    // D. Reseller Flow
    // -----------------------------------------------------------------------

    @POST("wp-json/worgcart/v1/resellers/apply")
    suspend fun applyAsReseller(
        @Body request: BffResellerApplyRequest
    ): BffResellerMeResponse

    @GET("wp-json/worgcart/v1/resellers/me")
    suspend fun getResellerMe(): BffResellerMeResponse

    @GET("wp-json/worgcart/v1/resellers/me/catalog-pricing")
    suspend fun getResellerCatalogPricing(
        @Query("product_ids") productIdsCsv: String
    ): BffResellerCatalogPricingResponse

    @POST("wp-json/worgcart/v1/resellers/me/orders")
    suspend fun createResellerOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: BffResellerDropshipOrderRequest
    ): BffCreateOrderResponse

    // -----------------------------------------------------------------------
    // E. Vendor Flow
    // -----------------------------------------------------------------------

    @POST("wp-json/worgcart/v1/vendors/apply")
    suspend fun applyAsVendor(
        @Body request: BffVendorApplyRequest
    ): BffVendorStoreProfileDto

    @GET("wp-json/worgcart/v1/vendors/me/store")
    suspend fun getMyVendorStore(): BffVendorStoreProfileDto

    @PATCH("wp-json/worgcart/v1/vendors/me/store")
    suspend fun updateMyVendorStore(
        @Body request: BffVendorStoreProfileDto
    ): BffVendorStoreProfileDto

    @GET("wp-json/worgcart/v1/vendors/me/products")
    suspend fun getMyVendorProducts(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): BffPagedResponse<BffProductDto>

    @POST("wp-json/worgcart/v1/vendors/me/products")
    suspend fun createMyVendorProduct(
        @Body request: BffVendorProductUpsertRequest
    ): BffProductDto

    @PATCH("wp-json/worgcart/v1/vendors/me/products/{id}")
    suspend fun updateMyVendorProduct(
        @Path("id") productId: Int,
        @Body request: BffVendorProductUpsertRequest
    ): BffProductDto

    @DELETE("wp-json/worgcart/v1/vendors/me/products/{id}")
    suspend fun deleteMyVendorProduct(
        @Path("id") productId: Int
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/vendors/me/orders")
    suspend fun getMyVendorOrders(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): BffPagedResponse<BffOrderDto>

    @PATCH("wp-json/worgcart/v1/vendors/me/orders/{id}/fulfillment")
    suspend fun updateMyVendorOrderFulfillment(
        @Path("id") orderId: Int,
        @Body request: BffVendorFulfillmentRequest
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/vendors/me/payouts")
    suspend fun getMyVendorPayouts(): BffVendorPayoutsResponse

    // -----------------------------------------------------------------------
    // F. Admin & Store Settings Flow
    // -----------------------------------------------------------------------

    @GET("wp-json/worgcart/v1/admin/dashboard")
    suspend fun getAdminDashboard(): BffAdminDashboardResponse

    @GET("wp-json/worgcart/v1/admin/applications")
    suspend fun getAdminApplications(
        @Query("type") type: String? = null,
        @Query("status") status: String? = "pending"
    ): BffPagedResponse<BffAdminApplicationDto>

    @POST("wp-json/worgcart/v1/admin/applications/{id}/decision")
    suspend fun decideAdminApplication(
        @Path("id") applicationId: String,
        @Body request: BffAdminDecisionRequest
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/admin/refunds")
    suspend fun getAdminRefunds(
        @Query("status") status: String? = "pending"
    ): BffPagedResponse<BffRefundRequestDto>

    @POST("wp-json/worgcart/v1/admin/refunds/{id}/decision")
    suspend fun decideAdminRefund(
        @Path("id") refundId: String,
        @Body request: BffAdminDecisionRequest
    ): BffMessageResponse

    @GET("wp-json/worgcart/v1/admin/store-settings")
    suspend fun getAdminStoreSettings(): BffAdminStoreSettingsDto

    @PATCH("wp-json/worgcart/v1/admin/store-settings")
    suspend fun updateAdminStoreSettings(
        @Body request: BffAdminStoreSettingsDto
    ): BffAdminStoreSettingsDto

    companion object {

        fun provideMoshi(): Moshi {
            return Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
        }

        /**
         * Ensures the configured base URL is strictly HTTPS (with trailing slash).
         */
        fun normalizeHttpsBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim().removeSuffix("/")
            require(trimmed.startsWith("https://", ignoreCase = true)) {
                "WorgCart BFF requires an HTTPS base URL."
            }
            return "$trimmed/"
        }

        fun provideOkHttpClient(
            tokenStorage: TokenStorage,
            tokenRefresher: TokenRefresher? = null,
            appCheckTokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { null },
            onSessionExpired: () -> Unit = {},
            isDebug: Boolean = BuildConfig.DEBUG
        ): OkHttpClient {
            val builder = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor(tokenStorage, appCheckTokenProvider))
                .addInterceptor(AuthInterceptor.createSafeLoggingInterceptor(isDebug))
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)

            if (tokenRefresher != null) {
                builder.authenticator(
                    TokenRefreshAuthenticator(
                        tokenStorage = tokenStorage,
                        tokenRefresher = tokenRefresher,
                        onSessionExpired = onSessionExpired
                    )
                )
            }

            return builder.build()
        }

        /**
         * Creates a thin [WooCommerceApiService] configured against `/wp-json/worgcart/v1/`
         * with an isolated unauthenticated refresh client to prevent 401 recursion.
         */
        fun create(
            baseUrl: String,
            tokenStorage: TokenStorage = InMemoryTokenStorage(),
            appCheckTokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { null },
            onSessionExpired: () -> Unit = {},
            moshi: Moshi = provideMoshi(),
            isDebug: Boolean = BuildConfig.DEBUG
        ): WooCommerceApiService {
            val formattedBaseUrl = normalizeHttpsBaseUrl(baseUrl)

            // Dedicated minimal client for /auth/refresh (no Authenticator attached).
            val refreshHttpClient = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor.createSafeLoggingInterceptor(isDebug))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            val refreshService = Retrofit.Builder()
                .baseUrl(formattedBaseUrl)
                .client(refreshHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WooCommerceApiService::class.java)

            val refresher = TokenRefresher { refreshToken ->
                val response = refreshService.refreshTokenCall(BffRefreshRequest(refreshToken)).execute()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        RefreshedTokenPair(
                            accessToken = body.accessToken,
                            refreshToken = body.refreshToken,
                            expiresInSeconds = body.expiresIn
                        )
                    } else null
                } else null
            }

            val okHttpClient = provideOkHttpClient(
                tokenStorage = tokenStorage,
                tokenRefresher = refresher,
                appCheckTokenProvider = appCheckTokenProvider,
                onSessionExpired = onSessionExpired,
                isDebug = isDebug
            )

            return Retrofit.Builder()
                .baseUrl(formattedBaseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WooCommerceApiService::class.java)
        }

        /**
         * Creates a [WooCommerceApiService] wired to [WorgCartAuthInterceptor] and
         * single-flight [WorgCartTokenAuthenticator] backed by a dedicated
         * authenticator-free [WorgCartAuthApi] client for `/auth/refresh`.
         */
        fun createWithAuthBridge(
            baseUrl: String,
            tokenStore: WorgCartTokenStore,
            appCheckTokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { null },
            onSessionExpired: () -> Unit = {},
            moshi: Moshi = provideMoshi(),
            isDebug: Boolean = BuildConfig.DEBUG
        ): WooCommerceApiService {
            val formattedBaseUrl = normalizeHttpsBaseUrl(baseUrl)

            val refreshHttpClient = OkHttpClient.Builder()
                .addInterceptor(WorgCartAuthInterceptor(tokenStore, appCheckTokenProvider))
                .addInterceptor(WorgCartAuthInterceptor.createSafeLoggingInterceptor(isDebug))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            val refreshAuthApi = Retrofit.Builder()
                .baseUrl(formattedBaseUrl)
                .client(refreshHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WorgCartAuthApi::class.java)

            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(WorgCartAuthInterceptor(tokenStore, appCheckTokenProvider))
                .addInterceptor(WorgCartAuthInterceptor.createSafeLoggingInterceptor(isDebug))
                .authenticator(
                    WorgCartTokenAuthenticator(
                        tokenStore = tokenStore,
                        refreshAuthApi = refreshAuthApi,
                        onSessionExpired = onSessionExpired
                    )
                )
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(formattedBaseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WooCommerceApiService::class.java)
        }
    }
}
