package `in`.org.worg.cart.ui.screens.reseller

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.ResellerCatalogItem
import `in`.org.worg.cart.data.model.ResellerPayoutEntry
import `in`.org.worg.cart.data.model.ResellerProfile
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.ui.components.reseller.ShareToEarnSheet
import `in`.org.worg.cart.ui.components.shared.EmptyStateView
import `in`.org.worg.cart.ui.components.shared.OrdersListSkeleton
import `in`.org.worg.cart.ui.components.shared.WorgRadius
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.util.ResellerMediaHelper
import `in`.org.worg.cart.util.formatInr

private val ORDER_FILTER_TABS = listOf("All", "Pending", "Shipped", "Delivered", "Returned/Cancelled")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResellerDashboardScreen(
    profile: ResellerProfile,
    catalog: List<ResellerCatalogItem>,
    marketplaceProducts: List<WooProduct>,
    orders: List<WooOrder>,
    onClose: () -> Unit,
    onUpdateCatalogPrice: (product: WooProduct, newSellingPrice: Double) -> Unit,
    onRemoveFromCatalog: (productId: Int) -> Unit,
    onAddToCart: (WooProduct) -> Unit,
    onBrowseShop: () -> Unit = onClose,
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Catalog, 2: Orders, 3: Payouts
    var selectedOrderFilter by remember { mutableStateOf("All") }
    var showPriceEditDialog by remember { mutableStateOf<ResellerCatalogItem?>(null) }
    var showBrowseAddDialog by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<Pair<WooProduct, Double?>?>(null) }

    val context = LocalContext.current

    val filteredOrders = remember(orders, selectedOrderFilter) {
        when (selectedOrderFilter) {
            "Pending" -> orders.filter { it.status.lowercase() in listOf("pending", "processing", "on-hold") }
            "Shipped" -> orders.filter { it.status.lowercase() in listOf("shipped", "in-transit", "out-for-delivery") }
            "Delivered" -> orders.filter { it.status.lowercase() in listOf("completed", "delivered") }
            "Returned/Cancelled" -> orders.filter { it.status.lowercase() in listOf("cancelled", "refunded", "returned", "failed") || it.refundRequested }
            else -> orders
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .testTag("reseller_dashboard_screen")
    ) {
        // TOP APP BAR
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Reseller Dashboard",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = WooPurple,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = WooSuccessGreen.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (profile.isApproved) "APPROVED" else profile.applicationStatus.uppercase(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WooSuccessGreen,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${profile.businessName} • ID: ${profile.resellerId}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        }

        // PRIMARY TABS
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = WooPurple,
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("Overview", "Catalog", "Orders", "Payouts").forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("reseller_tab_${title.lowercase()}")
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading && orders.isEmpty() && catalog.isEmpty()) {
                    item { OrdersListSkeleton(count = 4) }
                } else {
                    when (selectedTab) {
                        // ==================== 0. OVERVIEW ====================
                        0 -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MetricCard(
                                            title = "Total Orders",
                                            value = if (profile.totalOrders > 0) "${profile.totalOrders}" else "${orders.size}",
                                            icon = Icons.Default.LocalMall,
                                            color = Color(0xFF1565C0),
                                            modifier = Modifier.weight(1f)
                                        )
                                        MetricCard(
                                            title = "Pending Margin",
                                            value = formatInr(profile.pendingBalance),
                                            icon = Icons.Default.PendingActions,
                                            color = Color(0xFFE65100),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MetricCard(
                                            title = "Available to Payout",
                                            value = formatInr(profile.availableBalance),
                                            icon = Icons.Default.MonetizationOn,
                                            color = WooPurple,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MetricCard(
                                            title = "Total Paid Out",
                                            value = formatInr(profile.totalPaidOut),
                                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                                            color = Color(0xFF2E7D32),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            item {
                                Card(
                                    shape = RoundedCornerShape(WorgRadius.lg),
                                    colors = CardDefaults.cardColors(containerColor = WooPurple.copy(alpha = 0.08f)),
                                    border = BorderStroke(1.dp, WooPurple.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "How Your Margin Payout Works",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = WooPurple
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "1. Share products with your custom selling price.\n2. Place dropship orders with your end customer's address & optional sender name.\n3. Pending margin moves to Available after delivery & return window.",
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onBrowseShop,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("reseller_browse_shop_btn")
                                    ) {
                                        Text("Browse Products", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { showBrowseAddDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("add_products_to_reseller_catalog_btn")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add to Catalog", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // ==================== 1. CATALOG & PRICING ====================
                        1 -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Your Resale Catalog (${catalog.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Button(
                                        onClick = { showBrowseAddDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (catalog.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Default.Share,
                                        title = "Share your first product to earn your first margin",
                                        message = "Browse the catalog, set your selling price, and share directly on WhatsApp.",
                                        actionLabel = "Explore Shop",
                                        onAction = onBrowseShop,
                                        testTag = "reseller_catalog_empty_state"
                                    )
                                }
                            } else {
                                items(catalog, key = { it.product.id }) { item ->
                                    val cost = item.product.resellerPrice ?: item.wholesaleCost
                                    val profit = ResellerMediaHelper.calculateResellerMargin(cost, item.customSellingPrice)
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("reseller_catalog_item_${item.product.id}")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                                AsyncImage(
                                                    model = item.product.mainImageUrl,
                                                    contentDescription = item.product.cleanName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(68.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.product.cleanName,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = "Reseller Cost: ${formatInr(cost)}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = "Customer Price: ${formatInr(item.customSellingPrice)}",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = WooPurple
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFE8F5E9)) {
                                                            Text(
                                                                text = "Earn ${formatInr(profit)}",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF2E7D32),
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))
                                            Spacer(modifier = Modifier.height(4.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row {
                                                    IconButton(onClick = { showPriceEditDialog = item }) {
                                                        Icon(Icons.Default.Edit, contentDescription = "Edit Price", tint = WooPurple)
                                                    }
                                                    IconButton(onClick = { shareTarget = item.product to item.customSellingPrice }) {
                                                        Icon(Icons.Default.Share, contentDescription = "Share to Earn", tint = Color(0xFF16A34A))
                                                    }
                                                    IconButton(onClick = { onRemoveFromCatalog(item.product.id) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                                    }
                                                }

                                                Button(
                                                    onClick = { onAddToCart(item.product) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Order", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ==================== 2. ORDERS ====================
                        2 -> {
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("reseller_order_filter_chips")
                                ) {
                                    items(ORDER_FILTER_TABS) { tab ->
                                        val selected = selectedOrderFilter == tab
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedOrderFilter = tab },
                                            label = { Text(tab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = WooPurple,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                            }

                            if (filteredOrders.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Default.LocalMall,
                                        title = if (orders.isEmpty()) "Share your first product to earn your first margin" else "No orders in '$selectedOrderFilter'",
                                        message = if (orders.isEmpty()) {
                                            "When you place a dropship order for a customer, it will appear right here with live margin tracking."
                                        } else {
                                            "Switch filters to see orders in other stages."
                                        },
                                        actionLabel = if (orders.isEmpty()) "Browse Shop" else "Show All",
                                        onAction = {
                                            if (orders.isEmpty()) onBrowseShop() else selectedOrderFilter = "All"
                                        },
                                        testTag = "reseller_orders_empty_state"
                                    )
                                }
                            } else {
                                items(filteredOrders, key = { it.id }) { order ->
                                    ResellerOrderCard(
                                        order = order,
                                        onCopyTracking = { trackingId ->
                                            ResellerMediaHelper.copyToClipboard(
                                                context = context,
                                                text = trackingId,
                                                toastMessage = "Tracking ID copied: $trackingId"
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // ==================== 3. PAYOUTS & SETTINGS ====================
                        3 -> {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth().testTag("reseller_payout_settings_card")
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = WooPurple, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Payout Settings (Read-only)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                        Text(
                                            text = profile.payoutMethodSummary?.ifBlank { null }
                                                ?: "Verified payout destination on file (contact support to change)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Pending (return window)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(formatInr(profile.pendingBalance), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Available to Payout", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(formatInr(profile.availableBalance), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = WooSuccessGreen)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Total Paid Out", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(formatInr(profile.totalPaidOut), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Payout History",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }

                            if (profile.payouts.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Default.MonetizationOn,
                                        title = "No payouts yet",
                                        message = "Completed reseller order margins are automatically settled to your verified UPI or bank account.",
                                        actionLabel = "Browse Shop",
                                        onAction = onBrowseShop,
                                        testTag = "reseller_payouts_empty_state"
                                    )
                                }
                            } else {
                                items(profile.payouts, key = { it.id }) { payout ->
                                    PayoutHistoryRow(payout = payout)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Reseller Price Dialog
    showPriceEditDialog?.let { item ->
        val cost = item.product.resellerPrice ?: item.wholesaleCost
        var inputPrice by remember(item.product.id) { mutableStateOf(item.customSellingPrice.toInt().toString()) }
        val parsed = inputPrice.toDoubleOrNull() ?: 0.0
        val error = ResellerMediaHelper.validateResellerPrice(cost, parsed)

        AlertDialog(
            onDismissRequest = { showPriceEditDialog = null },
            modifier = Modifier.imePadding(),
            title = { Text("Edit Selling Price", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.product.cleanName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Reseller Cost: ${formatInr(cost)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    OutlinedTextField(
                        value = inputPrice,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) inputPrice = it },
                        label = { Text("Your Customer Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = error != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = error ?: "Net Profit: +${formatInr(ResellerMediaHelper.calculateResellerMargin(cost, parsed))} / item",
                        color = if (error != null) MaterialTheme.colorScheme.error else WooSuccessGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = error == null,
                    onClick = {
                        onUpdateCatalogPrice(item.product, parsed)
                        showPriceEditDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Save Price")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPriceEditDialog = null }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    // Browse and Add Marketplace Products Dialog
    if (showBrowseAddDialog) {
        AlertDialog(
            onDismissRequest = { showBrowseAddDialog = false },
            modifier = Modifier.imePadding(),
            title = { Text("Add Products to Resale Catalog", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(marketplaceProducts, key = { it.id }) { product ->
                        val inCatalog = catalog.any { it.product.id == product.id }
                        val cost = product.resellerPrice ?: product.price
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsyncImage(
                                        model = product.mainImageUrl,
                                        contentDescription = product.cleanName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(product.cleanName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Reseller: ${formatInr(cost)}", fontSize = 11.sp, color = WooPurple)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (inCatalog) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Added", tint = WooSuccessGreen)
                                } else {
                                    Button(
                                        onClick = {
                                            val defaultSell = (cost + 200.0)
                                            onUpdateCatalogPrice(product, defaultSell)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showBrowseAddDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Done")
                }
            }
        )
    }

    shareTarget?.let { (product, customPrice) ->
        ShareToEarnSheet(
            product = product,
            customSellingPrice = customPrice,
            onDismiss = { shareTarget = null }
        )
    }
}

@Composable
private fun ResellerOrderCard(
    order: WooOrder,
    onCopyTracking: (String) -> Unit
) {
    val firstLine = order.lineItems.firstOrNull()
    val endCustomer = "${order.shipping.firstName} ${order.shipping.lastName}".trim().ifBlank { "Customer" }
    val margin = order.resellerMargin ?: order.lineItems.sumOf { it.resellerProfit ?: 0.0 }
    val statusColor = Color(order.statusBadgeColorHex)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().testTag("reseller_order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                if (!firstLine?.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = firstLine?.imageUrl,
                        contentDescription = firstLine?.cleanName ?: "Order product",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Order ${order.number}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.14f)) {
                            Text(
                                text = order.status.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Customer: $endCustomer • ${order.shipping.city}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Order Total: ${formatInr(order.total)}  •  Margin: +${formatInr(margin)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WooSuccessGreen
                    )
                }
            }

            if (!order.trackingNumber.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onCopyTracking(order.trackingNumber) }
                        .testTag("copy_tracking_${order.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tracking: ${order.trackingNumber}${order.trackingCarrier?.let { " ($it)" }.orEmpty()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy tracking ID", tint = WooPurple, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutHistoryRow(payout: ResellerPayoutEntry) {
    val badgeColor = when (payout.status.lowercase()) {
        "paid", "completed" -> WooSuccessGreen
        "failed", "rejected" -> MaterialTheme.colorScheme.error
        else -> Color(0xFFE65100)
    }
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("payout_row_${payout.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(formatInr(payout.amount), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("${payout.date} • ${payout.destination}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (payout.referenceId.isNotBlank()) {
                    Text("Ref: ${payout.referenceId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.14f)) {
                Text(
                    text = payout.status.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Surface(
                shape = CircleShape,
                color = color.copy(alpha = 0.12f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
        }
    }
}
