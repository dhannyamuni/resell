package `in`.org.worg.cart.ui.screens.catalog

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.ui.components.catalog.ProductCard
import `in`.org.worg.cart.ui.components.shared.EmptyStateView
import `in`.org.worg.cart.ui.components.shared.ErrorStateView
import `in`.org.worg.cart.ui.components.shared.OfflineCatalogBanner
import `in`.org.worg.cart.ui.components.shared.ProductGridSkeleton
import `in`.org.worg.cart.ui.components.shared.WorgRadius
import `in`.org.worg.cart.ui.components.shared.WorgSpacing
import `in`.org.worg.cart.ui.viewmodel.WooCommerceUiState
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var localQuery by remember(state.searchQuery) { mutableStateOf(state.searchQuery) }

    // Instant debounced search
    LaunchedEffect(localQuery) {
        delay(220)
        if (localQuery != state.searchQuery) {
            viewModel.setSearchQuery(localQuery)
        }
    }

    val priceOptions = remember {
        listOf(
            "ALL" to "Any Price",
            "UNDER_500" to "Under ₹500",
            "500_1000" to "₹500–₹1K",
            "1000_2500" to "₹1K–₹2.5K",
            "ABOVE_2500" to "₹2.5K+"
        )
    }

    val sortOptions = remember {
        listOf(
            "FEATURED" to "Featured",
            "PRICE_LOW" to "Price: Low–High",
            "PRICE_HIGH" to "Price: High–Low",
            "RATING" to "Top Rated",
            "DISCOUNT" to "Biggest Savings"
        )
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refreshStoreData() },
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.isCatalogStale) {
                OfflineCatalogBanner(onRetry = { viewModel.refreshStoreData() })
            }

            // Search & Filter Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WorgSpacing.lg, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = localQuery,
                    onValueChange = { localQuery = it },
                    placeholder = {
                        Text(
                            text = "Search kurtis, watches, bags...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (localQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    localQuery = ""
                                    viewModel.setSearchQuery("")
                                }
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            viewModel.setSearchQuery(localQuery)
                            viewModel.addRecentSearch(localQuery)
                            keyboard?.hide()
                        }
                    ),
                    shape = RoundedCornerShape(WorgRadius.md),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_field")
                )

                // Recent searches
                if (state.recentSearches.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        state.recentSearches.forEach { term ->
                            AssistChip(
                                onClick = {
                                    localQuery = term
                                    viewModel.setSearchQuery(term)
                                },
                                label = { Text(term, fontSize = 11.sp, maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                shape = RoundedCornerShape(WorgRadius.sm)
                            )
                        }
                        TextButton(onClick = { viewModel.clearRecentSearches() }) {
                            Text("Clear", fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isAllSelected = state.selectedCategory == null
                    FilterChip(
                        selected = isAllSelected,
                        onClick = { viewModel.filterByCategory(null) },
                        label = { Text("All", fontSize = 12.sp, maxLines = 1) },
                        shape = RoundedCornerShape(WorgRadius.sm),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("filter_chip_all")
                    )

                    state.categories.forEach { category ->
                        val isSelected = state.selectedCategory?.id == category.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.filterByCategory(if (isSelected) null else category) },
                            label = { Text(category.cleanName, fontSize = 12.sp, maxLines = 1) },
                            shape = RoundedCornerShape(WorgRadius.sm),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("filter_chip_${category.slug}")
                        )
                    }
                }

                // Secondary filter row: In stock, Price Range, Sort
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.inStockOnly,
                        onClick = { viewModel.setInStockOnly(!state.inStockOnly) },
                        label = { Text("In Stock", fontSize = 11.sp, maxLines = 1) },
                        shape = RoundedCornerShape(WorgRadius.sm),
                        modifier = Modifier.testTag("filter_chip_in_stock")
                    )

                    priceOptions.forEach { (key, label) ->
                        val selected = state.selectedPriceRange == key
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setPriceRange(if (selected && key != "ALL") "ALL" else key) },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            shape = RoundedCornerShape(WorgRadius.sm),
                            modifier = Modifier.testTag("price_chip_${key.lowercase()}")
                        )
                    }
                }

                // Sort chips + result count
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.filteredProducts.size} items",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    sortOptions.forEach { (key, label) ->
                        val selected = state.sortOption == key
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setSortOption(key) },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            shape = RoundedCornerShape(WorgRadius.sm),
                            modifier = Modifier.testTag("sort_chip_${key.lowercase()}")
                        )
                    }
                }
            }

            // Body states
            when {
                state.isLoading && state.allProducts.isEmpty() -> {
                    ProductGridSkeleton(rowCount = 3)
                }

                state.catalogError != null && state.allProducts.isEmpty() -> {
                    ErrorStateView(
                        message = state.catalogError,
                        onRetry = { viewModel.retryLoadStoreData() },
                        testTag = "explore_error_state"
                    )
                }

                state.filteredProducts.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Default.SearchOff,
                        title = "No matching products",
                        message = "Try adjusting your search keywords, price range, or category filters.",
                        actionLabel = "Reset Filters",
                        onAction = {
                            localQuery = ""
                            viewModel.resetExploreFilters()
                        },
                        testTag = "explore_empty_state"
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("explore_grid")
                    ) {
                        items(state.filteredProducts, key = { it.id }) { product ->
                            val qtyInCart = state.cartItems
                                .filter { it.product.id == product.id }
                                .sumOf { it.quantity }
                            val resellerItem = state.resellerCatalog.firstOrNull { it.product.id == product.id }
                            ProductCard(
                                product = product,
                                isWishlisted = state.wishlistIds.contains(product.id),
                                cartQuantity = qtyInCart,
                                isReseller = state.currentCustomer.hasResellerCapability,
                                resellerSellingPrice = resellerItem?.customSellingPrice,
                                isLiteMode = state.isLiteMode,
                                onClick = {
                                    if (localQuery.isNotBlank()) viewModel.addRecentSearch(localQuery)
                                    viewModel.selectProduct(product)
                                },
                                onAddToCart = { viewModel.addToCart(product) },
                                onDecrementCart = { viewModel.decrementProductFromCart(product.id) },
                                onToggleWishlist = { viewModel.toggleWishlist(product.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
