package `in`.org.worg.cart.ui.screens.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.ui.components.catalog.ProductCard
import `in`.org.worg.cart.ui.components.shared.EmptyStateView
import `in`.org.worg.cart.ui.components.shared.OfflineCatalogBanner
import `in`.org.worg.cart.ui.components.shared.OrderStatusStepper
import `in`.org.worg.cart.ui.components.shared.OrdersListSkeleton
import `in`.org.worg.cart.ui.theme.WooAccentOrange
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.viewmodel.WooCommerceUiState
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel
import `in`.org.worg.cart.util.formatInr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountOrdersScreen(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0: Orders, 1: Wishlist

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refreshStoreData() },
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("account_orders_screen"),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        if (state.isCatalogStale) {
            item {
                OfflineCatalogBanner(onRetry = { viewModel.retryLoadStoreData() })
            }
        }
        // User Profile Header
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = WooPurple.copy(alpha = 0.15f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = WooPurple,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.currentCustomer.isGuest) "Guest Shopper" else state.currentCustomer.fullName.ifBlank { "WORGCART Member" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (state.currentCustomer.isGuest) "Sign in to sync your orders" else state.currentCustomer.email.ifBlank { "Account active" },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = { viewModel.setStoreSettingsVisible(true) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = WooPurple)
                    }
                }
            }
        }

        // Store API Status Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.storeConfig.isDemoMode) WooPurple.copy(alpha = 0.1f) else Color(0xFFE8F5E9)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { viewModel.setStoreSettingsVisible(true) }
                    .testTag("store_api_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Store,
                            contentDescription = null,
                            tint = if (state.storeConfig.isDemoMode) WooPurple else Color(0xFF2E7D32),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (state.storeConfig.isDemoMode) "WooCommerce Demo Store Active" else "Connected to Custom Store",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (state.storeConfig.isDemoMode) WooPurple else Color(0xFF2E7D32)
                            )
                            Text(
                                text = "Tap to manage store URL & demo mode",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section Tabs (Orders vs Wishlist)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            TabRow(
                selectedTabIndex = selectedSection,
                containerColor = MaterialTheme.colorScheme.surface,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedSection]),
                        color = WooPurple
                    )
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    text = {
                        Text(
                            text = "My Orders (${state.orders.size})",
                            fontWeight = if (selectedSection == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedSection == 0) WooPurple else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
                Tab(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    text = {
                        Text(
                            text = "Wishlist (${state.wishlistIds.size})",
                            fontWeight = if (selectedSection == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedSection == 1) WooPurple else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Section Content
        if (selectedSection == 0) {
            if (state.isLoading && state.orders.isEmpty()) {
                item { OrdersListSkeleton(count = 3) }
            } else if (state.orders.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.ShoppingBag,
                        title = "No orders yet",
                        message = "Once you place an order, you'll be able to track delivery and download invoices right here.",
                        actionLabel = "Start Shopping",
                        onAction = { viewModel.selectTab(WooNavTab.HOME) },
                        testTag = "orders_empty_state"
                    )
                }
            } else {
                items(state.orders, key = { it.id }) { order ->
                    OrderCard(
                        order = order,
                        onClick = { viewModel.selectOrder(order) }
                    )
                }
            }
        } else {
            // Wishlist Grid
            val wishlistedProducts = state.allProducts.filter { state.wishlistIds.contains(it.id) }
            if (wishlistedProducts.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Favorite,
                        title = "Your wishlist is empty",
                        message = "Save styles you love and quickly add them to your cart anytime.",
                        actionLabel = "Explore trending picks",
                        onAction = { viewModel.selectTab(WooNavTab.CATEGORY) },
                        testTag = "orders_wishlist_empty_state"
                    )
                }
            } else {
                val chunked = wishlistedProducts.chunked(2)
                items(chunked) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            ProductCard(
                                product = pair[0],
                                isWishlisted = true,
                                onClick = { viewModel.selectProduct(pair[0]) },
                                onAddToCart = { viewModel.addToCart(pair[0]) },
                                onToggleWishlist = { viewModel.toggleWishlist(pair[0].id) }
                            )
                        }

                        if (pair.size > 1) {
                            Box(modifier = Modifier.weight(1f)) {
                                ProductCard(
                                    product = pair[1],
                                    isWishlisted = true,
                                    onClick = { viewModel.selectProduct(pair[1]) },
                                    onAddToCart = { viewModel.addToCart(pair[1]) },
                                    onToggleWishlist = { viewModel.toggleWishlist(pair[1].id) }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun OrderCard(
    order: WooOrder,
    onClick: () -> Unit
) {
    val statusColor = Color(order.statusBadgeColorHex)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick)
            .testTag("order_item_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Receipt, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(order.number, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = order.status.uppercase(),
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Line items preview
            order.lineItems.forEach { item ->
                Text(
                    text = "• ${item.cleanName} (x${item.quantity})",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OrderStatusStepper(status = order.status, compact = true)

            if (order.isResellerOrder || (order.resellerMargin != null && order.resellerMargin > 0)) {
                val margin = order.resellerMargin ?: order.lineItems.sumOf { it.resellerProfit ?: 0.0 }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFE8F5E9)
                ) {
                    Text(
                        text = buildString {
                            append("Reseller Order")
                            if (margin > 0) append(" • Margin +${formatInr(margin)}")
                            if (!order.senderName.isNullOrBlank()) append(" • From ${order.senderName}")
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(order.dateCreated, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatInr(order.total), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = WooPurple)
            }
        }
    }
}
