package `in`.org.worg.cart.ui.screens.vendor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.data.model.WooVendor
import `in`.org.worg.cart.data.model.WooWithdrawalRequest
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooStarYellow
import `in`.org.worg.cart.ui.theme.WooSuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorDashboardScreen(
    vendor: WooVendor,
    products: List<WooProduct>,
    orders: List<WooOrder>,
    withdrawals: List<WooWithdrawalRequest>,
    onClose: () -> Unit,
    onUpdateStore: (WooVendor) -> Unit,
    onAddProduct: (name: String, price: Double, regularPrice: Double, category: String, desc: String, imageUrl: String) -> Unit,
    onUpdateOrderStatus: (orderId: Int, newStatus: String) -> Unit,
    onRequestWithdrawal: (amount: Double, method: String) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Products, 2: Orders, 3: Payouts
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showWithdrawalDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val vendorProducts = products.filter { it.vendorId == vendor.id || (vendor.id == 101 && it.id in listOf(1572, 1560)) }
    val vendorOrders = orders.filter { order ->
        order.lineItems.any { line -> vendorProducts.any { vp -> vp.id == line.productId } }
    }.ifEmpty { orders }

    // Modals
    if (showAddProductDialog) {
        AddProductDialog(
            onDismiss = { showAddProductDialog = false },
            onAdd = { name, price, regPrice, cat, desc, img ->
                onAddProduct(name, price, regPrice, cat, desc, img)
                showAddProductDialog = false
            }
        )
    }

    if (showWithdrawalDialog) {
        WithdrawalRequestDialog(
            availableBalance = vendor.availableBalance,
            bankDetails = "${vendor.bankName} (${vendor.accountNumber})",
            onDismiss = { showWithdrawalDialog = false },
            onSubmit = { amount, method ->
                onRequestWithdrawal(amount, method)
                showWithdrawalDialog = false
            }
        )
    }

    if (showEditProfileDialog) {
        EditVendorStoreDialog(
            vendor = vendor,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onUpdateStore(updated)
                showEditProfileDialog = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("vendor_dashboard_screen")
    ) {
        // App Bar / Top Navigation
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = vendor.storeName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Mercado Pro Vendor Merchant Portal",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close Dashboard")
                }
            }
        }

        // Pending Admin Approval Banner
        if (!vendor.isApproved) {
            Surface(
                color = Color(0xFFFFF3E0),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Application Status: Pending Administrator Approval",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "Your store details are under review by worg.org.in administration. Products and orders will become publicly active once approved.",
                            fontSize = 11.sp,
                            color = Color(0xFF5D4037)
                        )
                    }
                }
            }
        }

        // Tab Navigation
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = WooPurple,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Overview", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Products", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Orders", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Payouts", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedTab) {
                // ==================== 0. OVERVIEW & STORE PROFILE ====================
                0 -> {
                    item {
                        // KPI Cards Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                title = "Gross Sales",
                                value = vendor.formattedSales,
                                subtitle = "Lifetime revenue",
                                icon = Icons.Default.MonetizationOn,
                                color = WooPurple,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Total Orders",
                                value = "${vendor.totalOrders}",
                                subtitle = "Fulfilled units",
                                icon = Icons.Default.Receipt,
                                color = Color(0xFF0288D1),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                title = "Available Balance",
                                value = vendor.formattedAvailableBalance,
                                subtitle = "Ready for payout",
                                icon = Icons.Default.AccountBalance,
                                color = WooSuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Store Rating",
                                value = "${vendor.rating} ★",
                                subtitle = "${vendor.reviewCount} customer reviews",
                                icon = Icons.Default.Star,
                                color = WooStarYellow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        // Store Profile Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Store Profile", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    IconButton(onClick = { showEditProfileDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = WooPurple, modifier = Modifier.size(18.dp))
                                    }
                                }

                                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = vendor.avatarUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(vendor.storeName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Owner: ${vendor.ownerName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Email: ${vendor.email} • ${vendor.phone}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(vendor.bio, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)

                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("Compliance & Settlement", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = WooPurple)
                                        Text("Tax ID: ${vendor.businessInfo}", fontSize = 10.sp)
                                        Text("Bank: ${vendor.bankName} • ${vendor.accountNumber}", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 1. PRODUCTS & INVENTORY ====================
                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Products Catalog (${vendorProducts.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Button(
                                onClick = { showAddProductDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Product", fontSize = 12.sp)
                            }
                        }
                    }

                    if (vendorProducts.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Inventory, contentDescription = null, tint = WooPurple, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No Products Added Yet", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Tap 'Add Product' above to list your first inventory item.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        items(vendorProducts) { product ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = product.mainImageUrl,
                                        contentDescription = product.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(product.cleanName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(product.formattedPrice, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WooPurple)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (product.isInStock) WooSuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = if (product.isInStock) "In Stock" else "Out of Stock",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (product.isInStock) WooSuccessGreen else MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text("SKU: WC-${product.id} • Rating: ${product.averageRating} ★", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 2. ORDERS & FULFILLMENT ====================
                2 -> {
                    item {
                        Text(
                            text = "Merchant Orders (${vendorOrders.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    items(vendorOrders) { order ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Order ${order.number}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Buyer: ${order.shipping.firstName} ${order.shipping.lastName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(order.statusBadgeColorHex).copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = order.status.uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = Color(order.statusBadgeColorHex),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(8.dp))

                                // Line items
                                order.lineItems.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${item.quantity}× ${item.cleanName}", fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                        Text(item.formattedTotal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Shipping details & Status changer
                                Text(
                                    text = "Deliver To: ${order.shipping.address1}, ${order.shipping.city} ${order.shipping.postcode}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (order.status != "processing") {
                                        OutlinedButton(
                                            onClick = { onUpdateOrderStatus(order.id, "processing") },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Set Processing", fontSize = 10.sp)
                                        }
                                    }
                                    if (order.status != "completed") {
                                        Button(
                                            onClick = { onUpdateOrderStatus(order.id, "completed") },
                                            colors = ButtonDefaults.buttonColors(containerColor = WooSuccessGreen),
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Mark Shipped", fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 3. PAYOUTS & COMMISSIONS ====================
                3 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Commissions & Net Earnings", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Under Mercado Pro terms, WorgCart retains a 15% platform commission on settled orders. Net proceeds are deposited directly to your registered bank account.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Gross Volume", fontSize = 12.sp)
                                    Text(vendor.formattedSales, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Marketplace Commission (15%)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("-₹${(vendor.totalSales * 0.15).toInt()}", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Pending Clearance", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(vendor.formattedPendingBalance, fontSize = 12.sp, color = Color(0xFFFFA000))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Available for Withdrawal", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(vendor.formattedAvailableBalance, fontWeight = FontWeight.Black, fontSize = 16.sp, color = WooSuccessGreen)
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = { showWithdrawalDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Request Payout / Withdrawal", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Text("Withdrawal History", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    if (withdrawals.isEmpty()) {
                        item {
                            Text("No past withdrawal requests.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(withdrawals) { req ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(req.id, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${req.date} • ${req.paymentMethod}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(req.formattedAmount, fontWeight = FontWeight.Black, fontSize = 14.sp, color = WooPurple)
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (req.status == "Paid") WooSuccessGreen.copy(alpha = 0.15f) else Color(0xFFFFA000).copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = req.status,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (req.status == "Paid") WooSuccessGreen else Color(0xFFFFA000),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = CircleShape,
                    color = color.copy(alpha = 0.15f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 18.sp, color = color)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AddProductDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, price: Double, regPrice: Double, cat: String, desc: String, img: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var regPriceStr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Dresses & Tops") }
    var desc by remember { mutableStateOf("") }
    var imgUrl by remember { mutableStateOf("https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=800&q=80") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Store Product", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (errorText != null) {
                    Text(errorText ?: "", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Sale Price (₹)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = regPriceStr,
                        onValueChange = { regPriceStr = it },
                        label = { Text("Regular Price (₹)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceStr.toDoubleOrNull()
                    val rp = regPriceStr.toDoubleOrNull() ?: (p ?: 0.0)
                    if (name.isBlank()) {
                        errorText = "Enter product name"
                    } else if (p == null || p <= 0) {
                        errorText = "Enter valid price"
                    } else {
                        onAdd(name, p, rp, category, desc, imgUrl)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple)
            ) {
                Text("Publish to Store")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun WithdrawalRequestDialog(
    availableBalance: Double,
    bankDetails: String,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: String) -> Unit
) {
    var amountStr by remember { mutableStateOf("5000") }
    var selectedMethod by remember { mutableStateOf("Bank NEFT / RTGS") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Merchant Payout", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Available Balance: ₹${availableBalance.toInt()}", fontWeight = FontWeight.Bold, color = WooSuccessGreen, fontSize = 14.sp)
                Text("Settlement Account: $bankDetails", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))

                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Withdrawal Amount (₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("Payout Method", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                listOf("Bank NEFT / RTGS", "UPI Direct Settlement").forEach { method ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { selectedMethod = method }
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selectedMethod == method) WooPurple else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(1.dp, WooPurple),
                            modifier = Modifier.size(14.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(method, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull()
                    if (amt == null || amt < 500) {
                        error = "Minimum withdrawal is ₹500"
                    } else if (amt > availableBalance) {
                        error = "Exceeds available balance"
                    } else {
                        onSubmit(amt, selectedMethod)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple)
            ) {
                Text("Confirm Payout")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditVendorStoreDialog(
    vendor: WooVendor,
    onDismiss: () -> Unit,
    onSave: (WooVendor) -> Unit
) {
    var storeName by remember { mutableStateOf(vendor.storeName) }
    var ownerName by remember { mutableStateOf(vendor.ownerName) }
    var bio by remember { mutableStateOf(vendor.bio) }
    var phone by remember { mutableStateOf(vendor.phone) }
    var address by remember { mutableStateOf(vendor.address) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Store Profile", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Store Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Store Contact") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Store Bio") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(vendor.copy(storeName = storeName, ownerName = ownerName, phone = phone, bio = bio, address = address))
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
