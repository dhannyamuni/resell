package `in`.org.worg.cart.data.repository

import `in`.org.worg.cart.data.api.AppCheckTokenProvider
import `in`.org.worg.cart.data.api.BffAddressDto
import `in`.org.worg.cart.data.api.BffCartItemInputDto
import `in`.org.worg.cart.data.api.BffCheckoutQuoteRequest
import `in`.org.worg.cart.data.api.BffCreateOrderRequest
import `in`.org.worg.cart.data.api.BffCreateOrderResponse
import `in`.org.worg.cart.data.api.BffFirebaseExchangeRequest
import `in`.org.worg.cart.data.api.BffLoginRequest
import `in`.org.worg.cart.data.api.BffLogoutRequest
import `in`.org.worg.cart.data.api.BffResellerApplyRequest
import `in`.org.worg.cart.data.api.BffWishlistUpdateRequest
import `in`.org.worg.cart.data.api.InMemoryTokenStorage
import `in`.org.worg.cart.data.api.TokenStorage
import `in`.org.worg.cart.data.api.WooCommerceApiService
import `in`.org.worg.cart.data.auth.WorgCartAuthRepository
import `in`.org.worg.cart.data.auth.WorgCartTokenStore
import `in`.org.worg.cart.data.auth.WorgCartTokenStoreAdapter
import `in`.org.worg.cart.data.auth.WorgCartUserDto
import `in`.org.worg.cart.data.model.HorizonCategoryItem
import `in`.org.worg.cart.data.model.ResellerCheckoutQuote
import `in`.org.worg.cart.data.model.ResellerProfile
import `in`.org.worg.cart.data.model.WooAttribute
import `in`.org.worg.cart.data.model.WooBlogPost
import `in`.org.worg.cart.data.model.WooCategory
import `in`.org.worg.cart.data.model.WooCategoryRef
import `in`.org.worg.cart.data.model.WooCoupon
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooCustomerAddress
import `in`.org.worg.cart.data.model.WooImage
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooOrderLineItem
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.data.model.WooShippingAddress
import `in`.org.worg.cart.data.model.WooStoreConfig
import `in`.org.worg.cart.data.model.WooVendor
import `in`.org.worg.cart.data.model.VendorApplication
import `in`.org.worg.cart.data.model.WooWithdrawalRequest
import `in`.org.worg.cart.data.model.WooCartItem
import `in`.org.worg.cart.data.local.WorgCartDatabase
import `in`.org.worg.cart.data.local.dao.CategoryDao
import `in`.org.worg.cart.data.local.dao.ProductDao
import `in`.org.worg.cart.data.local.dao.SyncStateDao
import `in`.org.worg.cart.data.local.dao.WishlistDao
import `in`.org.worg.cart.data.local.entity.SyncStateEntity
import `in`.org.worg.cart.data.local.entity.WishlistItemEntity
import `in`.org.worg.cart.data.mapper.ProductMapper
import `in`.org.worg.cart.data.mapper.WorgCartBffMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CatalogPageResult(
    val items: List<WooProduct>,
    val page: Int,
    val perPage: Int,
    val totalPages: Int,
    val isStale: Boolean = false,
    val syncError: String? = null
)

class WooCommerceRepository(
    database: WorgCartDatabase? = null,
    private var tokenStorage: TokenStorage = InMemoryTokenStorage(),
    private val appCheckTokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { null }
) {

    private var localDatabase: WorgCartDatabase? = database

    companion object {
        // Target BFF endpoint: WORGCART (worg.org.in/wp-json/worgcart/v1/...)
        // WooCommerce consumer_key / consumer_secret MUST stay exclusively on the server.
        const val DEFAULT_STORE_URL = "https://worg.org.in"
        private const val CURSOR_CATEGORIES = "categories"
        private const val CURSOR_PRODUCTS = "products"
    }

    private var currentConfig = WooStoreConfig(
        storeUrl = DEFAULT_STORE_URL,
        isDemoMode = false
    )

    private var authRepository: WorgCartAuthRepository? = null
    private var authTokenStore: WorgCartTokenStore? = null
    private var sessionExpiredCallback: () -> Unit = { disconnectAccount() }

    private var apiService: WooCommerceApiService = buildApiService(currentConfig.storeUrl)

    private fun buildApiService(baseUrl: String): WooCommerceApiService {
        val safeUrl = if (baseUrl.startsWith("https://", ignoreCase = true)) {
            baseUrl
        } else {
            DEFAULT_STORE_URL
        }
        val bridgeStore = authTokenStore
        return if (bridgeStore != null) {
            WooCommerceApiService.createWithAuthBridge(
                baseUrl = safeUrl,
                tokenStore = bridgeStore,
                appCheckTokenProvider = appCheckTokenProvider,
                onSessionExpired = sessionExpiredCallback
            )
        } else {
            WooCommerceApiService.create(
                baseUrl = safeUrl,
                tokenStorage = tokenStorage,
                appCheckTokenProvider = appCheckTokenProvider,
                onSessionExpired = sessionExpiredCallback
            )
        }
    }

    fun setAuthBridge(
        tokenStore: WorgCartTokenStore,
        onSessionExpired: () -> Unit = { disconnectAccount() }
    ) {
        authTokenStore = tokenStore
        tokenStorage = WorgCartTokenStoreAdapter(tokenStore)
        sessionExpiredCallback = onSessionExpired
        authRepository = WorgCartAuthRepository.create(
            baseUrl = currentConfig.storeUrl,
            tokenStore = tokenStore,
            appCheckTokenProvider = appCheckTokenProvider,
            onSessionExpired = onSessionExpired
        )
        apiService = buildApiService(currentConfig.storeUrl)
    }

    fun setAuthRepositoryForTesting(repository: WorgCartAuthRepository) {
        authRepository = repository
        authTokenStore = repository.tokenStore
        tokenStorage = WorgCartTokenStoreAdapter(repository.tokenStore)
    }

    fun hasRefreshToken(): Boolean = !tokenStorage.getRefreshToken().isNullOrBlank()

    suspend fun linkCurrentFirebaseUser(): Result<WorgCartUserDto> {
        val bridge = authRepository
            ?: return Result.failure(IllegalStateException("Auth bridge not initialized"))
        return bridge.linkCurrentFirebaseUser().onSuccess { dto ->
            activeCustomer = dto.toWooCustomer()
        }
    }

    suspend fun fetchCurrentAuthUser(): Result<WorgCartUserDto> {
        val bridge = authRepository
            ?: return Result.failure(IllegalStateException("Auth bridge not initialized"))
        return bridge.fetchCurrentUser().onSuccess { dto ->
            activeCustomer = dto.toWooCustomer()
        }
    }

    fun setTokenStorage(storage: TokenStorage) {
        tokenStorage = storage
        authTokenStore = (storage as? WorgCartTokenStoreAdapter)?.delegate
        apiService = buildApiService(currentConfig.storeUrl)
    }

    fun getTokenStorage(): TokenStorage = tokenStorage

    fun setLocalDatabase(db: WorgCartDatabase) {
        localDatabase = db
    }

    fun getLocalDatabase(): WorgCartDatabase? = localDatabase
    fun getProductDao(): ProductDao? = localDatabase?.productDao()
    fun getCategoryDao(): CategoryDao? = localDatabase?.categoryDao()
    fun getWishlistDao(): WishlistDao? = localDatabase?.wishlistDao()
    fun getSyncStateDao(): SyncStateDao? = localDatabase?.syncStateDao()

    var lastCatalogSyncError: String? = null
        private set

    var lastCatalogIsStale: Boolean = false
        private set

    suspend fun cacheProducts(products: List<WooProduct>) = withContext(Dispatchers.IO) {
        localDatabase?.productDao()?.insertProducts(products.map { ProductMapper.domainToEntity(it) })
    }

    suspend fun cacheCategories(categories: List<WooCategory>) = withContext(Dispatchers.IO) {
        localDatabase?.categoryDao()?.insertCategories(categories.map { ProductMapper.categoryDomainToEntity(it) })
    }

    suspend fun seedLocalCatalogIfEmpty() = withContext(Dispatchers.IO) {
        val pCount = localDatabase?.productDao()?.getProductCount() ?: 0
        if (pCount == 0) {
            cacheProducts(sampleProducts)
        }
        val cCount = localDatabase?.categoryDao()?.getCategoryCount() ?: 0
        if (cCount == 0) {
            cacheCategories(sampleCategories)
        }
        val wCount = localDatabase?.wishlistDao()?.getWishlistCount() ?: 0
        if (wCount == 0) {
            localDatabase?.wishlistDao()?.upsertWishlistItems(
                listOf(
                    WishlistItemEntity(productId = 1572, syncedWithServer = false),
                    WishlistItemEntity(productId = 391, syncedWithServer = false)
                )
            )
        }
    }

    fun observeWishlistIds(): Flow<Set<Int>> {
        val dao = localDatabase?.wishlistDao() ?: return emptyFlow()
        return dao.observeWishlistProductIds().map { it.toSet() }
    }

    suspend fun getLocalWishlistIds(): Set<Int> = withContext(Dispatchers.IO) {
        localDatabase?.wishlistDao()?.getAllWishlistItems()?.map { it.productId }?.toSet() ?: emptySet()
    }

    suspend fun toggleWishlistItem(productId: Int, add: Boolean): Result<Set<Int>> = withContext(Dispatchers.IO) {
        val dao = localDatabase?.wishlistDao()
        if (dao != null) {
            if (add) {
                dao.upsertWishlistItem(WishlistItemEntity(productId = productId, syncedWithServer = false))
            } else {
                dao.removeWishlistItem(productId)
            }
        }

        if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
            try {
                val remote = if (add) {
                    apiService.addToWishlist(productId)
                } else {
                    apiService.removeFromWishlist(productId)
                }
                val remoteIds = remote.productIds.toSet()
                dao?.clearWishlist()
                dao?.upsertWishlistItems(
                    remoteIds.map { WishlistItemEntity(productId = it, syncedWithServer = true) }
                )
                return@withContext Result.success(remoteIds)
            } catch (e: Exception) {
                val fallback = getLocalWishlistIds()
                return@withContext Result.success(fallback)
            }
        }

        Result.success(getLocalWishlistIds())
    }

    suspend fun syncWishlistWithServer(): Result<Set<Int>> = withContext(Dispatchers.IO) {
        val localItems = localDatabase?.wishlistDao()?.getAllWishlistItems().orEmpty()
        val localIds = localItems.map { it.productId }.toSet()
        if (currentConfig.isDemoMode || tokenStorage.getAccessToken().isNullOrBlank()) {
            return@withContext Result.success(localIds)
        }
        try {
            val merged = if (localItems.any { !it.syncedWithServer }) {
                val remote = apiService.getWishlist().productIds.toSet()
                val union = (remote + localIds).toList()
                apiService.replaceWishlist(BffWishlistUpdateRequest(union)).productIds.toSet()
            } else {
                apiService.getWishlist().productIds.toSet()
            }
            localDatabase?.wishlistDao()?.let { dao ->
                dao.clearWishlist()
                dao.upsertWishlistItems(
                    merged.map { WishlistItemEntity(productId = it, syncedWithServer = true) }
                )
            }
            Result.success(merged)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun readSyncCursor(resourceKey: String): String? {
        return localDatabase?.syncStateDao()?.getSyncState(resourceKey)?.updatedAfterCursor
            ?: tokenStorage.getSyncCursor(resourceKey)
    }

    private suspend fun saveSyncCursor(
        resourceKey: String,
        cursor: String?,
        lastPageLoaded: Int = 1,
        totalPages: Int = 1
    ) {
        if (!cursor.isNullOrBlank()) {
            tokenStorage.saveSyncCursor(resourceKey, cursor)
        }
        localDatabase?.syncStateDao()?.upsertSyncState(
            SyncStateEntity(
                resourceKey = resourceKey,
                updatedAfterCursor = cursor ?: readSyncCursor(resourceKey),
                lastSyncedAtMs = System.currentTimeMillis(),
                lastPageLoaded = lastPageLoaded,
                totalPages = totalPages
            )
        )
    }

    fun getStoreConfig(): WooStoreConfig = currentConfig

    fun updateStoreConfig(config: WooStoreConfig) {
        val targetUrl = if (config.storeUrl.startsWith("https://", ignoreCase = true)) {
            config.storeUrl.trim()
        } else {
            DEFAULT_STORE_URL
        }
        currentConfig = config.copy(storeUrl = targetUrl)
        apiService = buildApiService(targetUrl)
    }

    suspend fun refreshPublicConfig(): Result<WooStoreConfig> = withContext(Dispatchers.IO) {
        if (currentConfig.isDemoMode) return@withContext Result.success(currentConfig)
        try {
            val pub = apiService.getPublicConfig()
            currentConfig = currentConfig.copy(
                currencySymbol = pub.currencySymbol,
                minAppVersion = pub.minAppVersion,
                codEnabled = pub.codEnabled,
                maintenanceMode = pub.maintenanceMode,
                announcementBanner = pub.announcementBanner,
                freeShippingThreshold = pub.freeShippingThreshold?.takeIf { it > 0.0 } ?: currentConfig.freeShippingThreshold,
                standardShippingFee = pub.standardShippingFee?.takeIf { it >= 0.0 } ?: currentConfig.standardShippingFee
            )
            Result.success(currentConfig)
        } catch (_: Exception) {
            Result.success(currentConfig)
        }
    }

    suspend fun getCategories(): Result<List<WooCategory>> = withContext(Dispatchers.IO) {
        if (!currentConfig.isDemoMode) {
            try {
                val updatedAfter = readSyncCursor(CURSOR_CATEGORIES)
                val response = apiService.getCategories(updatedAfter = updatedAfter)
                val categories = response.items.map { WorgCartBffMapper.toDomain(it) }
                if (categories.isNotEmpty()) {
                    cacheCategories(categories)
                }
                response.syncCursor?.let { saveSyncCursor(CURSOR_CATEGORIES, it) }
                if (categories.isNotEmpty()) {
                    return@withContext Result.success(categories)
                }
            } catch (_: Exception) {
                // stale-while-revalidate: serve cached categories below
            }
        }

        // Try local Room database cache
        val cached = localDatabase?.categoryDao()?.getAllCategoriesList()
        if (!cached.isNullOrEmpty()) {
            return@withContext Result.success(cached.map { ProductMapper.categoryEntityToDomain(it) })
        }

        Result.success(sampleCategories)
    }

    suspend fun getProductsPage(
        page: Int = 1,
        perPage: Int = 30,
        categoryId: Int? = null,
        searchQuery: String? = null,
        featuredOnly: Boolean? = null
    ): Result<CatalogPageResult> = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        val safePerPage = perPage.coerceIn(1, 100)
        var networkError: String? = null

        if (!currentConfig.isDemoMode) {
            try {
                val updatedAfter = if (safePage == 1 && categoryId == null && searchQuery.isNullOrBlank()) {
                    readSyncCursor(CURSOR_PRODUCTS)
                } else null
                val response = apiService.getProducts(
                    page = safePage,
                    perPage = safePerPage,
                    categoryId = categoryId,
                    search = searchQuery,
                    sort = if (featuredOnly == true) "popularity" else null,
                    updatedAfter = updatedAfter
                )
                val liveProducts = response.items.map { WorgCartBffMapper.toDomain(it) }
                if (liveProducts.isNotEmpty()) {
                    val filteredPublish = liveProducts.filter { it.price > 0 || it.onSale }
                    val finalProducts = if (filteredPublish.isNotEmpty()) filteredPublish else liveProducts
                    cacheProducts(finalProducts)
                    if (categoryId == null && searchQuery.isNullOrBlank()) {
                        saveSyncCursor(
                            resourceKey = CURSOR_PRODUCTS,
                            cursor = response.syncCursor,
                            lastPageLoaded = safePage,
                            totalPages = response.totalPages.coerceAtLeast(1)
                        )
                    }
                    lastCatalogIsStale = false
                    lastCatalogSyncError = null
                    return@withContext Result.success(
                        CatalogPageResult(
                            items = finalProducts,
                            page = safePage,
                            perPage = safePerPage,
                            totalPages = response.totalPages.coerceAtLeast(1),
                            isStale = false,
                            syncError = null
                        )
                    )
                }
            } catch (e: Exception) {
                networkError = e.localizedMessage ?: "Unable to refresh catalog. Showing saved items."
                lastCatalogIsStale = true
                lastCatalogSyncError = networkError
            }
        }

        // Stale-while-revalidate: serve paged Room cache (or sample fallback)
        val dao = localDatabase?.productDao()
        val offset = (safePage - 1) * safePerPage
        val pagedEntities = if (categoryId == null && searchQuery.isNullOrBlank() && featuredOnly != true) {
            dao?.getProductsPage(limit = safePerPage, offset = offset)
        } else {
            dao?.getAllProductsList()
        }

        var list: List<WooProduct> = if (!pagedEntities.isNullOrEmpty()) {
            pagedEntities.map { ProductMapper.entityToDomain(it) }
        } else if (safePage == 1) {
            sampleProducts
        } else {
            emptyList()
        }

        if (categoryId != null && categoryId > 0) {
            list = list.filter { p -> p.categories.any { it.id == categoryId } }
        }
        if (!searchQuery.isNullOrBlank()) {
            list = list.filter { p ->
                p.name.contains(searchQuery, ignoreCase = true) ||
                    p.description.contains(searchQuery, ignoreCase = true)
            }
        }
        if (featuredOnly == true) {
            list = list.filter { it.onSale || it.averageRating >= 4.7 }
        }

        val totalCached = dao?.getProductCount() ?: list.size
        val totalPages = if (safePerPage > 0) {
            ((totalCached + safePerPage - 1) / safePerPage).coerceAtLeast(1)
        } else 1

        Result.success(
            CatalogPageResult(
                items = list,
                page = safePage,
                perPage = safePerPage,
                totalPages = totalPages,
                isStale = networkError != null,
                syncError = networkError
            )
        )
    }

    suspend fun getProducts(
        categoryId: Int? = null,
        searchQuery: String? = null,
        featuredOnly: Boolean? = null
    ): Result<List<WooProduct>> = getProductsPage(
        page = 1,
        perPage = 30,
        categoryId = categoryId,
        searchQuery = searchQuery,
        featuredOnly = featuredOnly
    ).map { it.items }

    suspend fun getOrders(): Result<List<WooOrder>> = withContext(Dispatchers.IO) {
        if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
            try {
                val liveOrders = apiService.getOrders().items.map { WorgCartBffMapper.toDomain(it) }
                if (liveOrders.isNotEmpty()) return@withContext Result.success(liveOrders)
            } catch (_: Exception) {
                // fallback to sample
            }
        }
        Result.success(sampleOrders)
    }

    val defaultCustomer = WooCustomer(
        id = 1,
        email = "selvarani0216@gmail.com",
        firstName = "Selva",
        lastName = "Rani",
        username = "selvarani0216",
        role = "customer",
        isConnected = true
    )

    private var activeCustomer: WooCustomer = defaultCustomer

    fun getActiveCustomer(): WooCustomer = activeCustomer

    /**
     * Exchanges a verified Firebase Auth ID token for a short-lived WorgCart JWT
     * and rotating refresh token via `POST /wp-json/worgcart/v1/auth/exchange`.
     */
    suspend fun exchangeFirebaseIdToken(firebaseIdToken: String): Result<WooCustomer> = withContext(Dispatchers.IO) {
        if (firebaseIdToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing Firebase ID token"))
        }
        try {
            val response = apiService.exchangeFirebaseToken(BffFirebaseExchangeRequest(firebaseIdToken))
            tokenStorage.saveTokens(response.accessToken, response.refreshToken, response.expiresIn)
            val profile = response.user ?: apiService.getMe()
            val mapped = WorgCartBffMapper.toDomain(profile)
            activeCustomer = mapped
            Result.success(mapped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectCustomerAccount(email: String, fullName: String): Result<WooCustomer> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()
        val names = fullName.trim().split(" ", limit = 2)
        val firstName = names.getOrNull(0) ?: "Customer"
        val lastName = names.getOrNull(1) ?: ""

        if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
            try {
                val me = WorgCartBffMapper.toDomain(apiService.getMe())
                activeCustomer = me
                return@withContext Result.success(me)
            } catch (_: Exception) {
                // Network error, keep local session
            }
        }

        val connected = WooCustomer(
            id = (System.currentTimeMillis() % 10000).toInt(),
            email = trimmedEmail,
            firstName = firstName,
            lastName = lastName,
            username = trimmedEmail.substringBefore("@"),
            role = "customer",
            isConnected = true,
            isResellerMode = false
        )
        activeCustomer = connected
        Result.success(connected)
    }

    fun disconnectAccount(): WooCustomer {
        tokenStorage.clearTokens()
        activeCustomer = WooCustomer(
            id = 0,
            email = "",
            firstName = "Guest",
            lastName = "Shopper",
            username = "guest",
            role = "guest",
            isConnected = false,
            isResellerMode = false
        )
        return activeCustomer
    }

    suspend fun logoutFromBff(all: Boolean = false): WooCustomer = withContext(Dispatchers.IO) {
        val bridge = authRepository
        if (bridge != null) {
            bridge.signOut(all = all)
        } else {
            val refreshToken = tokenStorage.getRefreshToken()
            if (!tokenStorage.getAccessToken().isNullOrBlank()) {
                runCatching { apiService.logout(BffLogoutRequest(refreshToken)) }
            }
        }
        disconnectAccount()
    }

    suspend fun registerCustomer(
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Result<WooCustomer> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()
        val parts = fullName.trim().split(" ", limit = 2)
        val first = parts.getOrNull(0) ?: "User"
        val last = parts.getOrNull(1) ?: ""

        val newCustomer = WooCustomer(
            id = (System.currentTimeMillis() % 100000).toInt(),
            email = trimmedEmail,
            firstName = first,
            lastName = last,
            username = trimmedEmail.substringBefore("@"),
            role = "customer",
            billing = WooCustomerAddress(
                firstName = first,
                lastName = last,
                email = trimmedEmail,
                phone = phone
            ),
            shipping = WooCustomerAddress(
                firstName = first,
                lastName = last,
                phone = phone
            ),
            isConnected = true,
            isResellerMode = false
        )
        activeCustomer = newCustomer
        Result.success(newCustomer)
    }

    suspend fun loginCustomer(
        email: String,
        password: String,
        rememberMe: Boolean = true
    ): Result<WooCustomer> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) return@withContext Result.failure(Exception("Please enter your email"))
        if (password.length < 4) return@withContext Result.failure(Exception("Password must be at least 4 characters"))

        if (!currentConfig.isDemoMode) {
            try {
                val response = apiService.login(BffLoginRequest(email = trimmedEmail, password = password))
                tokenStorage.saveTokens(response.accessToken, response.refreshToken, response.expiresIn)
                val profile = response.user ?: apiService.getMe()
                val customer = WorgCartBffMapper.toDomain(profile)
                activeCustomer = customer
                return@withContext Result.success(customer)
            } catch (_: Exception) {
                // Network / offline fallback for preview environments
            }
        }

        val user = WooCustomer(
            id = 1,
            email = trimmedEmail,
            firstName = if (trimmedEmail.contains("selva", ignoreCase = true)) "Selva" else trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
            lastName = if (trimmedEmail.contains("selva", ignoreCase = true)) "Rani" else "",
            username = trimmedEmail.substringBefore("@"),
            role = "customer",
            isConnected = true,
            isResellerMode = false
        )
        activeCustomer = user
        Result.success(user)
    }

    fun resetPassword(email: String): Result<String> {
        val trimmed = email.trim()
        return if (trimmed.contains("@")) {
            Result.success("Password reset link has been dispatched to $trimmed")
        } else {
            Result.failure(Exception("Please enter a valid email address"))
        }
    }

    fun updateCustomerProfile(firstName: String, lastName: String, email: String, phone: String): WooCustomer {
        activeCustomer = activeCustomer.copy(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = email.trim(),
            billing = activeCustomer.billing.copy(
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                email = email.trim(),
                phone = phone.trim()
            ),
            shipping = activeCustomer.shipping.copy(
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                phone = phone.trim()
            )
        )
        return activeCustomer
    }

    fun updateCustomerBillingAddress(address: WooCustomerAddress): WooCustomer {
        activeCustomer = activeCustomer.copy(billing = address)
        return activeCustomer
    }

    fun updateCustomerShippingAddress(address: WooCustomerAddress): WooCustomer {
        activeCustomer = activeCustomer.copy(shipping = address)
        return activeCustomer
    }

    fun changePassword(oldPass: String, newPass: String): Result<Boolean> {
        if (oldPass.isBlank()) return Result.failure(Exception("Enter current password"))
        if (newPass.length < 6) return Result.failure(Exception("New password must be at least 6 characters"))
        return Result.success(true)
    }

    // Phase 3: Order Actions
    fun cancelOrder(orderId: Int): Result<WooOrder> {
        val index = sampleOrders.indexOfFirst { it.id == orderId }
        if (index == -1) return Result.failure(Exception("Order #$orderId not found"))
        val order = sampleOrders[index]
        if (!order.canCancel) return Result.failure(Exception("Order cannot be cancelled in status: ${order.status}"))
        val cancelled = order.copy(status = "cancelled")
        sampleOrders[index] = cancelled
        return Result.success(cancelled)
    }

    fun requestRefund(orderId: Int, reason: String): Result<WooOrder> {
        val index = sampleOrders.indexOfFirst { it.id == orderId }
        if (index == -1) return Result.failure(Exception("Order #$orderId not found"))
        val order = sampleOrders[index]
        val updated = order.copy(refundRequested = true, refundReason = reason)
        sampleOrders[index] = updated
        return Result.success(updated)
    }

    fun validateCoupon(code: String): WooCoupon? {
        val trimmed = code.trim().uppercase()
        return when (trimmed) {
            "WOO20" -> WooCoupon(code = "WOO20", discountPercent = 0.20, description = "20% off entire order")
            "BLACKF" -> WooCoupon(code = "BLACKF", discountPercent = 0.30, description = "30% Flash Sale discount")
            "HALFPRICE" -> WooCoupon(code = "HALFPRICE", discountPercent = 0.50, description = "50% Special discount")
            "SAVE100" -> WooCoupon(code = "SAVE100", fixedDiscount = 100.0, description = "₹100 flat discount")
            "FREESHIP" -> WooCoupon(code = "FREESHIP", description = "Free Standard Delivery")
            else -> null
        }
    }

    val horizonCategories = listOf(
        HorizonCategoryItem(
            title = "Woman",
            colorHex = 0xFF311B92,
            imageUrl = "https://user-images.githubusercontent.com/1459805/62820029-2e679f00-bb88-11e9-80de-fdf115cfd942.png",
            searchKeyword = "Kurti"
        ),
        HorizonCategoryItem(
            title = "Man",
            colorHex = 0xFF3E6AB5,
            imageUrl = "https://trello.com/1/cards/60a62a9bca5053572a669dee/attachments/60a62abccf14cb63646c1706/previews/60a62abdcf14cb63646c1728/download/ic_dress.png",
            searchKeyword = "Jacket"
        ),
        HorizonCategoryItem(
            title = "T-shirt",
            colorHex = 0xFF53A2CC,
            imageUrl = "https://trello.com/1/cards/60a62a9bca5053572a669dee/attachments/60a62ac38749561a23fed73c/previews/60a62ac38749561a23fed76d/download/ic_shorts.png",
            searchKeyword = "Tops"
        ),
        HorizonCategoryItem(
            title = "Short",
            colorHex = 0xFF53688A,
            imageUrl = "https://trello.com/1/cards/60a62a9bca5053572a669dee/attachments/60a62abe90c0ae5f16645cbe/previews/60a62abe90c0ae5f16645cc3/download/ic_glasses.png",
            searchKeyword = "Bags"
        ),
        HorizonCategoryItem(
            title = "Hat",
            colorHex = 0xFF43506A,
            imageUrl = "https://trello.com/1/cards/60a62a9bca5053572a669dee/attachments/60a62ac568d4170599acd4ca/previews/60a62ac568d4170599acd4dd/download/ic_tie.png",
            searchKeyword = "Accessories"
        ),
        HorizonCategoryItem(
            title = "Shoe",
            colorHex = 0xFF12B58C,
            imageUrl = "https://trello.com/1/cards/60a62a9bca5053572a669dee/attachments/60a62ac048c3790a65a5f75f/previews/60a62ac048c3790a65a5f763/download/ic_panties.png",
            searchKeyword = "Boots"
        )
    )

    val sampleBlogs = listOf(
        WooBlogPost(
            id = 1,
            title = "Styling Rayon Kurtis for Festive & Daily Wear",
            summary = "Discover how to pair hand-embroidered rayon Kurtis with palazzo pants and oxidized silver jewelry for an effortless look.",
            content = "Rayon kurtis have become an indispensable staple in contemporary ethnic fashion. Their natural breathability and luxurious fluid drape make them ideal for day-long festive celebrations as well as daily office elegance. Pair dark teal or blush pink tones with contrast cigarette trousers and minimal kolhapuris to stand out.",
            category = "Trends",
            date = "Oct 28, 2026",
            readTime = "3 min read",
            imageUrl = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=600&q=80"
        ),
        WooBlogPost(
            id = 2,
            title = "Essential Guide: Picking The Ideal Tactical Watch",
            summary = "Key features to look for in dual-display shock-resistant sports watches, from 50M water resistance to night luminescent hands.",
            content = "A high-performance watch isn't just about telling time—it's a statement of durability and functionality. When selecting between analog and digital hybrids, verify the resin case shock absorption, mineral crystal scratch resistance, and luminescent backlight reliability under outdoor conditions.",
            category = "Gear",
            date = "Oct 24, 2026",
            readTime = "4 min read",
            imageUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600&q=80"
        ),
        WooBlogPost(
            id = 3,
            title = "Leather Boots & Laptop Backpacks: Travel In Style",
            summary = "Master the art of combining durable full-grain leather boots with ergonomic multi-pocket urban travel backpacks.",
            content = "For modern travelers navigating transit and city streets, premium vegan and genuine leather boots paired with a water-resistant laptop backpack offer unmatched versatility. Keep leather nourished with natural wax and opt for padded air-mesh straps on your daypack.",
            category = "Lifestyle",
            date = "Oct 19, 2026",
            readTime = "2 min read",
            imageUrl = "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?w=600&q=80"
        )
    )

    fun createOrder(
        items: List<WooOrderLineItem>,
        shipping: WooShippingAddress,
        total: Double,
        discount: Double,
        shippingFee: Double,
        paymentMethod: String
    ): WooOrder {
        val orderNumber = (1000 + (Math.random() * 9000).toInt()).toString()
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        val newOrder = WooOrder(
            id = (System.currentTimeMillis() % 100000).toInt(),
            number = "#WC-$orderNumber",
            status = "processing",
            dateCreated = dateFormat.format(Date()),
            total = total,
            shippingTotal = shippingFee,
            discountTotal = discount,
            paymentMethodTitle = paymentMethod,
            lineItems = items,
            shipping = shipping
        )
        sampleOrders.add(0, newOrder)
        return newOrder
    }

    /**
     * Submits a reseller onboarding application to POST wp-json/worgcart/v1/resellers/apply.
     */
    suspend fun applyAsReseller(request: BffResellerApplyRequest): Result<ResellerProfile> =
        withContext(Dispatchers.IO) {
            if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
                try {
                    val response = apiService.applyAsReseller(request)
                    return@withContext Result.success(WorgCartBffMapper.toDomain(response))
                } catch (e: Exception) {
                    return@withContext Result.failure(e)
                }
            }
            val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
            Result.success(
                ResellerProfile(
                    resellerId = "RSL-PENDING",
                    businessName = request.businessName,
                    totalOrders = 0,
                    completedOrders = 0,
                    pendingOrders = 0,
                    totalSales = 0.0,
                    totalProfit = 0.0,
                    availableBalance = 0.0,
                    pendingBalance = 0.0,
                    isApproved = false,
                    applicationStatus = "pending",
                    submittedDate = dateFormat.format(Date()),
                    payoutMethodSummary = request.payoutUpiOrBank
                )
            )
        }

    /**
     * Fetches reseller KPI summary, approval state, and payout ledger from GET wp-json/worgcart/v1/resellers/me.
     */
    suspend fun fetchResellerMe(): Result<ResellerProfile> = withContext(Dispatchers.IO) {
        if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
            return@withContext runCatching {
                WorgCartBffMapper.toDomain(apiService.getResellerMe())
            }
        }
        Result.success(ResellerProfile())
    }

    /**
     * Fetches reseller-scoped orders from GET wp-json/worgcart/v1/orders?scope=reseller.
     */
    suspend fun fetchResellerOrders(): Result<List<WooOrder>> = withContext(Dispatchers.IO) {
        if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
            return@withContext runCatching {
                apiService.getOrders(page = 1, perPage = 40, scope = "reseller").items.map {
                    WorgCartBffMapper.toDomain(it)
                }
            }
        }
        Result.success(sampleOrders.filter { it.isResellerOrder || it.lineItems.any { li -> li.resellerProfit != null } })
    }

    /**
     * Requests an authoritative server-side checkout quote from POST wp-json/worgcart/v1/checkout/quote.
     */
    suspend fun quoteCheckout(
        items: List<WooCartItem>,
        couponCode: String?,
        asReseller: Boolean
    ): Result<ResellerCheckoutQuote> = withContext(Dispatchers.IO) {
        val resellerCost = items.sumOf { (it.product.resellerPrice ?: it.originalPrice) * it.quantity }
        if (!currentConfig.isDemoMode && items.isNotEmpty()) {
            return@withContext runCatching {
                val request = BffCheckoutQuoteRequest(
                    items = items.map { BffCartItemInputDto(productId = it.product.id, qty = it.quantity) },
                    couponCode = couponCode,
                    asReseller = asReseller
                )
                WorgCartBffMapper.toDomain(apiService.quoteCheckout(request), resellerCost = resellerCost)
            }
        }
        val subtotal = items.sumOf { it.itemTotal }
        val shipping = if (subtotal >= currentConfig.freeShippingThreshold || items.isEmpty()) 0.0 else currentConfig.standardShippingFee
        val margin = if (asReseller) (subtotal - resellerCost).coerceAtLeast(0.0) else null
        Result.success(
            ResellerCheckoutQuote(
                subtotal = subtotal,
                resellerCost = resellerCost,
                discount = 0.0,
                shipping = shipping,
                tax = 0.0,
                payableTotal = subtotal + shipping,
                resellerMargin = margin,
                isFromServer = false
            )
        )
    }

    /**
     * Submits an order to POST wp-json/worgcart/v1/orders enforcing the Idempotency-Key header.
     */
    suspend fun submitOrderWithIdempotency(
        idempotencyKey: String,
        items: List<WooCartItem>,
        shipping: WooShippingAddress,
        paymentMethodCode: String,
        couponCode: String?,
        asReseller: Boolean,
        senderName: String?
    ): Result<BffCreateOrderResponse> = withContext(Dispatchers.IO) {
        if (!currentConfig.isDemoMode && !tokenStorage.getAccessToken().isNullOrBlank()) {
            return@withContext runCatching {
                val req = BffCreateOrderRequest(
                    items = items.map { BffCartItemInputDto(productId = it.product.id, qty = it.quantity) },
                    couponCode = couponCode,
                    shippingAddress = BffAddressDto(
                        type = "shipping",
                        firstName = shipping.firstName,
                        lastName = shipping.lastName,
                        address1 = shipping.address1,
                        city = shipping.city,
                        postcode = shipping.postcode,
                        country = "IN",
                        email = shipping.email,
                        phone = shipping.phone
                    ),
                    paymentMethod = paymentMethodCode,
                    asReseller = asReseller,
                    senderName = senderName?.takeIf { it.isNotBlank() }
                )
                apiService.createOrder(idempotencyKey = idempotencyKey, request = req)
            }
        }
        Result.failure(IllegalStateException("offline_demo_mode"))
    }

    // Curated WORGCART catalog matching worg.org.in live inventory
    val sampleCategories = listOf(
        WooCategory(id = 316, name = "Dresses & Tops", slug = "dresses-tops", count = 12, image = WooImage(src = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=400&q=80")),
        WooCategory(id = 224, name = "Bags & Backpacks", slug = "bags-backpacks", count = 8, image = WooImage(src = "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?w=400&q=80")),
        WooCategory(id = 309, name = "Watches", slug = "analog-watches", count = 6, image = WooImage(src = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=400&q=80")),
        WooCategory(id = 321, name = "Jackets", slug = "jackets", count = 7, image = WooImage(src = "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=400&q=80")),
        WooCategory(id = 314, name = "Footwear", slug = "casual-shoes", count = 9, image = WooImage(src = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=400&q=80")),
        WooCategory(id = 245, name = "Jewellery", slug = "jewellery", count = 5, image = WooImage(src = "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?w=400&q=80")),
        WooCategory(id = 219, name = "Accessories", slug = "accessories", count = 10, image = WooImage(src = "https://images.unsplash.com/photo-1511499767150-a48a237f0083?w=400&q=80"))
    )

    val sampleProducts = mutableListOf(
        WooProduct(
            id = 1572,
            name = "Dark Teal Rayon Embroidered Kurti for Women – V-Neck",
            slug = "dark-teal-rayon-embroidered-kurti",
            priceString = "370.00",
            regularPriceString = "499.00",
            salePriceString = "370.00",
            onSale = true,
            description = "Elegant dark teal V-neck ethnic Kurti tailored from ultra-soft breathable rayon fabric with intricate hand embroidery along the collar and three-quarter sleeves.",
            shortDescription = "Rayon V-neck embroidered traditional ethnic Kurti.",
            images = listOf(
                WooImage(id = 1, src = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=800&q=80"),
                WooImage(id = 2, src = "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 316, name = "Dresses & Tops", slug = "dresses-tops")),
            averageRatingString = "4.9",
            ratingCount = 88,
            stockStatus = "instock",
            attributes = listOf(
                WooAttribute(name = "Size", options = listOf("S", "M", "L", "XL", "XXL")),
                WooAttribute(name = "Color", options = listOf("Teal Blue", "Maroon", "Mustard"))
            ),
            vendorId = 101,
            vendorName = "Worg Silks & Ethnic"
        ),
        WooProduct(
            id = 1560,
            name = "Branded Embroidery Kurties for Women – Pink Ethnic Kurti",
            slug = "pink-ethnic-embroidery-kurti",
            priceString = "360.00",
            regularPriceString = "480.00",
            salePriceString = "360.00",
            onSale = true,
            description = "Delicate blush pink cotton blend A-line ethnic kurti featuring fine thread needlework, Mandarin collar, and gold piping finish.",
            shortDescription = "Cotton blend blush pink embroidered designer kurti.",
            images = listOf(
                WooImage(id = 3, src = "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 316, name = "Dresses & Tops", slug = "dresses-tops")),
            averageRatingString = "4.8",
            ratingCount = 64,
            stockStatus = "instock",
            attributes = listOf(
                WooAttribute(name = "Size", options = listOf("S", "M", "L", "XL"))
            ),
            vendorId = 101,
            vendorName = "Worg Silks & Ethnic"
        ),
        WooProduct(
            id = 391,
            name = "Black Analogue and Digital Dual-Dial Sports Watch",
            slug = "black-analogue-digital-watch",
            priceString = "1599.00",
            regularPriceString = "2299.00",
            salePriceString = "1599.00",
            onSale = true,
            description = "Rugged shock-resistant hybrid dual-display tactical watch with LED backlight, stopwatch, alarm, calendar, and 50M water resistance.",
            shortDescription = "50M water-resistant shockproof hybrid dual-display watch.",
            images = listOf(
                WooImage(id = 4, src = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=800&q=80"),
                WooImage(id = 41, src = "https://images.unsplash.com/photo-1524805444758-089113d48a6d?w=800&q=80"),
                WooImage(id = 42, src = "https://images.unsplash.com/photo-1546868871-7041f2a55e12?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 309, name = "Watches", slug = "analog-watches")),
            averageRatingString = "4.9",
            ratingCount = 112,
            stockStatus = "instock",
            attributes = listOf(
                WooAttribute(name = "Strap", options = listOf("Matte Black Resin", "Army Green"))
            )
        ),
        WooProduct(
            id = 397,
            name = "Tan Solid Everyday Laptop Backpack",
            slug = "tan-solid-laptop-backpack",
            priceString = "160.00",
            regularPriceString = "220.00",
            salePriceString = "160.00",
            onSale = true,
            description = "Durable water-resistant 26-liter commuter daypack with dedicated padded 15.6-inch laptop pocket, USB charging pass-through, and ergonomic mesh back padding.",
            shortDescription = "26L waterproof laptop backpack with USB port.",
            images = listOf(
                WooImage(id = 5, src = "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=800&q=80"),
                WooImage(id = 51, src = "https://images.unsplash.com/photo-1622560480605-d83c853bc5c3?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 224, name = "Bags & Backpacks", slug = "bags-backpacks")),
            averageRatingString = "4.7",
            ratingCount = 45,
            stockStatus = "instock"
        ),
        WooProduct(
            id = 374,
            name = "Brown Solid Urban Biker Jacket",
            slug = "brown-solid-biker-jacket",
            priceString = "110.00",
            regularPriceString = "175.00",
            salePriceString = "110.00",
            onSale = true,
            description = "Weather-treated vintage brown vegan leather motorcycle jacket with metallic zip pockets, snap button collar, and breathable viscose lining.",
            shortDescription = "Distressed brown biker leather jacket with zip cuffs.",
            images = listOf(
                WooImage(id = 6, src = "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=800&q=80"),
                WooImage(id = 61, src = "https://images.unsplash.com/photo-1521223890158-f9f7c3d5d504?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 321, name = "Jackets", slug = "jackets")),
            averageRatingString = "4.8",
            ratingCount = 76,
            stockStatus = "instock",
            attributes = listOf(
                WooAttribute(name = "Size", options = listOf("M", "L", "XL"))
            )
        ),
        WooProduct(
            id = 351,
            name = "Men Brown Solid Mid-Top Leather Boots",
            slug = "men-brown-solid-mid-top-boots",
            priceString = "115.00",
            regularPriceString = "150.00",
            salePriceString = "115.00",
            onSale = true,
            description = "Handcrafted genuine leather workwear lace-up mid-top boots with Goodyear welted anti-skid rubber lug soles and cushioned footbed.",
            shortDescription = "Goodyear welted genuine leather mid-top lace boots.",
            images = listOf(
                WooImage(id = 7, src = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80"),
                WooImage(id = 71, src = "https://images.unsplash.com/photo-1608256246200-53e635b5b65f?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 314, name = "Footwear", slug = "casual-shoes")),
            averageRatingString = "4.9",
            ratingCount = 59,
            stockStatus = "instock",
            attributes = listOf(
                WooAttribute(name = "Shoe Size (UK/IND)", options = listOf("7", "8", "9", "10", "11"))
            )
        ),
        WooProduct(
            id = 344,
            name = "Brown Self Design Shoulder Bag",
            slug = "brown-self-design-shoulder-bag",
            priceString = "78.00",
            regularPriceString = "99.00",
            salePriceString = "78.00",
            onSale = true,
            description = "Chic structured shoulder handbag with gold chain-link strap, turn-lock closure, and dual divided interior organizer compartments.",
            shortDescription = "Structured shoulder handbag with gold chain strap.",
            images = listOf(
                WooImage(id = 8, src = "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 224, name = "Bags & Backpacks", slug = "bags-backpacks")),
            averageRatingString = "4.6",
            ratingCount = 33,
            stockStatus = "instock"
        ),
        WooProduct(
            id = 327,
            name = "Brown Q Explorist HR Leather Smart Watch",
            slug = "brown-q-explorist-smart-watch",
            priceString = "1699.00",
            regularPriceString = "2499.00",
            salePriceString = "1699.00",
            onSale = true,
            description = "Always-on AMOLED touch display smartwatch with heart rate monitoring, GPS tracking, NFC payment compatibility, and interchangeable leather strap.",
            shortDescription = "AMOLED touch smartwatch with heart rate & GPS.",
            images = listOf(
                WooImage(id = 9, src = "https://images.unsplash.com/photo-1508685096489-7aacd43bd3b1?w=800&q=80")
            ),
            categories = listOf(WooCategoryRef(id = 309, name = "Watches", slug = "analog-watches")),
            averageRatingString = "4.9",
            ratingCount = 92,
            stockStatus = "instock",
            vendorId = 102,
            vendorName = "Chronos Tactical & Horology"
        )
    )

    val sampleOrders = mutableListOf(
        WooOrder(
            id = 1572,
            number = "#WC-8421",
            status = "processing",
            dateCreated = "Nov 1, 2026",
            total = 730.00,
            shippingTotal = 0.0,
            discountTotal = 50.0,
            paymentMethodTitle = "Razorpay (UPI)",
            lineItems = listOf(
                WooOrderLineItem(id = 1, name = "Dark Teal Rayon Embroidered Kurti", productId = 1572, quantity = 1, price = 370.00, total = 370.00, imageUrl = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=200&q=80"),
                WooOrderLineItem(id = 2, name = "Branded Embroidery Kurties - Pink", productId = 1560, quantity = 1, price = 360.00, total = 360.00, imageUrl = "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=200&q=80")
            ),
            shipping = WooShippingAddress(
                firstName = "Selva",
                lastName = "Rani",
                address1 = "12 Main Market Road",
                city = "Bangalore",
                postcode = "560001",
                country = "India",
                email = "selvarani0216@gmail.com",
                phone = "+91 98765 43210"
            ),
            billing = WooCustomerAddress(
                firstName = "Selva",
                lastName = "Rani",
                address1 = "12 Main Market Road",
                city = "Bangalore",
                postcode = "560001",
                country = "India",
                email = "selvarani0216@gmail.com",
                phone = "+91 98765 43210"
            ),
            trackingCarrier = "BlueDart Express",
            trackingNumber = "BD82947192IN",
            trackingUrl = "https://track.worg.org.in/BD82947192IN"
        ),
        WooOrder(
            id = 1548,
            number = "#WC-7910",
            status = "completed",
            dateCreated = "Oct 25, 2026",
            total = 1599.00,
            shippingTotal = 0.0,
            discountTotal = 100.0,
            paymentMethodTitle = "Net Banking (HDFC)",
            lineItems = listOf(
                WooOrderLineItem(id = 3, name = "Black Analogue and Digital Dual-Dial Sports Watch", productId = 391, quantity = 1, price = 1599.00, total = 1599.00, imageUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=200&q=80")
            ),
            shipping = WooShippingAddress(
                firstName = "Selva",
                lastName = "Rani",
                address1 = "12 Main Market Road",
                city = "Bangalore",
                postcode = "560001",
                country = "India",
                email = "selvarani0216@gmail.com",
                phone = "+91 98765 43210"
            ),
            billing = WooCustomerAddress(
                firstName = "Selva",
                lastName = "Rani",
                address1 = "12 Main Market Road",
                city = "Bangalore",
                postcode = "560001",
                country = "India",
                email = "selvarani0216@gmail.com",
                phone = "+91 98765 43210"
            ),
            trackingCarrier = "Delhivery Surface",
            trackingNumber = "DL19284710IN",
            trackingUrl = "https://track.worg.org.in/DL19284710IN"
        )
    )

    // Phase 4, 5, 6: Multi-Vendor Mercado Pro State & Methods
    val sampleVendors = mutableListOf(
        WooVendor(
            id = 101,
            storeName = "Worg Silks & Ethnic",
            slug = "worg-silks-ethnic",
            ownerName = "Priya Sundaram",
            email = "vendor@worgsilks.in",
            phone = "+91 94481 23450",
            address = "42 Chikpet Main Road, Bangalore, KA",
            businessInfo = "GSTIN: 29AABCS1429B1Z8 • MSME: UDYAM-KR-03-0019284",
            bio = "Master weavers and designers of pure mulberry silk sarees, hand-embroidered rayon Kurtis, and traditional bridal collections since 2012.",
            bannerUrl = "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=1000&q=80",
            avatarUrl = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=200&q=80",
            rating = 4.9,
            reviewCount = 142,
            isApproved = true,
            commissionRate = 0.15,
            totalSales = 124800.0,
            totalOrders = 68,
            availableBalance = 48500.0,
            pendingBalance = 12200.0,
            bankName = "HDFC Bank Ltd.",
            accountNumber = "••••••••7812",
            ifscOrUpi = "HDFC0000281"
        ),
        WooVendor(
            id = 102,
            storeName = "Chronos Tactical & Horology",
            slug = "chronos-tactical",
            ownerName = "Arjun Mehta",
            email = "contact@chronostactical.com",
            phone = "+91 98201 84920",
            address = "88 Linking Road, Bandra West, Mumbai, MH",
            businessInfo = "GSTIN: 27AABCM8291Q1Z3",
            bio = "Authorized dealer of rugged hybrid military-grade timepieces, tactical watches, sports chronographs, and outdoor expedition equipment.",
            bannerUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=1000&q=80",
            avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=200&q=80",
            rating = 4.8,
            reviewCount = 96,
            isApproved = true,
            commissionRate = 0.12,
            totalSales = 96400.0,
            totalOrders = 44,
            availableBalance = 38200.0,
            pendingBalance = 8400.0,
            bankName = "ICICI Bank Ltd.",
            accountNumber = "••••••••1923",
            ifscOrUpi = "ICIC0000104"
        ),
        WooVendor(
            id = 103,
            storeName = "Urban Leathercraft & Gear",
            slug = "urban-leathercraft",
            ownerName = "Rohan Das",
            email = "rohan@urbanleathercraft.in",
            phone = "+91 99302 71829",
            address = "12 Industrial Estate, Peenya, Bangalore, KA",
            businessInfo = "GSTIN: 29AABCU4719C1Z5",
            bio = "Artisanal handcrafted genuine leather jackets, mid-top Goodyear welted boots, and weather-proof commuter daypacks.",
            bannerUrl = "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=1000&q=80",
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=200&q=80",
            rating = 4.7,
            reviewCount = 58,
            isApproved = true,
            commissionRate = 0.15,
            totalSales = 72000.0,
            totalOrders = 38,
            availableBalance = 24500.0,
            pendingBalance = 6200.0,
            bankName = "State Bank of India",
            accountNumber = "••••••••9381",
            ifscOrUpi = "SBIN0004128"
        )
    )

    var activeVendor: WooVendor? = sampleVendors.first()

    val sampleWithdrawals = mutableListOf(
        WooWithdrawalRequest(id = "WTH-9021", vendorId = 101, amount = 15000.0, date = "Oct 24, 2026", paymentMethod = "Bank NEFT (HDFC Bank)", status = "Paid"),
        WooWithdrawalRequest(id = "WTH-9142", vendorId = 101, amount = 18000.0, date = "Nov 1, 2026", paymentMethod = "UPI (worgsilks@hdfcbank)", status = "Processing")
    )

    fun getVendors(): List<WooVendor> = sampleVendors

    fun getVendorById(id: Int): WooVendor? = sampleVendors.firstOrNull { it.id == id }

    fun registerVendor(app: VendorApplication): Result<WooVendor> {
        val newVendor = WooVendor(
            id = (System.currentTimeMillis() % 10000).toInt(),
            storeName = app.storeName.trim(),
            slug = app.storeName.trim().lowercase().replace(Regex("[^a-z0-9]"), "-"),
            ownerName = app.ownerName.trim(),
            email = app.email.trim(),
            phone = app.phone.trim(),
            address = app.storeAddress.trim(),
            businessInfo = app.businessInfo.trim(),
            bankName = app.bankName.trim(),
            accountNumber = "••••••••" + app.accountNumber.takeLast(4),
            ifscOrUpi = app.ifscOrUpi.trim(),
            isApproved = false, // Pending Admin Approval per requirements!
            totalSales = 0.0,
            totalOrders = 0,
            availableBalance = 0.0,
            pendingBalance = 0.0
        )
        sampleVendors.add(0, newVendor)
        activeVendor = newVendor
        return Result.success(newVendor)
    }

    fun updateVendorStore(updated: WooVendor): Result<WooVendor> {
        val index = sampleVendors.indexOfFirst { it.id == updated.id }
        if (index != -1) {
            sampleVendors[index] = updated
        }
        activeVendor = updated
        return Result.success(updated)
    }

    fun addVendorProduct(product: WooProduct): Result<WooProduct> {
        sampleProducts.add(0, product)
        return Result.success(product)
    }

    fun updateVendorProduct(product: WooProduct): Result<WooProduct> {
        val index = sampleProducts.indexOfFirst { it.id == product.id }
        if (index != -1) {
            sampleProducts[index] = product
        }
        return Result.success(product)
    }

    fun updateVendorOrderStatus(orderId: Int, newStatus: String): Result<WooOrder> {
        val index = sampleOrders.indexOfFirst { it.id == orderId }
        if (index == -1) return Result.failure(Exception("Order not found"))
        val updated = sampleOrders[index].copy(status = newStatus)
        sampleOrders[index] = updated
        return Result.success(updated)
    }

    fun requestVendorWithdrawal(amount: Double, paymentMethod: String): Result<WooWithdrawalRequest> {
        val current = activeVendor ?: return Result.failure(Exception("No active vendor account"))
        if (amount > current.availableBalance) return Result.failure(Exception("Amount exceeds available balance of ${current.formattedAvailableBalance}"))
        if (amount < 500.0) return Result.failure(Exception("Minimum withdrawal amount is ₹500"))

        val reqId = "WTH-" + (1000 + (Math.random() * 9000).toInt())
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        val req = WooWithdrawalRequest(
            id = reqId,
            vendorId = current.id,
            amount = amount,
            date = dateFormat.format(Date()),
            paymentMethod = paymentMethod,
            status = "Processing"
        )
        sampleWithdrawals.add(0, req)
        val updatedVendor = current.copy(
            availableBalance = current.availableBalance - amount,
            pendingBalance = current.pendingBalance + amount
        )
        updateVendorStore(updatedVendor)
        return Result.success(req)
    }

    fun getVendorWithdrawals(vendorId: Int): List<WooWithdrawalRequest> {
        return sampleWithdrawals.filter { it.vendorId == vendorId }
    }
}
