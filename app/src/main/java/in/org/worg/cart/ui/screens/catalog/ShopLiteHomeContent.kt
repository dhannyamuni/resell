package `in`.org.worg.cart.ui.screens.catalog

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooCategory
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.ui.components.catalog.ProductCard
import `in`.org.worg.cart.ui.components.shared.EmptyStateView
import `in`.org.worg.cart.ui.components.shared.ErrorStateView
import `in`.org.worg.cart.ui.components.shared.OfflineCatalogBanner
import `in`.org.worg.cart.ui.components.shared.ProductGridSkeleton
import `in`.org.worg.cart.ui.components.shared.WorgRadius
import `in`.org.worg.cart.ui.theme.WooAccentOrange
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.viewmodel.WooCommerceUiState
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel
import `in`.org.worg.cart.util.formatInr

/**
 * Clean, fast, low-data WORGCART Lite storefront.
 * Removes heavy carousels, blog feeds, floating promo banners, and exposed admin settings
 * so shoppers can search, filter, and add to cart with minimal clutter and data usage.
 */
@Composable
fun ShopLiteHomeContent(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    var searchInput by remember { mutableStateOf("") }
    var selectedLiteCategoryId by remember { mutableStateOf<Int?>(null) }

    val visibleProducts = remember(state.allProducts, selectedLiteCategoryId) {
        if (selectedLiteCategoryId == null) {
            state.allProducts
        } else {
            val catName = state.categories
                .firstOrNull { it.id == selectedLiteCategoryId }
                ?.name
                ?.lowercase()
                .orEmpty()
            state.allProducts.filter { product ->
                product.categories.any {
                    it.id == selectedLiteCategoryId ||
                        (catName.isNotEmpty() && (
                            it.name.lowercase().contains(catName) ||
                                catName.contains(it.name.lowercase())
                            ))
                }
            }
        }
    }

    val productRows = remember(visibleProducts) { visibleProducts.chunked(2) }
    val cartCount = state.cartItems.sumOf { it.quantity }
    val resellerPriceById = remember(state.resellerCatalog) {
        state.resellerCatalog.associate { it.product.id to it.customSellingPrice }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("shop_lite_home"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Offline cache banner
        if (state.isCatalogStale) {
            item {
                OfflineCatalogBanner(
                    onRetry = { viewModel.retryLoadStoreData() }
                )
            }
        }

        // 1. Clean Lite Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "WORGCART",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(WorgRadius.sm),
                        color = WooPurple.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("lite_mode_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = WooPurple,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "LITE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WooPurple,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.setNotificationsDialogVisible(true) },
                        modifier = Modifier.testTag("lite_action_notifications")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { viewModel.selectTab(WooNavTab.CART) },
                        modifier = Modifier.testTag("lite_action_cart")
                    ) {
                        if (cartCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = WooAccentOrange) {
                                        Text(
                                            text = if (cartCount > 99) "99+" else cartCount.toString(),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "Cart ($cartCount items)",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Cart",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 2. Clean Search Bar
        item {
            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                placeholder = {
                    Text(
                        text = "Search ethnic wear, watches, bags...",
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchInput.isNotBlank()) {
                        IconButton(onClick = { searchInput = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(WorgRadius.lg),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = WooPurple,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        val trimmed = searchInput.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.addRecentSearch(trimmed)
                            viewModel.setSearchQuery(trimmed)
                            viewModel.selectTab(WooNavTab.CATEGORY)
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("lite_search_input")
            )
        }

        // 3. Slim Free-Shipping Highlight Strip
        item {
            Surface(
                shape = RoundedCornerShape(WorgRadius.md),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { viewModel.selectTab(WooNavTab.CATEGORY) }
                    .testTag("lite_shipping_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Free delivery above ${formatInr(state.storeConfig.freeShippingThreshold)} • Fast Lite Store",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Category Quick-Filter Pills
        if (state.categories.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("lite_category_chips")
                ) {
                    item {
                        FilterChip(
                            selected = selectedLiteCategoryId == null,
                            onClick = { selectedLiteCategoryId = null },
                            label = {
                                Text(
                                    text = "All",
                                    fontWeight = if (selectedLiteCategoryId == null) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WooPurple,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    items(state.categories.take(10), key = { it.id }) { category: WooCategory ->
                        val isSelected = selectedLiteCategoryId == category.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedLiteCategoryId = if (isSelected) null else category.id
                            },
                            label = {
                                Text(
                                    text = category.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WooPurple,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        }

        // 5. Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectedLiteCategoryId == null) {
                        "Popular Picks"
                    } else {
                        state.categories.firstOrNull { it.id == selectedLiteCategoryId }?.name ?: "Filtered Picks"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = {
                        viewModel.filterByCategory(
                            selectedLiteCategoryId?.let { id ->
                                state.categories.firstOrNull { it.id == id }
                            }
                        )
                        viewModel.selectTab(WooNavTab.CATEGORY)
                    },
                    modifier = Modifier.testTag("lite_see_all_button")
                ) {
                    Text(
                        text = "See all",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WooPurple
                    )
                }
            }
        }

        // 6. Content states: Loading / Error / Empty / Fast 2-Column Grid
        when {
            state.isLoading && state.allProducts.isEmpty() -> {
                item {
                    ProductGridSkeleton(rowCount = 3)
                }
            }

            state.catalogError != null && state.allProducts.isEmpty() -> {
                item {
                    ErrorStateView(
                        message = state.catalogError,
                        onRetry = { viewModel.retryLoadStoreData() },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                    )
                }
            }

            visibleProducts.isEmpty() -> {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Search,
                        title = "No products in this category",
                        message = "Try switching back to All or explore the full catalog.",
                        actionLabel = "Show All Products",
                        onAction = { selectedLiteCategoryId = null },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                    )
                }
            }

            else -> {
                items(
                    items = productRows,
                    key = { row -> row.joinToString("-") { it.id.toString() } }
                ) { rowProducts ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowProducts.forEach { product ->
                            val cartQty = state.cartItems
                                .filter { it.product.id == product.id }
                                .sumOf { it.quantity }
                            Box(modifier = Modifier.weight(1f)) {
                                ProductCard(
                                    product = product,
                                    isWishlisted = state.wishlistIds.contains(product.id),
                                    cartQuantity = cartQty,
                                    isReseller = state.currentCustomer.hasResellerCapability,
                                    resellerSellingPrice = resellerPriceById[product.id],
                                    isLiteMode = true,
                                    onClick = { viewModel.selectProduct(product) },
                                    onAddToCart = { viewModel.addToCart(product) },
                                    onDecrementCart = { viewModel.decrementProductFromCart(product.id) },
                                    onToggleWishlist = { viewModel.toggleWishlist(product.id) }
                                )
                            }
                        }
                        if (rowProducts.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Load more pagination button
                if (selectedLiteCategoryId == null && state.catalogPage < state.catalogTotalPages) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.loadMoreProducts() },
                                enabled = !state.isLoadingMoreProducts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("lite_load_more_button")
                            ) {
                                if (state.isLoadingMoreProducts) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Loading more...")
                                } else {
                                    Text("Load More Products")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Subtle Lite / Full View Switcher Footer
        item {
            Card(
                shape = RoundedCornerShape(WorgRadius.lg),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("lite_mode_footer_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lite view is ON",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Faster loading & lower data usage",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { viewModel.toggleLiteMode(false) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("switch_to_full_store_button")
                    ) {
                        Text(
                            text = "Full View",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = WooPurple
                        )
                    }
                }
            }
        }
    }
}
