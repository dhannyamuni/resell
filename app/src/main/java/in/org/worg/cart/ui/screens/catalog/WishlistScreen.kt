package `in`.org.worg.cart.ui.screens.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.ui.components.catalog.ProductCard
import `in`.org.worg.cart.ui.components.shared.EmptyStateView
import `in`.org.worg.cart.ui.components.shared.OfflineCatalogBanner
import `in`.org.worg.cart.ui.components.shared.ProductGridSkeleton
import `in`.org.worg.cart.ui.components.shared.WorgSpacing
import `in`.org.worg.cart.ui.theme.WooAccentOrange
import `in`.org.worg.cart.ui.viewmodel.WooCommerceUiState
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    val wishlistedProducts = state.allProducts.filter { state.wishlistIds.contains(it.id) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refreshStoreData() },
        modifier = modifier
            .fillMaxSize()
            .testTag("wishlist_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            if (state.isCatalogStale) {
                item {
                    OfflineCatalogBanner(onRetry = { viewModel.refreshStoreData() })
                }
            }

            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = WorgSpacing.xl, vertical = WorgSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = WooAccentOrange.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = WooAccentOrange,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Wishlist",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val syncLabel = if (state.currentCustomer.isConnected) "Saved & synced" else "Saved on device"
                            Text(
                                text = "${wishlistedProducts.size} items • $syncLabel",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when {
                state.isLoading && state.allProducts.isEmpty() -> {
                    item { ProductGridSkeleton(rowCount = 2) }
                }

                wishlistedProducts.isEmpty() -> {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = "Your wishlist is empty",
                            message = "Save ethnic wear, watches, and essentials you love by tapping the heart icon.",
                            actionLabel = "Explore trending picks",
                            onAction = { viewModel.selectTab(WooNavTab.CATEGORY) },
                            testTag = "wishlist_empty_state"
                        )
                    }
                }

                else -> {
                    val chunked = wishlistedProducts.chunked(2)
                    items(chunked, key = { pair -> pair.joinToString("_") { it.id.toString() } }) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = WorgSpacing.lg, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { product ->
                                val qtyInCart = state.cartItems
                                    .filter { it.product.id == product.id }
                                    .sumOf { it.quantity }
                                val resellerItem = state.resellerCatalog.firstOrNull { it.product.id == product.id }
                                Box(modifier = Modifier.weight(1f)) {
                                    ProductCard(
                                        product = product,
                                        isWishlisted = true,
                                        cartQuantity = qtyInCart,
                                        isReseller = state.currentCustomer.hasResellerCapability,
                                        resellerSellingPrice = resellerItem?.customSellingPrice,
                                        isLiteMode = state.isLiteMode,
                                        onClick = { viewModel.selectProduct(product) },
                                        onAddToCart = { viewModel.addToCart(product) },
                                        onDecrementCart = { viewModel.decrementProductFromCart(product.id) },
                                        onToggleWishlist = { viewModel.toggleWishlist(product.id) }
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
