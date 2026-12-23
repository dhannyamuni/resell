package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.WooNavTab
import com.example.ui.components.AccountLoginSheet
import com.example.ui.components.AddressManagementDialog
import com.example.ui.components.BlogDetailsDialog
import com.example.ui.components.ChangePasswordDialog
import com.example.ui.components.CheckoutBottomSheet
import com.example.ui.components.ForgotPasswordDialog
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.OrderDetailsDialog
import com.example.ui.components.OrderInvoiceDialog
import com.example.ui.components.ProductDetailModal
import com.example.ui.components.RefundRequestDialog
import com.example.ui.components.StoreSettingsDialog
import com.example.ui.components.VendorRegistrationDialog
import com.example.ui.components.VendorStorefrontDialog
import com.example.ui.components.WooBottomBar
import com.example.ui.viewmodel.WooCommerceViewModel

@Composable
fun WooCommerceMainScreen(
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (state.showResellerDashboard) {
        BackHandler {
            viewModel.setResellerDashboardVisible(false)
        }
        ResellerDashboardScreen(
            profile = state.resellerProfile,
            catalog = state.resellerCatalog,
            marketplaceProducts = state.allProducts,
            orders = state.orders,
            onClose = { viewModel.setResellerDashboardVisible(false) },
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

    if (state.showAdminDashboard) {
        BackHandler {
            viewModel.setAdminDashboardVisible(false)
        }
        AdminDashboardScreen(
            currentCustomer = state.currentCustomer,
            vendors = state.vendors,
            resellerApplications = state.resellerApplications,
            orders = state.orders,
            adminConfig = state.adminConfig,
            onClose = { viewModel.setAdminDashboardVisible(false) },
            onUpdateResellerStatus = { id, status -> viewModel.updateResellerApplicationStatus(id, status) },
            onUpdateVendorStatus = { id, approved -> viewModel.updateVendorApprovalStatus(id, approved) },
            onUpdateConfig = { config -> viewModel.updateAdminMarketplaceConfig(config) },
            onSwitchUserRole = { role -> viewModel.switchUserRole(role) }
        )
        return
    }

    if (state.showVendorDashboard && state.activeVendor != null) {
        BackHandler {
            viewModel.setVendorDashboardVisible(false)
        }
        VendorDashboardScreen(
            vendor = state.activeVendor!!,
            products = state.allProducts,
            orders = state.orders,
            withdrawals = state.vendorWithdrawals,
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            WooBottomBar(
                selectedTab = state.selectedTab,
                cartItemCount = state.cartItems.sumOf { it.quantity },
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
        val relatedProducts = remember(product.id, state.allProducts) {
            state.allProducts.filter { it.id != product.id }.take(5)
        }
        ProductDetailModal(
            product = product,
            isWishlisted = state.wishlistIds.contains(product.id),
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
        CheckoutBottomSheet(
            subtotal = state.cartSubtotal,
            shippingFee = state.cartShipping,
            discount = state.cartDiscount,
            total = state.cartTotal,
            resellerProfit = if (state.currentCustomer.isReseller) state.totalResellerProfit else null,
            onDismiss = { viewModel.setCheckoutSheetVisible(false) },
            onPlaceOrder = { shipping, paymentMethod ->
                viewModel.placeOrder(shipping, paymentMethod)
            }
        )
    }

    // Store Settings Dialog
    if (state.showStoreSettingsDialog) {
        StoreSettingsDialog(
            config = state.storeConfig,
            onDismiss = { viewModel.setStoreSettingsVisible(false) },
            onSaveConfig = { newConfig -> viewModel.updateStoreConfig(newConfig) }
        )
    }

    // Order Details Dialog
    state.selectedOrder?.let { order ->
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
        OrderInvoiceDialog(
            order = state.invoiceOrder!!,
            onDismiss = { viewModel.setInvoiceDialogVisible(null, false) },
            onDownloadInvoice = {
                viewModel.setInvoiceDialogVisible(null, false)
                // Note: user feedback confirms invoice PDF generation
            }
        )
    }

    // Refund Request Dialog
    if (state.showRefundDialog && state.refundOrder != null) {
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
        AddressManagementDialog(
            customer = state.currentCustomer,
            onDismiss = { viewModel.setAddressDialogVisible(false) },
            onSaveBilling = { billing -> viewModel.updateBillingAddress(billing) },
            onSaveShipping = { shipping -> viewModel.updateShippingAddress(shipping) }
        )
    }

    // Change Password Dialog
    if (state.showChangePasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { viewModel.setChangePasswordDialogVisible(false) },
            onSubmitChange = { oldP, newP -> viewModel.changePassword(oldP, newP) }
        )
    }

    // Forgot Password Dialog
    if (state.showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = state.currentCustomer.email,
            onDismiss = { viewModel.setForgotPasswordDialogVisible(false) },
            onSubmitReset = { email -> viewModel.forgotPassword(email) }
        )
    }

    // Vendor Registration Dialog (Mercado Pro)
    if (state.showVendorRegistrationDialog) {
        VendorRegistrationDialog(
            onDismiss = { viewModel.setVendorRegistrationVisible(false) },
            onSubmitApplication = { app -> viewModel.registerVendor(app) }
        )
    }

    // Reseller Registration Dialog (Admin Approval Gate)
    if (state.showResellerRegistrationDialog) {
        com.example.ui.components.ResellerRegistrationDialog(
            customer = state.currentCustomer,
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
            }
        )
    }

    // Vendor Public Storefront Dialog
    if (state.showVendorStorefront && state.selectedVendor != null) {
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
        BlogDetailsDialog(
            blog = blog,
            onDismiss = { viewModel.selectBlog(null) }
        )
    }

    // Notifications Dialog
    if (state.showNotificationsDialog) {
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
        AccountLoginSheet(
            initialRegisterMode = state.showRegisterSheet,
            onDismiss = {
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
            onForgotPasswordClick = { email ->
                viewModel.setLoginSheetVisible(false)
                viewModel.setForgotPasswordDialogVisible(true)
            }
        )
    }
}
