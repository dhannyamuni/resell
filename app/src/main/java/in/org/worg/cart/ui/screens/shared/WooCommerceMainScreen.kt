package `in`.org.worg.cart.ui.screens.shared

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.ui.components.account.AccountLoginSheet
import `in`.org.worg.cart.ui.components.account.AddressManagementDialog
import `in`.org.worg.cart.ui.components.account.ChangePasswordDialog
import `in`.org.worg.cart.ui.components.account.ForgotPasswordDialog
import `in`.org.worg.cart.ui.components.account.NotificationsDialog
import `in`.org.worg.cart.ui.components.account.StoreSettingsDialog
import `in`.org.worg.cart.ui.components.cart_checkout.CheckoutBottomSheet
import `in`.org.worg.cart.ui.components.catalog.BlogDetailsDialog
import `in`.org.worg.cart.ui.components.catalog.ProductDetailModal
import `in`.org.worg.cart.ui.components.orders.OrderDetailsDialog
import `in`.org.worg.cart.ui.components.orders.OrderInvoiceDialog
import `in`.org.worg.cart.ui.components.orders.RefundRequestDialog
import `in`.org.worg.cart.ui.components.reseller.ResellerRegistrationDialog
import `in`.org.worg.cart.ui.components.shared.WooBottomBar
import `in`.org.worg.cart.ui.components.vendor.VendorRegistrationDialog
import `in`.org.worg.cart.ui.components.vendor.VendorStorefrontDialog
import `in`.org.worg.cart.ui.screens.account.ProfileScreen
import `in`.org.worg.cart.ui.screens.admin.AdminDashboardScreen
import `in`.org.worg.cart.ui.screens.cart_checkout.CartScreen
import `in`.org.worg.cart.ui.screens.catalog.ExploreScreen
import `in`.org.worg.cart.ui.screens.catalog.ShopScreen
import `in`.org.worg.cart.ui.screens.catalog.WishlistScreen
import `in`.org.worg.cart.ui.screens.reseller.ResellerDashboardScreen
import `in`.org.worg.cart.ui.screens.vendor.VendorDashboardScreen
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel

@Composable
fun WooCommerceMainScreen(
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarAction) {
        val event = state.snackbarAction ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = event.actionLabel,
            duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            event.onUndoCartItem?.let { viewModel.restoreCartItem(it) }
            event.onUndoWishlistProductId?.let { viewModel.restoreWishlistItem(it) }
        }
        viewModel.clearSnackbarAction()
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearStatusMessage()
        }
    }

    // Strict server-role gating for full-screen dashboards
    if (state.showResellerDashboard && state.currentCustomer.hasResellerCapability) {
        BackHandler {
            viewModel.setResellerDashboardVisible(false)
        }
        ResellerDashboardScreen(
            profile = state.resellerProfile,
            catalog = state.resellerCatalog,
            marketplaceProducts = state.allProducts,
            orders = state.resellerOrders.ifEmpty {
                state.orders.filter { it.isResellerOrder || it.lineItems.any { li -> li.resellerProfit != null } }
            },
            isLoading = state.isResellerLoading,
            isRefreshing = state.isResellerLoading || state.isRefreshing,
            onRefresh = { viewModel.refreshResellerDashboard() },
            onClose = { viewModel.setResellerDashboardVisible(false) },
            onBrowseShop = {
                viewModel.setResellerDashboardVisible(false)
                viewModel.selectTab(WooNavTab.HOME)
            },
            onUpdateCatalogPrice = { product, price -> viewModel.addOrUpdateProductInResellerCatalog(product, price) },
            onRemoveFromCatalog = { productId -> viewModel.removeProductFromResellerCatalog(productId) },
            onAddToCart = { product ->
                viewModel.addToCart(product, 1)
                viewModel.setResellerDashboardVisible(false)
                viewModel.selectTab(WooNavTab.CART)
            }
        )
        return
    }

    if (state.showAdminDashboard && state.currentCustomer.hasAdminCapability) {
        BackHandler {
            viewModel.setAdminDashboardVisible(false)
        }
        AdminDashboardScreen(
            currentCustomer = state.currentCustomer,
            vendors = state.vendors,
            resellerApplications = state.resellerApplications,
            orders = state.orders,
            adminConfig = state.adminConfig,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refreshStoreData() },
            onClose = { viewModel.setAdminDashboardVisible(false) },
            onUpdateResellerStatus = { id, status -> viewModel.updateResellerApplicationStatus(id, status) },
            onUpdateVendorStatus = { id, approved -> viewModel.updateVendorApprovalStatus(id, approved) },
            onUpdateConfig = { config -> viewModel.updateAdminMarketplaceConfig(config) },
            onSwitchUserRole = { role -> viewModel.switchUserRole(role) }
        )
        return
    }

    if (state.showVendorDashboard && state.activeVendor != null && state.currentCustomer.hasVendorCapability) {
        BackHandler {
            viewModel.setVendorDashboardVisible(false)
        }
        VendorDashboardScreen(
            vendor = state.activeVendor!!,
            products = state.allProducts,
            orders = state.orders,
            withdrawals = state.vendorWithdrawals,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refreshStoreData() },
            onClose = { viewModel.setVendorDashboardVisible(false) },
            onUpdateStore = { updated -> viewModel.updateVendorStore(updated) },
            onAddProduct = { name, price, regPrice, cat, desc, img ->
                viewModel.addVendorProduct(name, price, regPrice, cat, desc, img)
            },
            onUpdateOrderStatus = { orderId, newStatus ->
                viewModel.updateVendorOrderStatus(orderId, newStatus)
            },
            onRequestWithdrawal = { amount, method ->
                viewModel.requestVendorWithdrawal(amount, method)
            }
        )
        return
    }

    // Pressing back on a secondary tab navigates back to Home instead of exiting abruptly
    val hasActiveOverlay = state.selectedProduct != null ||
        state.showCheckoutSheet ||
        state.showStoreSettingsDialog ||
        state.selectedOrder != null ||
        state.showInvoiceDialog ||
        state.showRefundDialog ||
        state.showAddressDialog ||
        state.showChangePasswordDialog ||
        state.showForgotPasswordDialog ||
        state.showVendorRegistrationDialog ||
        state.showResellerRegistrationDialog ||
        state.showVendorStorefront ||
        state.selectedBlog != null ||
        state.showNotificationsDialog ||
        state.showLoginSheet ||
        state.showRegisterSheet

    if (!hasActiveOverlay && state.selectedTab != WooNavTab.HOME) {
        BackHandler { viewModel.selectTab(WooNavTab.HOME) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            WooBottomBar(
                selectedTab = state.selectedTab,
                cartItemCount = state.cartItems.sumOf { it.quantity },
                wishlistItemCount = state.wishlistIds.size,
                onTabSelected = { viewModel.selectTab(it) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.selectedTab) {
                WooNavTab.HOME -> ShopScreen(state = state, viewModel = viewModel)
                WooNavTab.CATEGORY -> ExploreScreen(state = state, viewModel = viewModel)
                WooNavTab.WISHLIST -> WishlistScreen(state = state, viewModel = viewModel)
                WooNavTab.CART -> CartScreen(state = state, viewModel = viewModel)
                WooNavTab.PROFILE -> ProfileScreen(state = state, viewModel = viewModel)
            }
        }
    }

    // Product Detail Bottom Sheet
    state.selectedProduct?.let { product ->
        BackHandler { viewModel.selectProduct(null) }
        val relatedProducts = remember(product.id, state.allProducts) {
            state.allProducts.filter { it.id != product.id }.take(5)
        }
        val resellerCatalogItem = remember(product.id, state.resellerCatalog) {
            state.resellerCatalog.firstOrNull { it.product.id == product.id }
        }
        ProductDetailModal(
            product = product,
            isWishlisted = state.wishlistIds.contains(product.id),
            isReseller = state.currentCustomer.hasResellerCapability,
            resellerSellingPrice = resellerCatalogItem?.customSellingPrice,
            onSaveResellerPrice = { price ->
                viewModel.addOrUpdateProductInResellerCatalog(product, price)
            },
            onDismiss = { viewModel.selectProduct(null) },
            onAddToCart = { qty, attrs -> viewModel.addToCart(product, qty, attrs) },
            onBuyNow = { qty, attrs ->
                viewModel.addToCart(product, qty, attrs)
                viewModel.setCheckoutSheetVisible(true)
            },
            onToggleWishlist = { viewModel.toggleWishlist(product.id) },
            onOpenStorefront = { vendorId ->
                viewModel.openVendorStorefront(vendorId)
            },
            relatedProducts = relatedProducts,
            onSelectProduct = { newProd -> viewModel.selectProduct(newProd) }
        )
    }

    // Checkout Bottom Sheet
    if (state.showCheckoutSheet) {
        BackHandler {
            viewModel.clearLastPlacedOrder()
            viewModel.setCheckoutSheetVisible(false)
        }
        val canResellHere = state.currentCustomer.hasResellerCapability
        val isResellerDropship = canResellHere && state.isDropshipOrder
        val checkoutTax = if (state.storeConfig.estimatedTaxPercent > 0.0) {
            ((state.cartSubtotal - state.cartDiscount).coerceAtLeast(0.0) * state.storeConfig.estimatedTaxPercent / 100.0)
        } else 0.0
        val orderCostHere = (state.cartSubtotal - state.cartDiscount + state.cartShipping + checkoutTax).coerceAtLeast(0.0)
        val collectHere = if (isResellerDropship) {
            state.resellerCustomerCollectTotal?.takeIf { it >= orderCostHere } ?: orderCostHere
        } else null
        val marginHere = if (isResellerDropship && collectHere != null) {
            (collectHere - orderCostHere).coerceAtLeast(0.0)
        } else null

        CheckoutBottomSheet(
            subtotal = state.cartSubtotal,
            shippingFee = state.cartShipping,
            discount = state.cartDiscount,
            total = state.cartTotal,
            taxPercent = state.storeConfig.estimatedTaxPercent,
            resellerProfit = if (canResellHere) state.totalResellerProfit else null,
            savedCustomer = state.currentCustomer,
            confirmedOrder = state.lastPlacedOrder,
            isPlacingOrder = state.isPlacingOrder,
            canResell = canResellHere,
            isResellerOrder = isResellerDropship,
            resellerMargin = marginHere,
            customerCollectTotal = collectHere,
            senderName = state.dropshipSenderName,
            serverQuote = state.serverCheckoutQuote,
            isQuoting = state.isQuotingCheckout,
            onToggleResellerOrder = { enabled ->
                viewModel.setDropshipOrder(enabled)
            },
            onSenderNameChange = { name ->
                viewModel.setDropshipSenderName(name)
            },
            onManageAddresses = {
                viewModel.setAddressDialogVisible(true)
            },
            onViewConfirmedOrder = { order ->
                viewModel.clearLastPlacedOrder()
                viewModel.setCheckoutSheetVisible(false)
                viewModel.selectOrder(order)
            },
            onDismiss = {
                viewModel.clearLastPlacedOrder()
                viewModel.setCheckoutSheetVisible(false)
            },
            onPlaceOrder = { shipping, paymentMethod ->
                viewModel.placeOrderForConfirmation(shipping, paymentMethod)
            }
        )
    }

    // Store Settings Dialog
    if (state.showStoreSettingsDialog) {
        BackHandler { viewModel.setStoreSettingsVisible(false) }
        StoreSettingsDialog(
            config = state.storeConfig,
            onDismiss = { viewModel.setStoreSettingsVisible(false) },
            onSaveConfig = { newConfig -> viewModel.updateStoreConfig(newConfig) }
        )
    }

    // Order Details Dialog
    state.selectedOrder?.let { order ->
        BackHandler { viewModel.selectOrder(null) }
        OrderDetailsDialog(
            order = order,
            isGuest = state.currentCustomer.isGuest,
            onCreateAccountClick = { viewModel.setRegisterSheetVisible(true) },
            onDismiss = { viewModel.selectOrder(null) },
            onCancelOrder = { orderId -> viewModel.cancelOrder(orderId) },
            onReorder = { ord -> viewModel.reorder(ord) },
            onRequestRefundClick = { ord -> viewModel.setRefundDialogVisible(ord, true) },
            onViewInvoiceClick = { ord -> viewModel.setInvoiceDialogVisible(ord, true) }
        )
    }

    // Order Tax Invoice Dialog
    if (state.showInvoiceDialog && state.invoiceOrder != null) {
        BackHandler { viewModel.setInvoiceDialogVisible(null, false) }
        OrderInvoiceDialog(
            order = state.invoiceOrder!!,
            onDismiss = { viewModel.setInvoiceDialogVisible(null, false) },
            onDownloadInvoice = {
                viewModel.setInvoiceDialogVisible(null, false)
            }
        )
    }

    // Refund Request Dialog
    if (state.showRefundDialog && state.refundOrder != null) {
        BackHandler { viewModel.setRefundDialogVisible(null, false) }
        RefundRequestDialog(
            order = state.refundOrder!!,
            onDismiss = { viewModel.setRefundDialogVisible(null, false) },
            onSubmitRefund = { reason ->
                viewModel.requestRefund(state.refundOrder!!.id, reason)
            }
        )
    }

    // Address Management Dialog
    if (state.showAddressDialog) {
        BackHandler { viewModel.setAddressDialogVisible(false) }
        AddressManagementDialog(
            customer = state.currentCustomer,
            onDismiss = { viewModel.setAddressDialogVisible(false) },
            onSaveBilling = { billing -> viewModel.updateBillingAddress(billing) },
            onSaveShipping = { shipping -> viewModel.updateShippingAddress(shipping) }
        )
    }

    // Change Password Dialog
    if (state.showChangePasswordDialog) {
        BackHandler { viewModel.setChangePasswordDialogVisible(false) }
        ChangePasswordDialog(
            onDismiss = { viewModel.setChangePasswordDialogVisible(false) },
            onSubmitChange = { oldP, newP -> viewModel.changePassword(oldP, newP) }
        )
    }

    // Forgot Password Dialog
    if (state.showForgotPasswordDialog) {
        BackHandler { viewModel.setForgotPasswordDialogVisible(false) }
        ForgotPasswordDialog(
            initialEmail = state.currentCustomer.email,
            onDismiss = { viewModel.setForgotPasswordDialogVisible(false) },
            onSubmitReset = { email -> viewModel.forgotPassword(email) }
        )
    }

    // Vendor Registration Dialog (Mercado Pro)
    if (state.showVendorRegistrationDialog) {
        BackHandler { viewModel.setVendorRegistrationVisible(false) }
        VendorRegistrationDialog(
            onDismiss = { viewModel.setVendorRegistrationVisible(false) },
            onSubmitApplication = { app -> viewModel.registerVendor(app) }
        )
    }

    // Reseller Registration Dialog (2-Step Onboarding)
    if (state.showResellerRegistrationDialog) {
        BackHandler { viewModel.setResellerRegistrationVisible(false) }
        val latestApp = state.resellerApplications.firstOrNull {
            it.email.equals(state.currentCustomer.email, ignoreCase = true)
        }
        ResellerRegistrationDialog(
            customer = state.currentCustomer,
            existingApplication = latestApp,
            onDismiss = { viewModel.setResellerRegistrationVisible(false) },
            onSubmit = { fullName, email, phone, businessName, socialLink, monthlyOrders, bankOrUpi ->
                viewModel.submitResellerApplication(
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    businessName = businessName,
                    socialLink = socialLink,
                    expectedMonthlyOrders = monthlyOrders,
                    bankOrUpi = bankOrUpi
                )
            },
            onSubmitDetailed = { fullName, email, phone, businessName, cityState, channels, socialLink, monthlyOrders, payoutType, bankOrUpi, holder, acctNo, ifsc ->
                viewModel.submitResellerApplication(
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    businessName = businessName,
                    cityState = cityState,
                    sellingChannels = channels,
                    socialLink = socialLink,
                    expectedMonthlyOrders = monthlyOrders,
                    payoutType = payoutType,
                    bankOrUpi = bankOrUpi,
                    bankAccountHolder = holder,
                    bankAccountNumber = acctNo,
                    bankIfsc = ifsc
                )
            }
        )
    }

    // Vendor Public Storefront Dialog
    if (state.showVendorStorefront && state.selectedVendor != null) {
        BackHandler { viewModel.setVendorStorefrontVisible(false) }
        VendorStorefrontDialog(
            vendor = state.selectedVendor!!,
            products = state.allProducts,
            onDismiss = { viewModel.setVendorStorefrontVisible(false) },
            onSelectProduct = { prod ->
                viewModel.setVendorStorefrontVisible(false)
                viewModel.selectProduct(prod)
            }
        )
    }

    // Blog Details Dialog
    state.selectedBlog?.let { blog ->
        BackHandler { viewModel.selectBlog(null) }
        BlogDetailsDialog(
            blog = blog,
            onDismiss = { viewModel.selectBlog(null) }
        )
    }

    // Notifications Dialog
    if (state.showNotificationsDialog) {
        BackHandler { viewModel.setNotificationsDialogVisible(false) }
        NotificationsDialog(
            onDismiss = { viewModel.setNotificationsDialogVisible(false) },
            onApplyCoupon = { couponCode ->
                viewModel.applyCoupon(couponCode)
                viewModel.selectTab(WooNavTab.CART)
            }
        )
    }

    // Account Login & Registration Sheet
    if (state.showLoginSheet || state.showRegisterSheet) {
        BackHandler {
            viewModel.clearAuthError()
            viewModel.setLoginSheetVisible(false)
            viewModel.setRegisterSheetVisible(false)
        }
        AccountLoginSheet(
            initialRegisterMode = state.showRegisterSheet,
            authError = state.authError,
            isLoading = state.isAuthBusy || state.isLoading,
            onClearAuthError = { viewModel.clearAuthError() },
            onDismiss = {
                viewModel.clearAuthError()
                viewModel.setLoginSheetVisible(false)
                viewModel.setRegisterSheetVisible(false)
            },
            onConnectAccount = { email, fullName ->
                viewModel.connectAccount(email, fullName)
            },
            onLoginWithGoogle = { email, fullName ->
                viewModel.loginWithGoogle(email, fullName)
            },
            onContinueAsGuest = {
                viewModel.continueAsGuest()
            },
            onLogin = { email, password, rememberMe ->
                viewModel.loginCustomer(email, password, rememberMe)
            },
            onRegister = { fullName, email, phone, password ->
                viewModel.registerCustomer(fullName, email, phone, password)
            },
            onForgotPasswordClick = { _ ->
                viewModel.setLoginSheetVisible(false)
                viewModel.setForgotPasswordDialogVisible(true)
            }
        )
    }
}
