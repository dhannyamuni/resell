package `in`.org.worg.cart.ui.screens.account

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.ResellerProfile
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooPurpleDark
import `in`.org.worg.cart.ui.theme.WooStarYellow
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.ui.viewmodel.WooCommerceUiState
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel
import `in`.org.worg.cart.util.formatInr

/**
 * UserProfileScreen Component
 *
 * Displays:
 * 1. User avatar, name, email, account status tier, and verified authentication methods
 * 2. Navigation for Order History, Wishlist, and Address Settings
 * 3. Role-Based Conditional Sections:
 *    - RESELLER HUB: Visible ONLY if the authenticated user has Reseller capability (customer.isReseller)
 *    - VENDOR DASHBOARD: Visible ONLY if the authenticated user has Vendor capability (customer.isVendor)
 *    - CENTRAL ADMIN CONSOLE: Visible ONLY if the authenticated user has Administrator capability (customer.isAdmin)
 *    - Administrative or Reseller-specific sections are strictly HIDDEN from regular customers
 * 4. Account Settings: Notifications, Dark Theme, Language & Currency, Privacy Policy, and About WORGCART (with Rate App)
 * 5. Secure Logout / Switch Account
 */
@Composable
fun ProfileScreen(
    customer: WooCustomer,
    orderCount: Int = 0,
    wishlistCount: Int = 0,
    orders: List<WooOrder> = emptyList(),
    resellerProfile: ResellerProfile? = null,
    isNotificationsEnabled: Boolean = true,
    isDarkTheme: Boolean = false,
    isLiteMode: Boolean = true,
    onToggleNotifications: (Boolean) -> Unit = {},
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onToggleLiteMode: (Boolean) -> Unit = {},
    onNavigateToOrderHistory: () -> Unit = {},
    onNavigateToWishlist: () -> Unit = {},
    onNavigateToAddressSettings: () -> Unit = {},
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToChangePassword: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToResellerDashboard: () -> Unit = {},
    onNavigateToResellerRegistration: () -> Unit = {},
    onNavigateToVendorDashboard: () -> Unit = {},
    onNavigateToVendorRegistration: () -> Unit = {},
    onNavigateToAdminDashboard: () -> Unit = {},
    onSelectOrder: (WooOrder) -> Unit = {},
    onSignInClick: () -> Unit = {},
    onGoogleSignInClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var ratingStars by remember { mutableIntStateOf(5) }
    var selectedOrderFilter by remember { mutableStateOf("ALL") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("user_profile_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // -------------------------------------------------------------
        // 1. USER HERO PROFILE HEADER CARD (Avatar, Name, Email, Role)
        // -------------------------------------------------------------
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_profile_header_card")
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // User Avatar with Edit Badge
                        Box(contentAlignment = Alignment.BottomEnd) {
                            if (customer.avatarUrl.isNotBlank() && customer.isConnected) {
                                AsyncImage(
                                    model = customer.avatarUrl,
                                    contentDescription = "User Avatar for ${customer.fullName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .border(3.dp, Color.White, CircleShape)
                                        .testTag("user_avatar_image")
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .size(84.dp)
                                        .border(3.dp, Color.White, CircleShape)
                                        .testTag("user_avatar_placeholder")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (customer.isGuest) "G" else customer.fullName.take(2).uppercase().ifBlank { "WC" },
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Edit Avatar Pill
                            if (!customer.isGuest) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFE2060),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clickable { onNavigateToEditProfile() }
                                        .testTag("edit_avatar_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Profile Picture",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // User Full Name
                        Text(
                            text = if (customer.isGuest) "Guest Shopper" else customer.fullName.ifBlank { "Valued Customer" },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.testTag("user_name_text")
                        )

                        // User Email Address
                        Text(
                            text = if (customer.isGuest) "Browsing without account" else customer.email.ifBlank { "customer@worg.org.in" },
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.testTag("user_email_text")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Role & Account Status Badges
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${customer.role.uppercase()} ACCOUNT",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            if (customer.isConnected && !customer.isGuest) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "ID: #${customer.id}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF2E7D32).copy(alpha = 0.9f)
                                ) {
                                    Text(
                                        text = "VERIFIED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Authenticated Login Methods Status (Strictly Google & Email, no biometrics/SMS)
                        if (customer.isConnected && !customer.isGuest) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF4285F4),
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("G", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Google OAuth Active", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WordPress Email Auth", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // GUEST ACCESS BANNER (If user is in Guest Mode)
        // -------------------------------------------------------------
        if (customer.isGuest) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("guest_profile_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = WooPurple.copy(alpha = 0.12f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = WooPurple, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Guest Access Mode", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Sign in to save orders and access full account", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSignInClick,
                                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("guest_profile_signin_btn")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign In / Register", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onGoogleSignInClick,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("guest_profile_google_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF4285F4),
                                    modifier = Modifier.size(16.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("G", color = Color.White, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Google Login", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 2. PRIMARY ECOMMERCE NAVIGATION OPTIONS (Customer Features)
        // -------------------------------------------------------------
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("navigation_options_card")
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = "MY ACCOUNT DASHBOARD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WooPurple,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )

                    // 1. Order History
                    ProfileNavigationRow(
                        icon = Icons.Default.Receipt,
                        title = "Order History & Live Tracking",
                        subtitle = if (orderCount > 0) "$orderCount Orders Placed • Live AWB Tracking" else "Track and review your purchases",
                        iconBackground = Color(0xFF1E88E5),
                        badgeText = if (orderCount > 0) orderCount.toString() else null,
                        testTag = "nav_order_history",
                        onClick = onNavigateToOrderHistory
                    )

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // 2. Wishlist
                    ProfileNavigationRow(
                        icon = Icons.Default.Favorite,
                        title = "Wishlist & Saved Products",
                        subtitle = if (wishlistCount > 0) "$wishlistCount Saved items" else "View your saved favorites",
                        iconBackground = Color(0xFFE91E63),
                        badgeText = if (wishlistCount > 0) wishlistCount.toString() else null,
                        testTag = "nav_wishlist",
                        onClick = onNavigateToWishlist
                    )

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // 3. Address Settings
                    ProfileNavigationRow(
                        icon = Icons.Default.LocationOn,
                        title = "My Addresses (Billing & Shipping)",
                        subtitle = if (customer.shipping.address1.isNotBlank()) "${customer.shipping.address1}, ${customer.shipping.city}" else "Manage billing and delivery addresses",
                        iconBackground = Color(0xFF00897B),
                        testTag = "nav_address_settings",
                        onClick = onNavigateToAddressSettings
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // 3. ORDER HISTORY PREVIEW WITH STATUS FILTERS
        // -------------------------------------------------------------
        if (orders.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("profile_orders_section")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECENT ORDERS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WooPurple
                            )
                            Text(
                                text = "${orders.size} Total Orders",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Status filter chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("ALL", "PROCESSING", "COMPLETED", "ON-HOLD", "CANCELLED", "REFUNDED").forEach { filterKey ->
                                val isSelected = selectedOrderFilter.equals(filterKey, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedOrderFilter = filterKey },
                                    label = { Text(filterKey, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WooPurple,
                                        selectedLabelColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val filteredOrders = orders.filter { order ->
                            if (selectedOrderFilter.equals("ALL", ignoreCase = true)) true
                            else order.status.equals(selectedOrderFilter, ignoreCase = true)
                        }

                        if (filteredOrders.isEmpty()) {
                            Text(
                                text = "No orders with status '$selectedOrderFilter'",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                filteredOrders.take(3).forEach { order ->
                                    val statusColor = Color(order.statusBadgeColorHex)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectOrder(order) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(order.number, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(
                                                    text = "${order.dateCreated} • ${order.lineItems.size} items",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = statusColor.copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = order.status.uppercase(),
                                                        color = statusColor,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(formatInr(order.total), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = WooPurple)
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

        // =========================================================================
        // 4. ROLE-GATED RESELLER SECTION
        // Visible ONLY if authenticated user has verified Reseller capability
        // Strictly HIDDEN from regular customers and guests
        // =========================================================================
        if (customer.hasResellerCapability) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("reseller_portal_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "RESELLER HUB",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFE8F5E9)
                            ) {
                                Text(
                                    text = "Profit Margin Active",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Set custom reseller selling prices, calculate earnings, and manage your profit margin catalog for direct customer orders.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onNavigateToResellerDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_reseller_dashboard_button")
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Reseller Dashboard", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        if (resellerProfile != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Available Profit Balance:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(resellerProfile.formattedAvailableBalance, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32))
                            }
                        }
                    }
                }
            }
        } else if (customer.isCustomer && !customer.isGuest) {
            val appStatus = when {
                customer.isResellerPending -> "pending"
                resellerProfile?.applicationStatus.equals("pending", ignoreCase = true) -> "pending"
                resellerProfile?.applicationStatus.equals("rejected", ignoreCase = true) -> "rejected"
                else -> "none"
            }
            item {
                when (appStatus) {
                    "pending" -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("reseller_pending_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Reseller Application Under Review",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF92400E)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        val date = resellerProfile?.submittedDate
                                        if (!date.isNullOrBlank()) append("Submitted on $date. ")
                                        append("Our team usually approves reseller accounts within 24–48 business hours.")
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFF78350F),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    "rejected" -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("reseller_rejected_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Reseller Application Needs Update",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = resellerProfile?.rejectionReason
                                        ?: "Please verify your business and payout details and reapply.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onNavigateToResellerRegistration,
                                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("reapply_reseller_button")
                                ) {
                                    Text("Update & Reapply", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    else -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("become_reseller_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("Become a Reseller — Earn on every order", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Share products on WhatsApp and keep your own margin", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = onNavigateToResellerRegistration,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp).testTag("apply_reseller_button")
                                ) {
                                    Text("Apply", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WooPurple)
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 5. ROLE-GATED MERCADO PRO VENDOR SECTION
        // Visible ONLY if authenticated user has verified Vendor capability
        // Strictly HIDDEN from regular customers and guests
        // =========================================================================
        if (customer.hasVendorCapability) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, WooPurple.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("vendor_portal_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Store, contentDescription = null, tint = WooPurple, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MERCADO PRO MARKETPLACE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WooPurple
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = WooPurple.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Approved Vendor",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WooPurple,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Manage your store inventory, upload new marketplace products, view customer orders, and request earnings withdrawals.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onNavigateToVendorDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_vendor_dashboard_button")
                        ) {
                            Icon(Icons.Default.Store, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Vendor Merchant Dashboard", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else if (customer.isCustomer && !customer.isGuest) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("sell_on_worgcart_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("Sell on WORGCART", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Open your storefront and reach shoppers across India", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = onNavigateToVendorRegistration,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(48.dp).testTag("apply_vendor_button")
                        ) {
                            Text("Start", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WooPurple)
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 6. ROLE-GATED CENTRAL ADMINISTRATION CONSOLE
        // Visible ONLY if authenticated user has Administrator capability
        // Strictly HIDDEN from regular customers, resellers, and vendors
        // =========================================================================
        if (customer.hasAdminCapability) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFFC2185B).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("admin_portal_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color(0xFFC2185B), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ADMINISTRATION CONSOLE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC2185B)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFC2185B).copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Central Controls",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC2185B),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Manage marketplace platform controls, approve reseller applications, review vendor store status, and configure commission rates.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onNavigateToAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2185B)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_admin_dashboard_button")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Admin Management Dashboard", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 7. ACCOUNT PREFERENCES & POLICIES
        // (WooCommerce API Config has been removed for security)
        // (Rate App has been relocated to About WORGCART section)
        // -------------------------------------------------------------
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_security_card")
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = "SETTINGS & PREFERENCES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )

                    // Edit Profile Details (Logged in users only)
                    if (!customer.isGuest) {
                        ProfileNavigationRow(
                            icon = Icons.Default.Person,
                            title = "Personal Information",
                            subtitle = "${customer.fullName} • ${customer.email}",
                            iconBackground = Color(0xFF7C3AED),
                            testTag = "nav_edit_profile",
                            onClick = onNavigateToEditProfile
                        )
                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                        ProfileNavigationRow(
                            icon = Icons.Default.Lock,
                            title = "Change Password",
                            subtitle = "Update your store credentials",
                            iconBackground = Color(0xFFE65100),
                            testTag = "nav_change_password",
                            onClick = onNavigateToChangePassword
                        )
                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))
                    }

                    // Notifications Toggle Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("toggle_notifications_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF2E7D32).copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Notifications", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Order updates, deals & discounts", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = isNotificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WooPurple)
                        )
                    }

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // Lite Mode Toggle Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("toggle_lite_mode_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = WooPurple.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = WooPurple, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Lite Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Fast, low-data storefront with less clutter", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = isLiteMode,
                            onCheckedChange = onToggleLiteMode,
                            modifier = Modifier.testTag("toggle_lite_mode_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WooPurple)
                        )
                    }

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // Dark Theme Toggle Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("toggle_dark_theme_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF5C6BC0).copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = Color(0xFF5C6BC0), modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Dark Theme", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("WorgCart custom dark mode styling", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WooPurple)
                        )
                    }

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // Language & Currency Row
                    ProfileNavigationRow(
                        icon = Icons.Default.Language,
                        title = "Language & Currency",
                        subtitle = "English • INR (₹)",
                        iconBackground = Color(0xFF00897B),
                        testTag = "nav_language_currency",
                        onClick = {}
                    )

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // Privacy Policy
                    ProfileNavigationRow(
                        icon = Icons.Default.Lock,
                        title = "Privacy Policy",
                        subtitle = "https://worg.org.in/privacy-policy/",
                        iconBackground = Color(0xFF455A64),
                        testTag = "nav_privacy_policy",
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://worg.org.in/privacy-policy/"))
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    )

                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))

                    // About WORGCART (with Rate App embedded inside)
                    ProfileNavigationRow(
                        icon = Icons.Default.Info,
                        title = "About WORGCART",
                        subtitle = "Version 1.0.0 • Rate App & Build Info",
                        iconBackground = Color(0xFF3949AB),
                        testTag = "nav_about_worgcart",
                        onClick = { showAboutDialog = true }
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // 8. LOGOUT / SWITCH ACCOUNT BUTTON
        // -------------------------------------------------------------
        if (!customer.isGuest) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLogoutClick() }
                        .testTag("nav_logout_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Log Out",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Sign Out / Switch to Guest",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Footer build details
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "WORGCART v1.0.0 (Mercado Pro Multi-Vendor)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Powered by worg.org.in & WooCommerce REST API",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }

    // -------------------------------------------------------------
    // ABOUT WORGCART & RATE APP DIALOG
    // -------------------------------------------------------------
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = WooPurple, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("About WORGCART", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column {
                    Text("WORGCART Multi-Vendor & Reseller Platform", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• Store: worg.org.in", fontSize = 12.sp)
                    Text("• Architecture: WordPress 6.x + WooCommerce 9.x", fontSize = 12.sp)
                    Text("• Vendor Engine: Mercado Pro Multi-Vendor", fontSize = 12.sp)
                    Text("• Native Android: Jetpack Compose & M3", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Enjoying your shopping experience?", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showAboutDialog = false
                            showRatingDialog = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("rate_app_from_about_btn")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = WooStarYellow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rate WORGCART 5 Stars", color = WooPurple, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple)
                ) {
                    Text("Close")
                }
            }
        )
    }

    // -------------------------------------------------------------
    // 5-STAR RATING DIALOG
    // -------------------------------------------------------------
    if (showRatingDialog) {
        AlertDialog(
            onDismissRequest = { showRatingDialog = false },
            title = { Text("Rate WORGCART", fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("How is your shopping experience on WorgCart?", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in 1..5) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Star $i",
                                tint = if (i <= ratingStars) WooStarYellow else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable { ratingStars = i }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showRatingDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple)
                ) {
                    Text("Submit Review")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRatingDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Reusable Navigation Row item with Icon, Title, Subtitle, and Optional Badge
 */
@Composable
private fun ProfileNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconBackground: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rounded Icon Badge
        Surface(
            shape = CircleShape,
            color = iconBackground.copy(alpha = 0.14f),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconBackground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Titles
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        // Optional numeric badge (e.g. Wishlist count, Order count)
        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconBackground.copy(alpha = 0.15f),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = iconBackground,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Chevron Arrow
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = "Navigate to $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * Overloaded UserProfileScreen connected directly to WooCommerceViewModel & UI State.
 */
@Composable
fun ProfileScreen(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    ProfileScreen(
        customer = state.currentCustomer,
        orderCount = state.orders.size,
        wishlistCount = state.wishlistIds.size,
        orders = state.orders,
        resellerProfile = state.resellerProfile,
        isNotificationsEnabled = state.isNotificationsEnabled,
        isDarkTheme = state.isDarkTheme,
        isLiteMode = state.isLiteMode,
        onToggleNotifications = { viewModel.toggleNotifications(it) },
        onToggleDarkTheme = { viewModel.toggleDarkTheme(it) },
        onToggleLiteMode = { viewModel.toggleLiteMode(it) },
        onNavigateToOrderHistory = {
            if (state.orders.isNotEmpty()) {
                viewModel.selectOrder(state.orders.first())
            }
        },
        onNavigateToWishlist = {
            viewModel.selectTab(WooNavTab.WISHLIST)
        },
        onNavigateToAddressSettings = {
            viewModel.setAddressDialogVisible(true)
        },
        onNavigateToEditProfile = {
            viewModel.setAddressDialogVisible(true)
        },
        onNavigateToChangePassword = {
            viewModel.setChangePasswordDialogVisible(true)
        },
        onNavigateToNotifications = {
            viewModel.setNotificationsDialogVisible(true)
        },
        onNavigateToResellerDashboard = {
            viewModel.setResellerDashboardVisible(true)
        },
        onNavigateToResellerRegistration = {
            viewModel.setResellerRegistrationVisible(true)
        },
        onNavigateToVendorDashboard = {
            viewModel.setVendorDashboardVisible(true)
        },
        onNavigateToVendorRegistration = {
            viewModel.setVendorRegistrationVisible(true)
        },
        onNavigateToAdminDashboard = {
            viewModel.setAdminDashboardVisible(true)
        },
        onSelectOrder = { order ->
            viewModel.selectOrder(order)
        },
        onSignInClick = {
            viewModel.setLoginSheetVisible(true)
        },
        onGoogleSignInClick = {
            viewModel.loginWithGoogle("selvarani0216@gmail.com", "Selva Rani")
        },
        onLogoutClick = {
            viewModel.disconnectAccount()
        },
        modifier = modifier
    )
}
