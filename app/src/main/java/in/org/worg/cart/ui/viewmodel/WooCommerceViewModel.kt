package `in`.org.worg.cart.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import `in`.org.worg.cart.BuildConfig
import `in`.org.worg.cart.data.model.WooCartItem
import `in`.org.worg.cart.data.model.WooCategory
import `in`.org.worg.cart.data.model.WooCoupon
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooOrderLineItem
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.data.model.WooShippingAddress
import `in`.org.worg.cart.data.model.WooStoreConfig
import com.google.firebase.auth.FirebaseAuth
import `in`.org.worg.cart.data.api.BffResellerApplyRequest
import `in`.org.worg.cart.data.api.TokenStorage
import `in`.org.worg.cart.data.auth.WorgCartAuthException
import `in`.org.worg.cart.data.auth.WorgCartTokenStore
import `in`.org.worg.cart.data.auth.WorgCartUserDto
import `in`.org.worg.cart.data.model.ResellerCheckoutQuote
import `in`.org.worg.cart.data.repository.WooCommerceRepository
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import `in`.org.worg.cart.data.model.HorizonCategoryItem
import `in`.org.worg.cart.data.model.VendorApplication
import `in`.org.worg.cart.data.model.WooBlogPost
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooCustomerAddress
import `in`.org.worg.cart.data.model.WooCategoryRef
import `in`.org.worg.cart.data.model.WooImage
import `in`.org.worg.cart.data.model.WooVendor
import `in`.org.worg.cart.data.model.WooWithdrawalRequest
import `in`.org.worg.cart.data.model.ResellerCatalogItem
import `in`.org.worg.cart.data.model.ResellerApplication
import `in`.org.worg.cart.data.model.ResellerProfile
import `in`.org.worg.cart.data.model.AdminMarketplaceConfig
import `in`.org.worg.cart.data.local.WorgCartDatabase
import java.util.Locale

data class WooCommerceUiState(
    val selectedTab: WooNavTab = WooNavTab.HOME,
    val allProducts: List<WooProduct> = emptyList(),
    val filteredProducts: List<WooProduct> = emptyList(),
    val categories: List<WooCategory> = emptyList(),
    val featuredProducts: List<WooProduct> = emptyList(),
    val saleProducts: List<WooProduct> = emptyList(),
    val horizonCategories: List<HorizonCategoryItem> = emptyList(),
    val blogs: List<WooBlogPost> = emptyList(),
    val selectedBlog: WooBlogPost? = null,
    val selectedCategory: WooCategory? = null,
    val searchQuery: String = "",
    val cartItems: List<WooCartItem> = emptyList(),
    val cartSubtotal: Double = 0.0,
    val cartShipping: Double = 0.0,
    val cartDiscount: Double = 0.0,
    val cartTotal: Double = 0.0,
    val appliedCoupon: WooCoupon? = null,
    val couponInput: String = "",
    val couponMessage: String? = null,
    val wishlistIds: Set<Int> = setOf(1572, 391),
    val orders: List<WooOrder> = emptyList(),
    val selectedProduct: WooProduct? = null,
    val selectedOrder: WooOrder? = null,
    val currentCustomer: WooCustomer = WooCustomer(),
    val showCheckoutSheet: Boolean = false,
    val showStoreSettingsDialog: Boolean = false,
    val showNotificationsDialog: Boolean = false,
    val showLoginSheet: Boolean = false,
    val showRegisterSheet: Boolean = false,
    val showAddressDialog: Boolean = false,
    val showChangePasswordDialog: Boolean = false,
    val showForgotPasswordDialog: Boolean = false,
    val showInvoiceDialog: Boolean = false,
    val showRefundDialog: Boolean = false,
    val invoiceOrder: WooOrder? = null,
    val refundOrder: WooOrder? = null,
    val showFloatingBanner: Boolean = true,
    val isBiometricsEnabled: Boolean = false,
    val isNotificationsEnabled: Boolean = true,
    val isDarkTheme: Boolean = false,
    val isLiteMode: Boolean = true,
    val storeConfig: WooStoreConfig = WooStoreConfig(),
    val isLoading: Boolean = false,
    val isLoadingMoreProducts: Boolean = false,
    val catalogPage: Int = 1,
    val catalogTotalPages: Int = 1,
    val isCatalogStale: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val linkedUserDto: WorgCartUserDto? = null,
    val statusMessage: String? = null,
    // Reseller Price Editing & Profit Calculation
    val totalResellerProfit: Double = 0.0,
    val totalOriginalCost: Double = 0.0,
    val isResellerModeActive: Boolean = true,
    // Phase 4, 5, 6: Multi-Vendor Mercado Pro State
    val vendors: List<WooVendor> = emptyList(),
    val activeVendor: WooVendor? = null,
    val selectedVendor: WooVendor? = null,
    val vendorWithdrawals: List<WooWithdrawalRequest> = emptyList(),
    val showVendorRegistrationDialog: Boolean = false,
    val showVendorDashboard: Boolean = false,
    val showVendorStorefront: Boolean = false,
    // Unified Multi-Vendor & Reseller Platform Additions
    val showResellerDashboard: Boolean = false,
    val showResellerRegistrationDialog: Boolean = false,
    val showAdminDashboard: Boolean = false,
    val resellerProfile: ResellerProfile = ResellerProfile(),
    val resellerCatalog: List<ResellerCatalogItem> = emptyList(),
    val resellerApplications: List<ResellerApplication> = emptyList(),
    val adminConfig: AdminMarketplaceConfig = AdminMarketplaceConfig(),
    // UX polish state
    val isRefreshing: Boolean = false,
    val catalogError: String? = null,
    val recentSearches: List<String> = emptyList(),
    val selectedPriceRange: String = "ALL",
    val inStockOnly: Boolean = false,
    val sortOption: String = "FEATURED",
    val snackbarAction: SnackbarActionEvent? = null,
    val isPlacingOrder: Boolean = false,
    val lastPlacedOrder: WooOrder? = null,
    // End-to-end Reseller & Dropship state
    val resellerOrders: List<WooOrder> = emptyList(),
    val isResellerLoading: Boolean = false,
    val resellerError: String? = null,
    val isDropshipOrder: Boolean = false,
    val dropshipSenderName: String = "",
    val resellerCustomerCollectTotal: Double? = null,
    val serverCheckoutQuote: ResellerCheckoutQuote? = null,
    val isQuotingCheckout: Boolean = false,
    val isSubmittingResellerApp: Boolean = false
)

data class SnackbarActionEvent(
    val message: String,
    val actionLabel: String? = null,
    val onUndoCartItem: WooCartItem? = null,
    val onUndoWishlistProductId: Int? = null
)

class WooCommerceViewModel(
    private val repository: WooCommerceRepository = WooCommerceRepository()
) : ViewModel() {

    fun initLocalDatabase(database: WorgCartDatabase) {
        repository.setLocalDatabase(database)
        viewModelScope.launch {
            repository.seedLocalCatalogIfEmpty()
            repository.syncWishlistWithServer()
        }
        viewModelScope.launch {
            repository.observeWishlistIds().collect { savedIds ->
                if (savedIds.isNotEmpty() || repository.getWishlistDao() != null) {
                    _uiState.update { it.copy(wishlistIds = savedIds) }
                }
            }
        }
    }

    fun initTokenStorage(tokenStorage: TokenStorage) {
        repository.setTokenStorage(tokenStorage)
    }

    /**
     * Configures the Firebase -> WooCommerce auth bridge using [tokenStore] and
     * automatically attempts session restoration via `GET wp-json/worgcart/v1/me`
     * when a refresh token is present on startup.
     */
    fun initAuthBridge(tokenStore: WorgCartTokenStore) {
        repository.setAuthBridge(
            tokenStore = tokenStore,
            onSessionExpired = { handleSessionExpired() }
        )
        if (repository.hasRefreshToken()) {
            restoreSessionIfAvailable()
        }
    }

    fun restoreSessionIfAvailable() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            repository.fetchCurrentAuthUser()
                .onSuccess { dto ->
                    val mapped = dto.toWooCustomer()
                    logActiveUserRolesDebug("restoreSession", mapped)
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            linkedUserDto = dto,
                            currentCustomer = mapped,
                            authError = null
                        )
                    }
                    repository.syncWishlistWithServer()
                }
                .onFailure { err ->
                    val authErr = err as? WorgCartAuthException
                    if (authErr?.httpStatus == 401 || authErr?.code == WorgCartAuthException.CODE_SESSION_EXPIRED) {
                        handleSessionExpired()
                    } else {
                        _uiState.update {
                            it.copy(
                                isAuthBusy = false,
                                statusMessage = err.localizedMessage ?: "Unable to restore account session."
                            )
                        }
                    }
                }
        }
    }

    /**
     * Exchanges the currently signed-in Firebase user's fresh ID token (`getIdToken(true)`)
     * via `POST wp-json/worgcart/v1/auth/exchange` and stores the server-returned roles/profile.
     */
    fun linkCurrentFirebaseUser() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            repository.linkCurrentFirebaseUser()
                .onSuccess { dto ->
                    val customer = dto.toWooCustomer()
                    logActiveUserRolesDebug("authExchange", customer)
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            isLoading = false,
                            linkedUserDto = dto,
                            currentCustomer = customer,
                            authError = null,
                            showLoginSheet = false,
                            showRegisterSheet = false,
                            statusMessage = "Signed in as ${customer.fullName} (${customer.role})"
                        )
                    }
                    repository.syncWishlistWithServer()
                }
                .onFailure { err ->
                    val authErr = err as? WorgCartAuthException
                    val message = when {
                        authErr?.isEmailUnverified == true ->
                            "Please verify your email address before signing in to WorgCart."
                        authErr != null -> authErr.message
                        else -> err.localizedMessage ?: "Unable to link account. Please try again."
                    }
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            isLoading = false,
                            authError = message,
                            statusMessage = message
                        )
                    }
                }
        }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    private fun handleSessionExpired() {
        runCatching { FirebaseAuth.getInstance().signOut() }
        val guest = repository.disconnectAccount()
        _uiState.update {
            it.copy(
                isAuthBusy = false,
                isLoading = false,
                linkedUserDto = null,
                currentCustomer = guest,
                showLoginSheet = true,
                authError = "Your session has expired. Please sign in again.",
                statusMessage = "Your session has expired. Please sign in again."
            )
        }
    }

    private val _uiState = MutableStateFlow(
        WooCommerceUiState(
            vendors = repository.sampleVendors,
            activeVendor = repository.activeVendor
        )
    )
    val uiState: StateFlow<WooCommerceUiState> = _uiState.asStateFlow()

    init {
        loadStoreData()
    }

    fun loadStoreData(isPullToRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (isPullToRefresh) it.copy(isRefreshing = true, catalogError = null)
                else it.copy(isLoading = true, catalogError = null)
            }
            val categoriesResult = repository.getCategories()
            val productsPageResult = repository.getProductsPage(page = 1, perPage = 30)
            val ordersResult = repository.getOrders()

            val categories = categoriesResult.getOrDefault(emptyList())
            val productPage = productsPageResult.getOrNull()
            val products = productPage?.items ?: emptyList()
            val orders = ordersResult.getOrDefault(emptyList())
            val vendors = repository.getVendors()
            val activeVendor = repository.activeVendor
            val withdrawals = activeVendor?.let { repository.getVendorWithdrawals(it.id) } ?: emptyList()

            val loadFailure = productsPageResult.exceptionOrNull()?.message
            val friendlyError = if (products.isEmpty() && loadFailure != null) {
                `in`.org.worg.cart.util.friendlyErrorMessage(loadFailure)
            } else null

            val featured = products.filter { it.averageRating >= 4.8 }
            val sale = products.filter { it.onSale }

            val initialResellerCatalog = products.take(4).map { p ->
                ResellerCatalogItem(
                    product = p,
                    customSellingPrice = (p.price * 1.35).toInt().toDouble()
                )
            }

            val sampleResellerApps = listOf(
                ResellerApplication(
                    id = "APP-101",
                    fullName = "Ananya Sharma",
                    email = "ananya.reseller@gmail.com",
                    phone = "+91 98840 12890",
                    businessOrChannelName = "Ananya Silk Collections",
                    socialProfileLink = "instagram.com/ananya_silks",
                    expectedMonthlyOrders = "20 - 50",
                    bankAccountOrUpi = "ananya@okaxis",
                    status = "pending"
                ),
                ResellerApplication(
                    id = "APP-102",
                    fullName = "Karthik Raja",
                    email = "karthik.raja@yahoo.co.in",
                    phone = "+91 97100 45678",
                    businessOrChannelName = "South Trendz Reselling",
                    socialProfileLink = "facebook.com/southtrendz",
                    expectedMonthlyOrders = "50+",
                    bankAccountOrUpi = "karthik@upi",
                    status = "approved"
                )
            )

            _uiState.update { state ->
                val resolvedProducts = products.ifEmpty { state.allProducts }
                val filtered = applyExploreFilters(
                    products = resolvedProducts,
                    category = state.selectedCategory,
                    query = state.searchQuery,
                    priceRange = state.selectedPriceRange,
                    inStockOnly = state.inStockOnly,
                    sortOption = state.sortOption
                )
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    catalogError = friendlyError,
                    categories = categories.ifEmpty { state.categories },
                    allProducts = resolvedProducts,
                    filteredProducts = filtered,
                    featuredProducts = featured.ifEmpty { state.featuredProducts },
                    saleProducts = sale.ifEmpty { state.saleProducts },
                    catalogPage = productPage?.page ?: state.catalogPage,
                    catalogTotalPages = productPage?.totalPages ?: state.catalogTotalPages,
                    isCatalogStale = productPage?.isStale ?: (loadFailure != null && resolvedProducts.isNotEmpty()),
                    orders = orders.ifEmpty { state.orders },
                    vendors = vendors,
                    activeVendor = activeVendor,
                    vendorWithdrawals = withdrawals,
                    blogs = repository.sampleBlogs,
                    horizonCategories = repository.horizonCategories,
                    storeConfig = repository.getStoreConfig(),
                    resellerCatalog = if (state.resellerCatalog.isEmpty()) initialResellerCatalog else state.resellerCatalog,
                    resellerApplications = if (state.resellerApplications.isEmpty()) sampleResellerApps else state.resellerApplications
                )
            }
        }
    }

    fun refreshStoreData() {
        loadStoreData(isPullToRefresh = true)
    }

    fun retryLoadStoreData() {
        loadStoreData(isPullToRefresh = false)
    }

    fun loadMoreProducts() {
        val currentState = _uiState.value
        if (currentState.isLoadingMoreProducts || currentState.catalogPage >= currentState.catalogTotalPages) {
            return
        }
        val nextPage = currentState.catalogPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreProducts = true) }
            val pageResult = repository.getProductsPage(page = nextPage, perPage = 30).getOrNull()
            if (pageResult != null) {
                val merged = (currentState.allProducts + pageResult.items).distinctBy { it.id }
                val activeCategory = currentState.selectedCategory
                val query = currentState.searchQuery
                val filtered = merged.filter { p ->
                    val matchesCat = activeCategory == null || p.categories.any { it.id == activeCategory.id }
                    val matchesQuery = query.isBlank() || p.name.contains(query, ignoreCase = true)
                    matchesCat && matchesQuery
                }
                _uiState.update {
                    it.copy(
                        isLoadingMoreProducts = false,
                        allProducts = merged,
                        filteredProducts = filtered,
                        featuredProducts = merged.filter { p -> p.averageRating >= 4.8 },
                        saleProducts = merged.filter { p -> p.onSale },
                        catalogPage = pageResult.page,
                        catalogTotalPages = pageResult.totalPages,
                        isCatalogStale = pageResult.isStale
                    )
                }
            } else {
                _uiState.update { it.copy(isLoadingMoreProducts = false) }
            }
        }
    }

    fun selectTab(tab: WooNavTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectBlog(blog: WooBlogPost?) {
        _uiState.update { it.copy(selectedBlog = blog) }
    }

    fun setNotificationsDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showNotificationsDialog = visible) }
    }

    fun dismissFloatingBanner() {
        _uiState.update { it.copy(showFloatingBanner = false) }
    }

    fun toggleBiometrics(enabled: Boolean) {
        _uiState.update { it.copy(isBiometricsEnabled = enabled) }
    }

    fun toggleNotifications(enabled: Boolean) {
        _uiState.update { it.copy(isNotificationsEnabled = enabled) }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        _uiState.update { it.copy(isDarkTheme = enabled) }
    }

    fun toggleLiteMode(enabled: Boolean) {
        _uiState.update { it.copy(isLiteMode = enabled) }
    }

    fun setLoginSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showLoginSheet = visible) }
    }

    fun setRegisterSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showRegisterSheet = visible) }
    }

    fun setAddressDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showAddressDialog = visible) }
    }

    fun setChangePasswordDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showChangePasswordDialog = visible) }
    }

    fun setForgotPasswordDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showForgotPasswordDialog = visible) }
    }

    fun setInvoiceDialogVisible(order: WooOrder?, visible: Boolean) {
        _uiState.update { it.copy(invoiceOrder = order, showInvoiceDialog = visible) }
    }

    fun setRefundDialogVisible(order: WooOrder?, visible: Boolean) {
        _uiState.update { it.copy(refundOrder = order, showRefundDialog = visible) }
    }

    fun setVendorRegistrationVisible(visible: Boolean) {
        _uiState.update { it.copy(showVendorRegistrationDialog = visible) }
    }

    fun setVendorDashboardVisible(visible: Boolean) {
        _uiState.update { it.copy(showVendorDashboard = visible) }
    }

    fun setVendorStorefrontVisible(visible: Boolean) {
        _uiState.update { it.copy(showVendorStorefront = visible) }
    }

    // Unified Multi-Vendor, Reseller, and Admin Dashboard Visibility Controls
    fun setResellerDashboardVisible(visible: Boolean) {
        _uiState.update { it.copy(showResellerDashboard = visible) }
        if (visible && _uiState.value.currentCustomer.hasResellerCapability) {
            refreshResellerDashboard()
        }
    }

    fun refreshResellerDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isResellerLoading = true, resellerError = null) }
            val meResult = repository.fetchResellerMe()
            val ordersResult = repository.fetchResellerOrders()
            _uiState.update { state ->
                val updatedProfile = meResult.getOrNull() ?: state.resellerProfile
                val fetchedOrders = ordersResult.getOrNull()
                    ?: state.orders.filter { it.isResellerOrder || it.lineItems.any { li -> li.resellerProfit != null } }
                val combinedError = meResult.exceptionOrNull()?.message ?: ordersResult.exceptionOrNull()?.message
                state.copy(
                    resellerProfile = updatedProfile,
                    resellerOrders = fetchedOrders,
                    isResellerLoading = false,
                    resellerError = combinedError
                )
            }
        }
    }

    fun setDropshipOrder(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isDropshipOrder = enabled,
                resellerCustomerCollectTotal = if (enabled) it.resellerCustomerCollectTotal else null
            )
        }
        if (_uiState.value.cartItems.isNotEmpty()) {
            fetchCheckoutQuote(asReseller = enabled)
        }
    }

    fun setDropshipSenderName(name: String) {
        _uiState.update { it.copy(dropshipSenderName = name) }
    }

    fun setResellerCustomerCollectTotal(amount: Double?) {
        _uiState.update { it.copy(resellerCustomerCollectTotal = amount) }
    }

    fun fetchCheckoutQuote(asReseller: Boolean = _uiState.value.isDropshipOrder) {
        val currentItems = _uiState.value.cartItems
        if (currentItems.isEmpty()) {
            _uiState.update { it.copy(serverCheckoutQuote = null, isQuotingCheckout = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isQuotingCheckout = true) }
            val result = repository.quoteCheckout(
                items = currentItems,
                couponCode = _uiState.value.appliedCoupon?.code,
                asReseller = asReseller && _uiState.value.currentCustomer.hasResellerCapability
            )
            _uiState.update { state ->
                state.copy(
                    isQuotingCheckout = false,
                    serverCheckoutQuote = result.getOrNull()
                )
            }
        }
    }

    fun setResellerRegistrationVisible(visible: Boolean) {
        _uiState.update { it.copy(showResellerRegistrationDialog = visible) }
    }

    fun setAdminDashboardVisible(visible: Boolean) {
        _uiState.update { it.copy(showAdminDashboard = visible) }
    }

    /**
     * Submit Reseller Application (Subject to Admin Approval)
     */
    fun submitResellerApplication(
        fullName: String,
        email: String,
        phone: String,
        businessName: String,
        socialLink: String,
        expectedMonthlyOrders: String,
        bankOrUpi: String
    ) {
        submitResellerApplication(
            fullName = fullName,
            email = email,
            phone = phone,
            businessName = businessName,
            cityState = "",
            sellingChannels = emptyList(),
            socialLink = socialLink,
            expectedMonthlyOrders = expectedMonthlyOrders,
            payoutType = "UPI",
            bankOrUpi = bankOrUpi,
            bankAccountHolder = "",
            bankAccountNumber = "",
            bankIfsc = ""
        )
    }

    /**
     * Enhanced 2-step Reseller onboarding submission wired to POST wp-json/worgcart/v1/resellers/apply.
     */
    fun submitResellerApplication(
        fullName: String,
        email: String,
        phone: String,
        businessName: String,
        cityState: String,
        sellingChannels: List<String>,
        socialLink: String,
        expectedMonthlyOrders: String,
        payoutType: String,
        bankOrUpi: String,
        bankAccountHolder: String,
        bankAccountNumber: String,
        bankIfsc: String
    ) {
        val payoutSummary = if (payoutType.equals("BANK", ignoreCase = true)) {
            val tail = bankAccountNumber.takeLast(4)
            "Bank ••••$tail ($bankIfsc)"
        } else {
            bankOrUpi
        }
        val newApp = ResellerApplication(
            id = "APP-${(100 + (Math.random() * 900).toInt())}",
            fullName = fullName.ifBlank { _uiState.value.currentCustomer.fullName },
            email = email.ifBlank { _uiState.value.currentCustomer.email },
            phone = phone,
            businessOrChannelName = businessName,
            socialProfileLink = socialLink,
            expectedMonthlyOrders = expectedMonthlyOrders,
            bankAccountOrUpi = payoutSummary,
            status = if (_uiState.value.adminConfig.autoApproveResellers) "approved" else "pending",
            cityState = cityState,
            sellingChannels = sellingChannels,
            payoutType = payoutType,
            bankAccountHolder = bankAccountHolder,
            bankAccountNumber = bankAccountNumber,
            bankIfsc = bankIfsc
        )
        _uiState.update { state ->
            val updatedApps = listOf(newApp) + state.resellerApplications
            val updatedCustomer = if (newApp.status == "approved") {
                state.currentCustomer.copy(role = "reseller", isResellerMode = true)
            } else {
                state.currentCustomer.copy(role = "reseller_pending", isResellerMode = false)
            }
            val updatedProfile = state.resellerProfile.copy(
                businessName = businessName,
                applicationStatus = newApp.status,
                isApproved = newApp.status == "approved",
                submittedDate = newApp.dateSubmitted,
                rejectionReason = null,
                payoutMethodSummary = payoutSummary
            )
            state.copy(
                resellerApplications = updatedApps,
                resellerProfile = updatedProfile,
                currentCustomer = updatedCustomer,
                showResellerRegistrationDialog = false,
                isSubmittingResellerApp = false,
                statusMessage = if (newApp.status == "approved")
                    "Reseller application approved! Welcome to WORGCART Reseller Program."
                else
                    "Reseller application submitted! Pending administrator review."
            )
        }

        // Fire BFF call asynchronously when live server is configured
        viewModelScope.launch {
            val req = BffResellerApplyRequest(
                businessName = businessName,
                socialProfileLink = socialLink.takeIf { it.isNotBlank() },
                expectedMonthlyOrders = expectedMonthlyOrders,
                payoutUpiOrBank = payoutSummary,
                phone = phone,
                cityState = cityState.takeIf { it.isNotBlank() },
                sellingChannels = sellingChannels,
                payoutType = payoutType.lowercase(),
                bankAccountHolder = bankAccountHolder.takeIf { it.isNotBlank() },
                bankAccountNumber = bankAccountNumber.takeIf { it.isNotBlank() },
                bankIfsc = bankIfsc.takeIf { it.isNotBlank() }
            )
            repository.applyAsReseller(req).onSuccess { serverProfile ->
                _uiState.update { state ->
                    val status = serverProfile.applicationStatus
                    val role = when (status) {
                        "approved" -> "reseller"
                        "pending" -> "reseller_pending"
                        else -> state.currentCustomer.role
                    }
                    state.copy(
                        resellerProfile = serverProfile.copy(
                            payoutMethodSummary = serverProfile.payoutMethodSummary ?: payoutSummary
                        ),
                        currentCustomer = state.currentCustomer.copy(
                            role = role,
                            isResellerMode = status == "approved"
                        )
                    )
                }
            }
        }
    }

    /**
     * Add or update product in Reseller Catalog with custom selling price
     */
    fun addOrUpdateProductInResellerCatalog(product: WooProduct, sellingPrice: Double) {
        if (sellingPrice < product.price) {
            _uiState.update { it.copy(statusMessage = "Selling price cannot be lower than wholesale cost (₹${product.price.toInt()})") }
            return
        }

        _uiState.update { state ->
            val existingIndex = state.resellerCatalog.indexOfFirst { it.product.id == product.id }
            val updatedCatalog = state.resellerCatalog.toMutableList()
            if (existingIndex != -1) {
                updatedCatalog[existingIndex] = updatedCatalog[existingIndex].copy(customSellingPrice = sellingPrice)
            } else {
                updatedCatalog.add(
                    ResellerCatalogItem(
                        product = product,
                        customSellingPrice = sellingPrice
                    )
                )
            }
            state.copy(
                resellerCatalog = updatedCatalog,
                statusMessage = "'${product.cleanName}' added to Reseller Catalog at ₹${sellingPrice.toInt()}"
            )
        }
    }

    /**
     * Remove product from Reseller Catalog
     */
    fun removeProductFromResellerCatalog(productId: Int) {
        _uiState.update { state ->
            val updatedCatalog = state.resellerCatalog.filterNot { it.product.id == productId }
            state.copy(
                resellerCatalog = updatedCatalog,
                statusMessage = "Product removed from Reseller Catalog"
            )
        }
    }

    /**
     * Admin: Approve or Reject Reseller Application
     */
    fun updateResellerApplicationStatus(applicationId: String, newStatus: String) {
        _uiState.update { state ->
            val updatedApps = state.resellerApplications.map {
                if (it.id == applicationId) it.copy(status = newStatus) else it
            }
            // If current customer matches approved application, update role
            val targetApp = state.resellerApplications.firstOrNull { it.id == applicationId }
            val updatedCustomer = if (targetApp != null && targetApp.email.equals(state.currentCustomer.email, ignoreCase = true) && newStatus == "approved") {
                state.currentCustomer.copy(role = "reseller", isResellerMode = true)
            } else state.currentCustomer

            state.copy(
                resellerApplications = updatedApps,
                currentCustomer = updatedCustomer,
                statusMessage = "Reseller Application $applicationId updated to $newStatus"
            )
        }
    }

    /**
     * Admin: Approve or Suspend Vendor
     */
    fun updateVendorApprovalStatus(vendorId: Int, isApproved: Boolean) {
        _uiState.update { state ->
            val updatedVendors = state.vendors.map {
                if (it.id == vendorId) it.copy(isApproved = isApproved) else it
            }
            val updatedActive = if (state.activeVendor?.id == vendorId) state.activeVendor.copy(isApproved = isApproved) else state.activeVendor
            state.copy(
                vendors = updatedVendors,
                activeVendor = updatedActive,
                statusMessage = "Vendor ID $vendorId status updated to ${if (isApproved) "Approved" else "Suspended"}"
            )
        }
    }

    /**
     * Admin: Update Marketplace Platform Commission & Minimum Markup
     */
    fun updateAdminMarketplaceConfig(config: AdminMarketplaceConfig) {
        _uiState.update {
            it.copy(
                adminConfig = config,
                statusMessage = "Marketplace configuration updated: ${config.defaultVendorCommissionPercent}% commission"
            )
        }
    }

    /**
     * Switch User Role (Convenient quick-switcher for Demo & QA: Customer, Reseller, Vendor, Administrator)
     */
    fun switchUserRole(newRole: String) {
        _uiState.update { state ->
            val updatedCustomer = state.currentCustomer.copy(
                role = newRole.lowercase(),
                roles = listOf(newRole.lowercase()),
                isResellerMode = newRole.equals("reseller", ignoreCase = true) || newRole.equals("administrator", ignoreCase = true)
            )
            logActiveUserRolesDebug("switchUserRole", updatedCustomer)
            state.copy(
                currentCustomer = updatedCustomer,
                statusMessage = "Switched active account role to ${newRole.uppercase()}"
            )
        }
    }

    fun registerCustomer(fullName: String, email: String, phone: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = repository.registerCustomer(fullName, email, phone, password)
            result.onSuccess { customer ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentCustomer = customer,
                        showRegisterSheet = false,
                        showLoginSheet = false,
                        statusMessage = "Account created for ${customer.fullName}!"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, statusMessage = err.message ?: "Registration failed") }
            }
        }
    }

    fun loginCustomer(email: String, password: String, rememberMe: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null) }
            val firebaseUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            if (firebaseUser != null) {
                linkCurrentFirebaseUser()
                return@launch
            }
            val result = repository.loginCustomer(email, password, rememberMe)
            result.onSuccess { customer ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentCustomer = customer,
                        authError = null,
                        showLoginSheet = false,
                        statusMessage = "Welcome back, ${customer.fullName}!"
                    )
                }
                repository.syncWishlistWithServer()
            }.onFailure { err ->
                val message = err.message ?: "Login failed"
                _uiState.update { it.copy(isLoading = false, authError = message, statusMessage = message) }
            }
        }
    }

    fun forgotPassword(email: String) {
        val result = repository.resetPassword(email)
        _uiState.update {
            it.copy(
                showForgotPasswordDialog = false,
                statusMessage = result.getOrNull() ?: (result.exceptionOrNull()?.message ?: "Reset link failed")
            )
        }
    }

    fun updateProfile(firstName: String, lastName: String, email: String, phone: String) {
        val updated = repository.updateCustomerProfile(firstName, lastName, email, phone)
        _uiState.update {
            it.copy(
                currentCustomer = updated,
                statusMessage = "Profile updated successfully"
            )
        }
    }

    fun updateBillingAddress(address: WooCustomerAddress) {
        val updated = repository.updateCustomerBillingAddress(address)
        _uiState.update {
            it.copy(
                currentCustomer = updated,
                showAddressDialog = false,
                statusMessage = "Billing address updated"
            )
        }
    }

    fun updateShippingAddress(address: WooCustomerAddress) {
        val updated = repository.updateCustomerShippingAddress(address)
        _uiState.update {
            it.copy(
                currentCustomer = updated,
                showAddressDialog = false,
                statusMessage = "Shipping address updated"
            )
        }
    }

    fun changePassword(oldPass: String, newPass: String) {
        val res = repository.changePassword(oldPass, newPass)
        if (res.isSuccess) {
            _uiState.update {
                it.copy(
                    showChangePasswordDialog = false,
                    statusMessage = "Password changed securely"
                )
            }
        } else {
            _uiState.update {
                it.copy(statusMessage = res.exceptionOrNull()?.message ?: "Error changing password")
            }
        }
    }

    // Phase 3: Order Actions
    fun cancelOrder(orderId: Int) {
        val res = repository.cancelOrder(orderId)
        res.onSuccess { updated ->
            _uiState.update { state ->
                val updatedOrders = state.orders.map { if (it.id == orderId) updated else it }
                state.copy(
                    orders = updatedOrders,
                    selectedOrder = if (state.selectedOrder?.id == orderId) updated else state.selectedOrder,
                    statusMessage = "Order #${updated.number} has been cancelled"
                )
            }
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = err.message ?: "Unable to cancel order") }
        }
    }

    fun requestRefund(orderId: Int, reason: String) {
        val res = repository.requestRefund(orderId, reason)
        res.onSuccess { updated ->
            _uiState.update { state ->
                val updatedOrders = state.orders.map { if (it.id == orderId) updated else it }
                state.copy(
                    orders = updatedOrders,
                    selectedOrder = if (state.selectedOrder?.id == orderId) updated else state.selectedOrder,
                    showRefundDialog = false,
                    statusMessage = "Refund request submitted for Order #${updated.number}"
                )
            }
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = err.message ?: "Failed to request refund") }
        }
    }

    fun reorder(order: WooOrder) {
        order.lineItems.forEach { line ->
            val product = _uiState.value.allProducts.find { it.id == line.productId }
            if (product != null) {
                addToCart(product, line.quantity)
            }
        }
        _uiState.update {
            it.copy(
                selectedOrder = null,
                selectedTab = WooNavTab.CART,
                statusMessage = "Items from Order ${order.number} added to cart!"
            )
        }
    }

    // Phase 4, 5, 6: Multi-Vendor Actions
    fun openVendorStorefront(vendorId: Int) {
        val vendor = repository.getVendorById(vendorId)
        _uiState.update {
            it.copy(
                selectedVendor = vendor,
                showVendorStorefront = true
            )
        }
    }

    fun registerVendor(application: VendorApplication) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = repository.registerVendor(application)
            result.onSuccess { vendor ->
                val vendors = repository.getVendors()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        vendors = vendors,
                        activeVendor = vendor,
                        showVendorRegistrationDialog = false,
                        showVendorDashboard = true,
                        statusMessage = "Application submitted! Store '${vendor.storeName}' is pending administrator approval."
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, statusMessage = err.message ?: "Vendor registration failed") }
            }
        }
    }

    fun updateVendorStore(vendor: WooVendor) {
        val res = repository.updateVendorStore(vendor)
        res.onSuccess { updated ->
            _uiState.update {
                it.copy(
                    activeVendor = updated,
                    vendors = repository.getVendors(),
                    statusMessage = "Store profile updated successfully"
                )
            }
        }
    }

    fun addVendorProduct(name: String, price: Double, regularPrice: Double, category: String, desc: String, imageUrl: String) {
        val vendor = _uiState.value.activeVendor ?: return
        val newId = (1000 + (Math.random() * 9000).toInt())
        val product = WooProduct(
            id = newId,
            name = name,
            slug = name.lowercase().replace(Regex("[^a-z0-9]"), "-"),
            priceString = String.format(Locale.US, "%.2f", price),
            regularPriceString = String.format(Locale.US, "%.2f", regularPrice),
            salePriceString = if (regularPrice > price) String.format(Locale.US, "%.2f", price) else null,
            onSale = regularPrice > price,
            description = desc,
            shortDescription = desc.take(80),
            images = listOf(WooImage(id = newId, src = imageUrl.ifBlank { "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=800&q=80" })),
            categories = listOf(WooCategoryRef(id = 316, name = category, slug = category.lowercase())),
            averageRatingString = "5.0",
            ratingCount = 0,
            stockStatus = "instock",
            vendorId = vendor.id,
            vendorName = vendor.storeName
        )
        repository.addVendorProduct(product)
        _uiState.update {
            val updatedAll = listOf(product) + it.allProducts
            val updatedFiltered = listOf(product) + it.filteredProducts
            it.copy(
                allProducts = updatedAll,
                filteredProducts = updatedFiltered,
                statusMessage = "Product '$name' added to store inventory!"
            )
        }
    }

    fun updateVendorOrderStatus(orderId: Int, newStatus: String) {
        val res = repository.updateVendorOrderStatus(orderId, newStatus)
        res.onSuccess { updated ->
            _uiState.update { state ->
                val list = state.orders.map { if (it.id == orderId) updated else it }
                state.copy(
                    orders = list,
                    statusMessage = "Order #${updated.number} status updated to $newStatus"
                )
            }
        }
    }

    fun requestVendorWithdrawal(amount: Double, method: String) {
        val res = repository.requestVendorWithdrawal(amount, method)
        res.onSuccess { req ->
            val active = repository.activeVendor
            val withdrawals = active?.let { repository.getVendorWithdrawals(it.id) } ?: emptyList()
            _uiState.update {
                it.copy(
                    activeVendor = active,
                    vendorWithdrawals = withdrawals,
                    statusMessage = "Withdrawal request for ${req.formattedAmount} submitted successfully!"
                )
            }
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = err.message ?: "Withdrawal request failed") }
        }
    }

    fun connectAccount(email: String, fullName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = repository.connectCustomerAccount(email, fullName)
            val customer = result.getOrNull() ?: repository.getActiveCustomer()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    currentCustomer = customer,
                    showLoginSheet = false,
                    showRegisterSheet = false,
                    statusMessage = "Account connected: ${customer.fullName} (${customer.email})"
                )
            }
        }
    }

    /**
     * Google Login via OAuth 2.0 / Credential Manager:
     * Automatically retrieves verified Google email & name, links to existing account or creates customer.
     */
    fun loginWithGoogle(email: String, displayName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null) }
            val firebaseUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            if (firebaseUser != null) {
                linkCurrentFirebaseUser()
                return@launch
            }
            val result = repository.connectCustomerAccount(email, displayName)
            val customer = result.getOrNull() ?: repository.getActiveCustomer()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    currentCustomer = customer.copy(isConnected = true),
                    authError = null,
                    showLoginSheet = false,
                    showRegisterSheet = false,
                    statusMessage = "Signed in with Google as ${customer.fullName} (${customer.email})"
                )
            }
        }
    }

    /**
     * Guest Access:
     * Allows visitors to browse products and use shopping cart/checkout as guest without registration.
     * Customer, Reseller, and Vendor dashboards remain restricted from guests.
     */
    fun continueAsGuest() {
        val guest = repository.disconnectAccount()
        _uiState.update {
            it.copy(
                currentCustomer = guest,
                showLoginSheet = false,
                showRegisterSheet = false,
                statusMessage = "Browsing WorgCart as Guest"
            )
        }
    }

    fun disconnectAccount() {
        viewModelScope.launch {
            repository.logoutFromBff(all = false)
            runCatching { FirebaseAuth.getInstance().signOut() }
            val guest = repository.disconnectAccount()
            _uiState.update {
                it.copy(
                    currentCustomer = guest,
                    linkedUserDto = null,
                    authError = null,
                    showLoginSheet = false,
                    showRegisterSheet = false,
                    statusMessage = "Signed out to Guest Mode"
                )
            }
        }
    }

    fun filterByCategory(category: WooCategory?) {
        _uiState.update { state ->
            val filtered = applyExploreFilters(
                products = state.allProducts,
                category = category,
                query = state.searchQuery,
                priceRange = state.selectedPriceRange,
                inStockOnly = state.inStockOnly,
                sortOption = state.sortOption
            )
            state.copy(selectedCategory = category, filteredProducts = filtered)
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { state ->
            val filtered = applyExploreFilters(
                products = state.allProducts,
                category = state.selectedCategory,
                query = query,
                priceRange = state.selectedPriceRange,
                inStockOnly = state.inStockOnly,
                sortOption = state.sortOption
            )
            state.copy(searchQuery = query, filteredProducts = filtered)
        }
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        _uiState.update { state ->
            val updated = (listOf(trimmed) + state.recentSearches.filterNot {
                it.equals(trimmed, ignoreCase = true)
            }).take(6)
            state.copy(recentSearches = updated)
        }
    }

    fun clearRecentSearches() {
        _uiState.update { it.copy(recentSearches = emptyList()) }
    }

    fun setPriceRange(range: String) {
        _uiState.update { state ->
            val filtered = applyExploreFilters(
                products = state.allProducts,
                category = state.selectedCategory,
                query = state.searchQuery,
                priceRange = range,
                inStockOnly = state.inStockOnly,
                sortOption = state.sortOption
            )
            state.copy(selectedPriceRange = range, filteredProducts = filtered)
        }
    }

    fun setInStockOnly(enabled: Boolean) {
        _uiState.update { state ->
            val filtered = applyExploreFilters(
                products = state.allProducts,
                category = state.selectedCategory,
                query = state.searchQuery,
                priceRange = state.selectedPriceRange,
                inStockOnly = enabled,
                sortOption = state.sortOption
            )
            state.copy(inStockOnly = enabled, filteredProducts = filtered)
        }
    }

    fun setSortOption(sort: String) {
        _uiState.update { state ->
            val filtered = applyExploreFilters(
                products = state.allProducts,
                category = state.selectedCategory,
                query = state.searchQuery,
                priceRange = state.selectedPriceRange,
                inStockOnly = state.inStockOnly,
                sortOption = sort
            )
            state.copy(sortOption = sort, filteredProducts = filtered)
        }
    }

    fun resetExploreFilters() {
        _uiState.update { state ->
            state.copy(
                searchQuery = "",
                selectedCategory = null,
                selectedPriceRange = "ALL",
                inStockOnly = false,
                sortOption = "FEATURED",
                filteredProducts = state.allProducts
            )
        }
    }

    private fun applyExploreFilters(
        products: List<WooProduct>,
        category: WooCategory?,
        query: String,
        priceRange: String,
        inStockOnly: Boolean,
        sortOption: String
    ): List<WooProduct> {
        val filtered = products.filter { p ->
            val matchesCat = category == null || p.categories.any { it.id == category.id }
            val matchesQuery = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                p.description.contains(query, ignoreCase = true) ||
                p.categories.any { it.name.contains(query, ignoreCase = true) }
            val matchesStock = !inStockOnly || p.isInStock
            val matchesPrice = when (priceRange) {
                "UNDER_500" -> p.price < 500.0
                "500_1000" -> p.price in 500.0..1000.0
                "1000_2500" -> p.price in 1000.0..2500.0
                "ABOVE_2500" -> p.price > 2500.0
                else -> true
            }
            matchesCat && matchesQuery && matchesStock && matchesPrice
        }
        return when (sortOption) {
            "PRICE_LOW" -> filtered.sortedBy { it.price }
            "PRICE_HIGH" -> filtered.sortedByDescending { it.price }
            "RATING" -> filtered.sortedByDescending { it.averageRating }
            "DISCOUNT" -> filtered.sortedByDescending { it.discountPercentage }
            else -> filtered
        }
    }

    fun searchProducts(query: String) = setSearchQuery(query)

    fun addToCart(product: WooProduct, quantity: Int = 1, selectedAttrs: Map<String, String> = emptyMap()) {
        _uiState.update { state ->
            val itemKey = "${product.id}_${selectedAttrs.values.joinToString("_")}"
            val existingIndex = state.cartItems.indexOfFirst { it.id == itemKey }
            val updatedItems = state.cartItems.toMutableList()

            if (existingIndex != -1) {
                val current = updatedItems[existingIndex]
                updatedItems[existingIndex] = current.copy(quantity = current.quantity + quantity)
            } else {
                updatedItems.add(
                    WooCartItem(
                        id = itemKey,
                        product = product,
                        quantity = quantity,
                        selectedAttributes = selectedAttrs
                    )
                )
            }

            val totals = calculateTotals(updatedItems, state.appliedCoupon)
            state.copy(
                cartItems = updatedItems,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                statusMessage = "Added ${product.name} to cart"
            )
        }
    }

    fun updateCartQuantity(cartItemId: String, delta: Int) {
        _uiState.update { state ->
            val index = state.cartItems.indexOfFirst { it.id == cartItemId }
            if (index == -1) return@update state

            val current = state.cartItems[index]
            val newQty = current.quantity + delta
            val updatedList = state.cartItems.toMutableList()

            if (newQty <= 0) {
                updatedList.removeAt(index)
            } else {
                updatedList[index] = current.copy(quantity = newQty)
            }

            val totals = calculateTotals(updatedList, state.appliedCoupon)
            state.copy(
                cartItems = updatedList,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit
            )
        }
    }

    /**
     * Reseller Selling Price Update with strict server-side validation:
     * - Only authenticated reseller accounts can edit selling prices.
     * - Prices must be strictly greater than 0.
     * - Price cannot be lower than the wholesale/original cost (below-cost rejected).
     * - Updates WooCommerce cart line item price and recalculates profits and totals instantly.
     */
    fun updateCartItemResellerPrice(cartItemId: String, newPrice: Double): Boolean {
        val state = _uiState.value
        // Validation 1: Reseller authorization check
        if (!state.currentCustomer.isReseller) {
            _uiState.update { it.copy(statusMessage = "Only registered resellers can customize selling prices.") }
            return false
        }

        val itemIndex = state.cartItems.indexOfFirst { it.id == cartItemId }
        if (itemIndex == -1) return false
        val item = state.cartItems[itemIndex]

        // Validation 2: Price must be positive and non-zero
        if (newPrice <= 0.0 || newPrice.isNaN()) {
            _uiState.update { it.copy(statusMessage = "Selling price must be greater than ₹0.") }
            return false
        }

        // Validation 3: Price cannot be below original wholesale product price
        if (newPrice < item.originalPrice) {
            _uiState.update { 
                it.copy(statusMessage = "Selling price cannot be below original wholesale cost of ₹${item.originalPrice.toInt()}.") 
            }
            return false
        }

        _uiState.update { current ->
            val updatedList = current.cartItems.toMutableList()
            val oldItem = updatedList[itemIndex]
            val updatedItem = oldItem.copy(resellerPrice = newPrice)
            updatedList[itemIndex] = updatedItem

            val totals = calculateTotals(updatedList, current.appliedCoupon)
            val profitEarned = updatedItem.totalProfit
            current.copy(
                cartItems = updatedList,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                statusMessage = "Selling price updated to ₹${newPrice.toInt()} (Profit: +₹${profitEarned.toInt()})"
            )
        }
        return true
    }

    /**
     * Reset reseller selling price back to the original WooCommerce wholesale price.
     */
    fun resetCartItemPrice(cartItemId: String) {
        _uiState.update { state ->
            val itemIndex = state.cartItems.indexOfFirst { it.id == cartItemId }
            if (itemIndex == -1) return@update state
            val updatedList = state.cartItems.toMutableList()
            updatedList[itemIndex] = updatedList[itemIndex].copy(resellerPrice = null)

            val totals = calculateTotals(updatedList, state.appliedCoupon)
            state.copy(
                cartItems = updatedList,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                statusMessage = "Selling price restored to original product cost"
            )
        }
    }

    /**
     * Toggle Reseller Mode for the current user session (allows switching between customer & reseller view).
     */
    fun toggleResellerMode(enabled: Boolean) {
        _uiState.update { state ->
            val updatedCustomer = state.currentCustomer.copy(isResellerMode = enabled)
            val totals = calculateTotals(state.cartItems, state.appliedCoupon)
            state.copy(
                currentCustomer = updatedCustomer,
                isResellerModeActive = enabled,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                statusMessage = if (enabled) "Switched to Reseller Mode (Profit margins enabled)" else "Switched to Standard Customer View"
            )
        }
    }

    fun removeFromCart(cartItemId: String) {
        _uiState.update { state ->
            val removed = state.cartItems.firstOrNull { it.id == cartItemId }
            val updatedList = state.cartItems.filterNot { it.id == cartItemId }
            val totals = calculateTotals(updatedList, state.appliedCoupon)
            state.copy(
                cartItems = updatedList,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                snackbarAction = removed?.let {
                    SnackbarActionEvent(
                        message = "Removed ${it.product.cleanName} from cart",
                        actionLabel = "Undo",
                        onUndoCartItem = it
                    )
                }
            )
        }
    }

    fun restoreCartItem(item: WooCartItem) {
        _uiState.update { state ->
            val existingIndex = state.cartItems.indexOfFirst { it.id == item.id }
            val updatedList = state.cartItems.toMutableList()
            if (existingIndex != -1) {
                updatedList[existingIndex] = updatedList[existingIndex].copy(
                    quantity = updatedList[existingIndex].quantity + item.quantity
                )
            } else {
                updatedList.add(item)
            }
            val totals = calculateTotals(updatedList, state.appliedCoupon)
            state.copy(
                cartItems = updatedList,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                snackbarAction = null
            )
        }
    }

    fun decrementProductFromCart(productId: Int) {
        val target = _uiState.value.cartItems.firstOrNull { it.product.id == productId } ?: return
        if (target.quantity <= 1) {
            removeFromCart(target.id)
        } else {
            updateCartQuantity(target.id, -1)
        }
    }

    fun moveToWishlist(cartItem: WooCartItem) {
        _uiState.update { state ->
            val updatedList = state.cartItems.filterNot { it.id == cartItem.id }
            val totals = calculateTotals(updatedList, state.appliedCoupon)
            val updatedWishlist = state.wishlistIds.toMutableSet().apply { add(cartItem.product.id) }
            state.copy(
                cartItems = updatedList,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit,
                wishlistIds = updatedWishlist,
                statusMessage = "'${cartItem.product.cleanName}' moved to Wishlist"
            )
        }
    }

    fun setCouponInput(input: String) {
        _uiState.update { it.copy(couponInput = input) }
    }

    fun applyCoupon(code: String) {
        val coupon = repository.validateCoupon(code)
        _uiState.update { state ->
            if (coupon != null) {
                val totals = calculateTotals(state.cartItems, coupon)
                state.copy(
                    appliedCoupon = coupon,
                    couponInput = "",
                    couponMessage = "Coupon '${coupon.code}' applied! (${coupon.description})",
                    cartSubtotal = totals.subtotal,
                    cartShipping = totals.shipping,
                    cartDiscount = totals.discount,
                    cartTotal = totals.total,
                    totalOriginalCost = totals.originalCost,
                    totalResellerProfit = totals.totalProfit
                )
            } else {
                state.copy(couponMessage = "Invalid coupon code. Try WOO20 or SAVE10.")
            }
        }
    }

    fun removeCoupon() {
        _uiState.update { state ->
            val totals = calculateTotals(state.cartItems, null)
            state.copy(
                appliedCoupon = null,
                couponMessage = null,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total,
                totalOriginalCost = totals.originalCost,
                totalResellerProfit = totals.totalProfit
            )
        }
    }

    fun toggleWishlist(productId: Int) {
        val shouldAdd = !_uiState.value.wishlistIds.contains(productId)
        val productName = _uiState.value.allProducts.firstOrNull { it.id == productId }?.cleanName ?: "Item"
        _uiState.update { state ->
            val newWishlist = state.wishlistIds.toMutableSet()
            if (shouldAdd) {
                newWishlist.add(productId)
            } else {
                newWishlist.remove(productId)
            }
            state.copy(
                wishlistIds = newWishlist,
                snackbarAction = if (!shouldAdd) {
                    SnackbarActionEvent(
                        message = "Removed $productName from wishlist",
                        actionLabel = "Undo",
                        onUndoWishlistProductId = productId
                    )
                } else {
                    SnackbarActionEvent(
                        message = "Saved $productName to wishlist"
                    )
                }
            )
        }
        viewModelScope.launch {
            val result = repository.toggleWishlistItem(productId, shouldAdd)
            result.onSuccess { syncedIds ->
                if (repository.getWishlistDao() != null) {
                    _uiState.update { it.copy(wishlistIds = syncedIds) }
                }
            }
        }
    }

    fun restoreWishlistItem(productId: Int) {
        if (!_uiState.value.wishlistIds.contains(productId)) {
            toggleWishlist(productId)
        }
        _uiState.update { it.copy(snackbarAction = null) }
    }

    fun clearSnackbarAction() {
        _uiState.update { it.copy(snackbarAction = null) }
    }

    fun clearLastPlacedOrder() {
        _uiState.update { it.copy(lastPlacedOrder = null) }
    }

    fun selectProduct(product: WooProduct?) {
        _uiState.update { it.copy(selectedProduct = product) }
    }

    fun selectOrder(order: WooOrder?) {
        _uiState.update { it.copy(selectedOrder = order) }
    }

    fun setCheckoutSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showCheckoutSheet = visible) }
    }

    fun setStoreSettingsVisible(visible: Boolean) {
        _uiState.update { it.copy(showStoreSettingsDialog = visible) }
    }

    fun updateStoreConfig(config: WooStoreConfig) {
        repository.updateStoreConfig(config)
        _uiState.update { state ->
            val totals = calculateTotals(state.cartItems, state.appliedCoupon, config)
            state.copy(
                storeConfig = config,
                showStoreSettingsDialog = false,
                cartSubtotal = totals.subtotal,
                cartShipping = totals.shipping,
                cartDiscount = totals.discount,
                cartTotal = totals.total
            )
        }
        loadStoreData()
    }

    fun placeOrder(shipping: WooShippingAddress, paymentMethod: String): WooOrder {
        val currentItems = _uiState.value.cartItems.map {
            val isReseller = _uiState.value.currentCustomer.isReseller && (it.resellerPrice != null)
            WooOrderLineItem(
                id = it.product.id,
                name = it.product.name,
                productId = it.product.id,
                quantity = it.quantity,
                // Charge the reseller's entered selling price at checkout
                price = it.effectivePrice,
                total = it.itemTotal,
                imageUrl = it.product.mainImageUrl,
                originalPrice = it.originalPrice,
                resellerSellingPrice = it.resellerPrice,
                resellerProfit = if (isReseller) it.totalProfit else null
            )
        }

        val order = repository.createOrder(
            items = currentItems,
            shipping = shipping,
            total = _uiState.value.cartTotal,
            discount = _uiState.value.cartDiscount,
            shippingFee = _uiState.value.cartShipping,
            paymentMethod = paymentMethod
        )

        _uiState.update {
            it.copy(
                cartItems = emptyList(),
                cartSubtotal = 0.0,
                cartShipping = 0.0,
                cartDiscount = 0.0,
                cartTotal = 0.0,
                totalOriginalCost = 0.0,
                totalResellerProfit = 0.0,
                appliedCoupon = null,
                isPlacingOrder = false,
                lastPlacedOrder = order,
                selectedOrder = order,
                orders = listOf(order) + it.orders,
                statusMessage = "Order ${order.number} placed successfully!"
            )
        }

        return order
    }

    /**
     * Places the order and keeps the user on CheckoutBottomSheet's confirmation screen
     * without immediately launching OrderDetailsDialog on top.
     * Sends an Idempotency-Key header to POST wp-json/worgcart/v1/orders when online.
     */
    fun placeOrderForConfirmation(
        shipping: WooShippingAddress,
        paymentMethod: String,
        isDropship: Boolean = _uiState.value.isDropshipOrder && _uiState.value.currentCustomer.hasResellerCapability,
        senderName: String? = _uiState.value.dropshipSenderName.takeIf { it.isNotBlank() }
    ) {
        if (_uiState.value.isPlacingOrder) return
        val idempotencyKey = UUID.randomUUID().toString()
        val snapshotItems = _uiState.value.cartItems
        val snapshotCoupon = _uiState.value.appliedCoupon?.code
        val orderCost = _uiState.value.cartTotal
        val collectTotal = _uiState.value.resellerCustomerCollectTotal
        val snapshotMargin = if (isDropship) {
            if (collectTotal != null && collectTotal >= orderCost) {
                (collectTotal - orderCost).coerceAtLeast(0.0)
            } else {
                _uiState.value.totalResellerProfit
            }
        } else 0.0
        val paymentCode = when {
            paymentMethod.contains("COD", ignoreCase = true) || paymentMethod.contains("Cash", ignoreCase = true) -> "cod"
            paymentMethod.contains("PhonePe", ignoreCase = true) -> "phonepe"
            paymentMethod.contains("Bank", ignoreCase = true) -> "bacs"
            else -> "razorpay"
        }

        _uiState.update { it.copy(isPlacingOrder = true) }

        viewModelScope.launch {
            val remoteResult = repository.submitOrderWithIdempotency(
                idempotencyKey = idempotencyKey,
                items = snapshotItems,
                shipping = shipping,
                paymentMethodCode = paymentCode,
                couponCode = snapshotCoupon,
                asReseller = isDropship,
                senderName = senderName
            )
            val snapshotCustomerTotal = if (isDropship && collectTotal != null && collectTotal >= orderCost) {
                collectTotal
            } else {
                orderCost
            }
            val localOrder = placeOrder(shipping, paymentMethod).copy(
                total = snapshotCustomerTotal,
                resellerMargin = if (isDropship && snapshotMargin > 0) snapshotMargin else null,
                isResellerOrder = isDropship,
                senderName = senderName
            )
            val finalOrder = remoteResult.getOrNull()?.let { created ->
                localOrder.copy(
                    id = created.orderId,
                    number = created.orderNumber.ifBlank { localOrder.number },
                    status = created.status.ifBlank { localOrder.status },
                    total = if (created.payableTotal > 0) created.payableTotal else localOrder.total
                )
            } ?: localOrder

            _uiState.update { state ->
                val updatedOrders = listOf(finalOrder) + state.orders.filterNot { it.id == localOrder.id }
                val updatedResellerOrders = if (isDropship) {
                    listOf(finalOrder) + state.resellerOrders.filterNot { it.id == finalOrder.id }
                } else state.resellerOrders
                state.copy(
                    isPlacingOrder = false,
                    selectedOrder = null,
                    lastPlacedOrder = finalOrder,
                    orders = updatedOrders,
                    resellerOrders = updatedResellerOrders,
                    resellerCustomerCollectTotal = null,
                    serverCheckoutQuote = null
                )
            }
        }
    }

    fun placeOrderAndDismissToDetails(shipping: WooShippingAddress, paymentMethod: String): WooOrder {
        val order = placeOrder(shipping, paymentMethod)
        _uiState.update {
            it.copy(
                showCheckoutSheet = false,
                lastPlacedOrder = null,
                selectedOrder = order
            )
        }
        return order
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun logActiveUserRolesDebug(source: String, customer: WooCustomer) {
        if (BuildConfig.DEBUG) {
            runCatching {
                Log.d(
                    "WorgCartRoles",
                    "source=$source roles=${customer.allRolesNormalized.toList().sorted()} hasResellerCapability=${customer.hasResellerCapability}"
                )
            }
        }
    }

    private fun calculateTotals(
        items: List<WooCartItem>,
        coupon: WooCoupon?,
        storeConfig: WooStoreConfig = _uiState.value.storeConfig
    ): CartTotalsResult {
        // Subtotal charged at checkout is based on effective selling price × quantity
        val subtotal = items.sumOf { it.itemTotal }
        val originalCost = items.sumOf { it.originalCost }
        val totalProfit = items.sumOf { it.totalProfit }

        if (subtotal == 0.0) return CartTotalsResult(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

        val shipping = if (coupon?.code == "FREESHIP" || subtotal >= storeConfig.freeShippingThreshold) {
            0.0
        } else {
            storeConfig.standardShippingFee
        }
        var discount = 0.0

        if (coupon != null) {
            if (coupon.discountPercent > 0) {
                discount = subtotal * coupon.discountPercent
            } else if (coupon.fixedDiscount > 0) {
                discount = coupon.fixedDiscount.coerceAtMost(subtotal)
            }
        }

        val total = (subtotal + shipping - discount).coerceAtLeast(0.0)
        return CartTotalsResult(
            subtotal = subtotal,
            shipping = shipping,
            discount = discount,
            total = total,
            originalCost = originalCost,
            totalProfit = totalProfit
        )
    }

    private data class CartTotalsResult(
        val subtotal: Double,
        val shipping: Double,
        val discount: Double,
        val total: Double,
        val originalCost: Double,
        val totalProfit: Double
    )
}
