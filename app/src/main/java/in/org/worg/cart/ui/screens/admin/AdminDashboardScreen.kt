package `in`.org.worg.cart.ui.screens.admin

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.AdminMarketplaceConfig
import `in`.org.worg.cart.data.model.ResellerApplication
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooVendor
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    currentCustomer: WooCustomer,
    vendors: List<WooVendor>,
    resellerApplications: List<ResellerApplication>,
    orders: List<WooOrder>,
    adminConfig: AdminMarketplaceConfig,
    onClose: () -> Unit,
    onUpdateResellerStatus: (id: String, newStatus: String) -> Unit,
    onUpdateVendorStatus: (vendorId: Int, isApproved: Boolean) -> Unit,
    onUpdateConfig: (AdminMarketplaceConfig) -> Unit,
    onSwitchUserRole: (String) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Resellers, 2: Vendors, 3: Settings & Roles

    var commissionInput by remember { mutableStateOf(adminConfig.defaultVendorCommissionPercent.toInt().toString()) }
    var minMarkupInput by remember { mutableStateOf(adminConfig.minimumResellerMarkupPercent.toInt().toString()) }
    var autoApproveResellers by remember { mutableStateOf(adminConfig.autoApproveResellers) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("admin_dashboard_screen")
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Marketplace Admin Console",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = WooPurple
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFC2185B).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "SUPERADMIN",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC2185B),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "WooCommerce & Mercado Pro Central Management",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        }

        // TABS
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
                text = { Text("Resellers (${resellerApplications.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Vendors (${vendors.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Settings & Roles", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                // ==================== 0. OVERVIEW ====================
                0 -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminMetricCard(
                                    title = "Total Vendors",
                                    value = "${vendors.size} Registered",
                                    subtitle = "${vendors.count { it.isApproved }} Active Stores",
                                    icon = Icons.Default.Store,
                                    color = WooPurple,
                                    modifier = Modifier.weight(1f)
                                )
                                AdminMetricCard(
                                    title = "Reseller Applications",
                                    value = "${resellerApplications.size} Applicants",
                                    subtitle = "${resellerApplications.count { it.status == "pending" }} Pending Approval",
                                    icon = Icons.Default.Groups,
                                    color = Color(0xFFE65100),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val totalRevenue = orders.sumOf { it.total }
                                AdminMetricCard(
                                    title = "Marketplace GMV",
                                    value = "₹${totalRevenue.toInt()}",
                                    subtitle = "${orders.size} Total Orders",
                                    icon = Icons.Default.TrendingUp,
                                    color = Color(0xFF2E7D32),
                                    modifier = Modifier.weight(1f)
                                )
                                AdminMetricCard(
                                    title = "Platform Commission",
                                    value = "${adminConfig.defaultVendorCommissionPercent.toInt()}%",
                                    subtitle = "Default Vendor Cut",
                                    icon = Icons.Default.AttachMoney,
                                    color = Color(0xFF1565C0),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Role Switcher Demo Card (Requirement: Test & manage Customer, Reseller, Vendor, Administrator)
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, WooPurple.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Active User Role Simulator", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WooPurple)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Current Account Role: ${currentCustomer.role.uppercase()} (${currentCustomer.fullName})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("customer", "reseller", "vendor", "administrator").forEach { roleName ->
                                        val isCurrent = currentCustomer.role.equals(roleName, ignoreCase = true)
                                        Button(
                                            onClick = { onSwitchUserRole(roleName) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isCurrent) WooPurple else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier.weight(1f).height(34.dp)
                                        ) {
                                            Text(
                                                text = roleName.take(5).uppercase(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 1. RESELLERS ====================
                1 -> {
                    item {
                        Text("Reseller Registrations & Approvals", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    items(resellerApplications, key = { it.id }) { app ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(app.businessOrChannelName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${app.fullName} • ${app.phone}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = when (app.status) {
                                            "approved" -> Color(0xFFE8F5E9)
                                            "rejected" -> Color(0xFFFFEBEE)
                                            else -> Color(0xFFFFF3E0)
                                        }
                                    ) {
                                        Text(
                                            text = app.status.uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (app.status) {
                                                "approved" -> Color(0xFF2E7D32)
                                                "rejected" -> Color(0xFFC62828)
                                                else -> Color(0xFFE65100)
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Email: ${app.email}", fontSize = 11.sp)
                                Text("Payout UPI/Account: ${app.bankAccountOrUpi}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Social Link: ${app.socialProfileLink}", fontSize = 11.sp, color = WooPurple)

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (app.status != "approved") {
                                        Button(
                                            onClick = { onUpdateResellerStatus(app.id, "approved") },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Approve Reseller", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    if (app.status != "rejected") {
                                        OutlinedButton(
                                            onClick = { onUpdateResellerStatus(app.id, "rejected") },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Reject", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 2. VENDORS ====================
                2 -> {
                    item {
                        Text("Mercado Pro Multi-Vendor Stores", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    items(vendors, key = { it.id }) { vendor ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(vendor.storeName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Owner: ${vendor.ownerName} • ${vendor.phone}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (vendor.isApproved) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                    ) {
                                        Text(
                                            text = if (vendor.isApproved) "ACTIVE" else "SUSPENDED",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (vendor.isApproved) Color(0xFF2E7D32) else Color(0xFFC62828),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Email: ${vendor.email}", fontSize = 11.sp)
                                Text("Total Sales: ${vendor.formattedSales}  •  Orders: ${vendor.totalOrders}", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text("Commission Rate: ${(vendor.commissionRate * 100).toInt()}%", fontSize = 11.sp, color = WooPurple)

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = { onUpdateVendorStatus(vendor.id, !vendor.isApproved) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (vendor.isApproved) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(
                                            text = if (vendor.isApproved) "Suspend Store" else "Activate Store",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 3. SETTINGS & COMMISSIONS ====================
                3 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Platform Rules & Commissions", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = commissionInput,
                                    onValueChange = { commissionInput = it },
                                    label = { Text("Default Vendor Commission (%)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = minMarkupInput,
                                    onValueChange = { minMarkupInput = it },
                                    label = { Text("Minimum Reseller Markup (%)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Auto-Approve Resellers", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("Grant instant reseller access on registration", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = autoApproveResellers,
                                        onCheckedChange = { autoApproveResellers = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = WooPurple)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        val commission = commissionInput.toDoubleOrNull() ?: 15.0
                                        val markup = minMarkupInput.toDoubleOrNull() ?: 5.0
                                        onUpdateConfig(
                                            adminConfig.copy(
                                                defaultVendorCommissionPercent = commission,
                                                minimumResellerMarkupPercent = markup,
                                                autoApproveResellers = autoApproveResellers
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Text("Save Configuration", fontWeight = FontWeight.Bold)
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
private fun AdminMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
            Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        }
    }
}
