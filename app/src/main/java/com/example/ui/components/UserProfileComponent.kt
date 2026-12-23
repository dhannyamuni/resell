package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.WooCustomer
import com.example.data.model.WooOrder
import com.example.ui.theme.WooAccentOrange
import com.example.ui.theme.WooPurple
import com.example.ui.theme.WooPurpleDark
import com.example.ui.theme.WooStarYellow
import com.example.ui.theme.WooSuccessGreen

data class LinkedLoginMethod(
    val id: String,
    val name: String,
    val identifier: String,
    val isLinked: Boolean,
    val iconType: String,
    val isPrimary: Boolean = false
)

/**
 * A comprehensive User Profile UI Component that displays:
 * 1. Account Status (Verified, Customer ID, Cloud Sync with worg.org.in, Tier)
 * 2. Linked Login Methods (Google Account, Email/Password, Phone/SMS OTP, Biometrics)
 * 3. Order History (Filterable list of past orders with line items, status pills, and receipts)
 */
@Composable
fun UserProfileComponent(
    customer: WooCustomer,
    orders: List<WooOrder>,
    isBiometricsEnabled: Boolean = false,
    onToggleBiometrics: (Boolean) -> Unit = {},
    onConnectAccountClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSelectOrder: (WooOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedOrderFilter by remember { mutableStateOf("ALL") }
    var isGoogleLinked by remember(customer) { mutableStateOf(customer.isConnected) }
    var isEmailLinked by remember(customer) { mutableStateOf(customer.isConnected) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_profile_component"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // -------------------------------------------------------------
        // 1. ACCOUNT STATUS CARD
        // -------------------------------------------------------------
        Card(
            shape = RoundedCornerShape(22.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("account_status_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(WooPurpleDark, WooPurple)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                if (customer.avatarUrl.isNotBlank() && customer.isConnected) {
                                    AsyncImage(
                                        model = customer.avatarUrl,
                                        contentDescription = "User Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.VerifiedUser,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (customer.isConnected) customer.fullName else "Guest Shopper",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    if (customer.isConnected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Verified Account",
                                            tint = WooSuccessGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (customer.isConnected) customer.email else "Not logged in",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (customer.isConnected) Color.White.copy(alpha = 0.22f) else WooAccentOrange
                                ) {
                                    Text(
                                        text = if (customer.isConnected) "Customer ID: #${customer.id}" else "Guest Mode",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Connect / Switch button
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .clickable {
                                    if (customer.isConnected) onDisconnectClick() else onConnectAccountClick()
                                }
                                .testTag("account_status_action_btn")
                        ) {
                            Text(
                                text = if (customer.isConnected) "Disconnect" else "Sign In",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Account Status Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusIndicator(
                            icon = Icons.Default.CloudDone,
                            title = "Store Sync",
                            status = if (customer.isConnected) "worg.org.in (Active)" else "Offline",
                            tint = if (customer.isConnected) WooSuccessGreen else Color.LightGray
                        )
                        StatusIndicator(
                            icon = Icons.Default.VerifiedUser,
                            title = "Account Type",
                            status = if (customer.isGuest) "Guest" else customer.role.replaceFirstChar { it.uppercase() },
                            tint = Color.White
                        )
                        StatusIndicator(
                            icon = Icons.Default.Receipt,
                            title = "Total Orders",
                            status = "${orders.size} Placed",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 2. LINKED LOGIN METHODS
        // -------------------------------------------------------------
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("linked_login_methods_section")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = WooPurple.copy(alpha = 0.12f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Linked Login Methods",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Manage your authentication providers",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (customer.isGuest) WooAccentOrange.copy(alpha = 0.15f) else WooSuccessGreen.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (customer.isGuest) "Guest Mode" else "2 Methods Active",
                            color = if (customer.isGuest) WooAccentOrange else WooSuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Google Account (Google OAuth 2.0 / Credential Manager)
                LinkedMethodRow(
                    iconLabel = "G",
                    iconBgColor = Color(0xFF4285F4),
                    title = "Google Account",
                    subtitle = if (customer.isConnected && customer.email.isNotBlank()) customer.email else "Google OAuth 2.0 / Verified",
                    isLinked = isGoogleLinked,
                    isPrimary = true,
                    testTag = "linked_login_google",
                    onToggle = { isGoogleLinked = !isGoogleLinked }
                )

                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f), modifier = Modifier.padding(vertical = 8.dp))

                // Email & Password (WordPress Native Authentication)
                LinkedMethodRow(
                    imageVector = Icons.Default.Email,
                    iconBgColor = WooPurple,
                    title = "Email & Password",
                    subtitle = if (customer.isConnected && customer.email.isNotBlank()) customer.email else "WordPress Native Auth",
                    isLinked = isEmailLinked,
                    isPrimary = false,
                    testTag = "linked_login_email",
                    onToggle = { isEmailLinked = !isEmailLinked }
                )

                if (customer.isGuest) {
                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f), modifier = Modifier.padding(vertical = 8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WooPurple.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth().testTag("guest_mode_status_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Guest Access Mode",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = WooPurple
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "You are currently browsing as a guest. Sign in with Email or Continue with Google to save orders, manage addresses, and unlock Reseller or Vendor features.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onConnectAccountClick,
                                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(36.dp).testTag("guest_sign_in_action_btn")
                            ) {
                                Text("Sign In or Create Account", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 3. ORDER HISTORY
        // -------------------------------------------------------------
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("order_history_section")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = WooPurple.copy(alpha = 0.12f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Receipt, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Order History",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${orders.size} WooCommerce orders recorded",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Order Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", "PROCESSING", "COMPLETED", "ON-HOLD").forEach { filterKey ->
                        val isSelected = selectedOrderFilter == filterKey
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedOrderFilter = filterKey },
                            label = { Text(filterKey, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WooPurple,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("order_filter_${filterKey.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Orders List
                val filteredOrders = orders.filter { order ->
                    if (selectedOrderFilter == "ALL") true
                    else order.status.equals(selectedOrderFilter, ignoreCase = true)
                }

                if (filteredOrders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No orders found for '$selectedOrderFilter'",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredOrders.forEach { order ->
                            OrderItemRow(
                                order = order,
                                onClick = { onSelectOrder(order) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIndicator(
    icon: ImageVector,
    title: String,
    status: String,
    tint: Color
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(title, color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(status, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LinkedMethodRow(
    title: String,
    subtitle: String,
    isLinked: Boolean,
    isPrimary: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    iconLabel: String? = null,
    imageVector: ImageVector? = null,
    iconBgColor: Color = WooPurple
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBgColor,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (iconLabel != null) {
                        Text(iconLabel, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    } else if (imageVector != null) {
                        Icon(imageVector, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    if (isPrimary) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = WooPurple.copy(alpha = 0.12f)
                        ) {
                            Text("PRIMARY", color = WooPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                    }
                }
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isLinked) WooSuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.clickable(onClick = onToggle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLinked) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = WooSuccessGreen, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Linked", color = WooSuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text("Link", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun OrderItemRow(
    order: WooOrder,
    onClick: () -> Unit
) {
    val statusColor = Color(order.statusBadgeColorHex)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("profile_order_row_${order.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = order.number,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• ${order.dateCreated}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = order.status.uppercase(),
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Line items preview
            order.lineItems.forEach { item ->
                Text(
                    text = "• ${item.cleanName} (Qty: ${item.quantity})",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Paid: ${order.formattedTotal}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WooPurple
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View Receipt",
                        color = WooPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
