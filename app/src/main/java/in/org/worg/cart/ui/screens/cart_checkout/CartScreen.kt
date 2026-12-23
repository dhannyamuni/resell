package `in`.org.worg.cart.ui.screens.cart_checkout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveShoppingCart
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.WooCartItem
import `in`.org.worg.cart.data.model.WooNavTab
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.ui.components.shared.EmptyStateView
import `in`.org.worg.cart.ui.theme.WooAccentOrange
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.ui.viewmodel.WooCommerceUiState
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel
import `in`.org.worg.cart.util.formatInr
import java.util.Locale

@Composable
fun CartScreen(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    var couponExpanded by remember { mutableStateOf(state.appliedCoupon != null) }
    val canResell = state.currentCustomer.hasResellerCapability
    val taxPercent = state.storeConfig.estimatedTaxPercent
    val estimatedTax = if (taxPercent > 0.0) ((state.cartSubtotal - state.cartDiscount).coerceAtLeast(0.0) * taxPercent / 100.0) else 0.0
    val payableTotal = state.cartTotal + estimatedTax

    if (state.cartItems.isEmpty()) {
        // EMPTY CART STATE WITH SHOPPING RECOMMENDATIONS
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("empty_cart_view"),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            item {
                EmptyStateView(
                    icon = Icons.Default.RemoveShoppingCart,
                    title = "Your Shopping Cart is Empty",
                    message = "Discover handcrafted Indian ethnic wear, watches, bags, and everyday essentials on WORGCART.",
                    actionLabel = "Browse Ethnic Wear & Essentials",
                    onAction = { viewModel.selectTab(WooNavTab.HOME) },
                    testTag = "start_shopping_button"
                )
            }

            // Recommendations section when cart is empty
            if (state.allProducts.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Popular Right Now",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("empty_cart_recommendations")
                    ) {
                        items(state.allProducts.take(6)) { product ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .width(140.dp)
                                    .clickable { viewModel.selectProduct(product) }
                            ) {
                                Column {
                                    AsyncImage(
                                        model = product.mainImageUrl,
                                        contentDescription = product.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(115.dp)
                                    )
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = product.cleanName,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = formatInr(product.price),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = WooPurple
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(
                                            onClick = { viewModel.addToCart(product) },
                                            colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .height(36.dp)
                                        ) {
                                            Text("+ Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // ACTIVE CART STATE
        Column(
            modifier = modifier
                .fillMaxSize()
                .testTag("active_cart_screen")
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                // 1. FREE DELIVERY THRESHOLD PROGRESS BAR (Driven by storeConfig)
                val freeDeliveryGoal = state.storeConfig.freeShippingThreshold
                if (freeDeliveryGoal > 0.0) {
                    item {
                        val isFreeDeliveryUnlocked = state.cartSubtotal >= freeDeliveryGoal || state.appliedCoupon?.code == "FREESHIP"
                        val progress = ((state.cartSubtotal / freeDeliveryGoal).toFloat()).coerceIn(0f, 1f)

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isFreeDeliveryUnlocked) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("free_delivery_progress_card")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocalShipping,
                                        contentDescription = null,
                                        tint = if (isFreeDeliveryUnlocked) Color(0xFF2E7D32) else WooPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isFreeDeliveryUnlocked) {
                                            "Free Express Delivery unlocked!"
                                        } else {
                                            "Add ${formatInr(freeDeliveryGoal - state.cartSubtotal)} more for FREE delivery"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFreeDeliveryUnlocked) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (!isFreeDeliveryUnlocked) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = WooPurple,
                                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. DELIVERY ADDRESS PREVIEW
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val shipPin = state.currentCustomer.shipping.postcode.ifBlank { "560001" }
                                val shipName = state.currentCustomer.fullName.ifBlank { "Customer" }
                                Text(
                                    text = "Deliver to: $shipName, $shipPin",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Dispatches within 24 hours from verified sellers",
                                    fontSize = 10.sp,
                                    color = Color(0xFF059669)
                                )
                            }
                            TextButton(
                                onClick = { viewModel.setAddressDialogVisible(true) },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Change", color = WooPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 3. CART ITEMS HEADER WITH RESELLER MODE TOGGLE
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Shopping Bag (${state.cartItems.sumOf { it.quantity }} items)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Subtotal: ${formatInr(state.cartSubtotal)}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = WooPurple
                            )
                        }

                        if (canResell) {
                        Spacer(modifier = Modifier.height(8.dp))

                        // Dropship Reseller Order Toggle Banner (Shown only to approved resellers)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (state.isDropshipOrder || state.currentCustomer.isReseller) WooPurple.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (state.isDropshipOrder || state.currentCustomer.isReseller) WooPurple.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("reseller_mode_toggle_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.Store,
                                        contentDescription = null,
                                        tint = if (state.isDropshipOrder || state.currentCustomer.isReseller) WooPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Placing order for a customer? (Reseller Order)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (state.isDropshipOrder || state.currentCustomer.isReseller) WooPurple else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = if (state.currentCustomer.isReseller)
                                                "Enter customer address & white-label sender name at checkout"
                                            else
                                                "Standard direct-purchase pricing",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = state.isDropshipOrder || state.currentCustomer.isReseller,
                                    onCheckedChange = { enabled ->
                                        viewModel.toggleResellerMode(enabled)
                                        viewModel.setDropshipOrder(enabled)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = WooPurple
                                    ),
                                    modifier = Modifier.testTag("toggle_reseller_mode_switch")
                                )
                            }
                        }
                        }
                    }
                }

                // 4. CART ITEMS LIST (With Reseller Selling Price Editing per Item)
                items(state.cartItems, key = { it.id }) { item ->
                    CartItemRow(
                        item = item,
                        isReseller = canResell && state.currentCustomer.isReseller,
                        onIncrement = { viewModel.updateCartQuantity(item.id, 1) },
                        onDecrement = { viewModel.updateCartQuantity(item.id, -1) },
                        onRemove = { viewModel.removeFromCart(item.id) },
                        onMoveToWishlist = { viewModel.moveToWishlist(item) },
                        onUpdateResellerPrice = { newPrice -> viewModel.updateCartItemResellerPrice(item.id, newPrice) },
                        onResetPrice = { viewModel.resetCartItemPrice(item.id) },
                        onClick = { viewModel.selectProduct(item.product) }
                    )
                }

                // 5. RESELLER PROFIT SUMMARY BADGE (Instant Profit Banner)
                if (canResell && state.currentCustomer.isReseller && state.totalResellerProfit > 0) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            border = BorderStroke(1.dp, Color(0xFFA5D6A7)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("reseller_profit_summary_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF2E7D32),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Estimated Reseller Profit",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1B5E20)
                                        )
                                        Text(
                                            text = "Transferred to bank upon order completion",
                                            fontSize = 10.sp,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                }

                                Text(
                                    text = "+₹${state.totalResellerProfit.toInt()}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }
                    }
                }

                // 6. EXPANDABLE COUPON & PROMO CODE SECTION
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { couponExpanded = !couponExpanded }
                                    .padding(vertical = 4.dp)
                                    .testTag("coupon_toggle_header"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocalOffer, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (state.appliedCoupon != null) "Coupon '${state.appliedCoupon.code}' applied" else "Have a coupon code?",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = if (couponExpanded || state.appliedCoupon != null) "Hide" else "Apply",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WooPurple
                                )
                            }

                            AnimatedVisibility(visible = couponExpanded || state.appliedCoupon != null) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (state.appliedCoupon != null) {
                                        Surface(
                                            color = WooSuccessGreen.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = WooSuccessGreen, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Coupon '${state.appliedCoupon.code}' Applied",
                                                        color = WooSuccessGreen,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.removeCoupon() }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Remove coupon", tint = WooSuccessGreen, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = state.couponInput,
                                                onValueChange = { viewModel.setCouponInput(it) },
                                                placeholder = { Text("Enter coupon code", fontSize = 12.sp) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).testTag("coupon_input_field"),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = WooPurple,
                                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = { viewModel.applyCoupon(state.couponInput) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                                modifier = Modifier.height(52.dp).testTag("apply_coupon_button")
                                            ) {
                                                Text("Apply", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Try:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = WooPurple.copy(alpha = 0.1f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { viewModel.applyCoupon("WOO20") }
                                            ) {
                                                Text("WOO20 (20% OFF)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WooPurple, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = WooPurple.copy(alpha = 0.1f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { viewModel.applyCoupon("FREESHIP") }
                                            ) {
                                                Text("FREESHIP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WooPurple, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                            }
                                        }
                                    }

                                    state.couponMessage?.let { msg ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(msg, fontSize = 12.sp, color = if (state.appliedCoupon != null) WooSuccessGreen else MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. ORDER SUMMARY CARD
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("cart_order_summary_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Price Details (${state.cartItems.sumOf { it.quantity }} items)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(12.dp))

                            if (canResell && state.currentCustomer.isReseller) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Original Wholesale Cost", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatInr(state.totalOriginalCost), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Reseller Selling Subtotal", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatInr(state.cartSubtotal), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }

                                if (state.totalResellerProfit > 0) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Your Profit Margin", fontSize = 13.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.SemiBold)
                                        Text("+${formatInr(state.totalResellerProfit)}", fontSize = 13.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Subtotal", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatInr(state.cartSubtotal), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            if (state.cartDiscount > 0) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Discount / Coupon", fontSize = 13.sp, color = WooSuccessGreen)
                                    Text("-${formatInr(state.cartDiscount)}", fontSize = 13.sp, color = WooSuccessGreen, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Shipping", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (state.cartShipping == 0.0) "FREE" else formatInr(state.cartShipping),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.cartShipping == 0.0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (estimatedTax > 0.0) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Estimated Tax (${taxPercent.toInt()}%)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatInr(estimatedTax), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    if (canResell && state.currentCustomer.isReseller) {
                                        Text("(Charged to Customer at Checkout)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(formatInr(payableTotal), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = WooPurple)
                            }

                            Text(
                                text = if (estimatedTax > 0.0) "Estimated tax included above" else "Inclusive of all taxes & GST",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // 8. SECURITY & ASSURANCE BADGES
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        CartTrustBadge(icon = Icons.Default.Verified, title = "100% Genuine", subtitle = "Direct from brand")
                        CartTrustBadge(icon = Icons.Default.Lock, title = "Safe Checkout", subtitle = "256-Bit SSL")
                        CartTrustBadge(icon = Icons.Default.Replay, title = "7-Day Return", subtitle = "Easy replacement")
                    }
                }
            }

            // STICKY BOTTOM CHECKOUT BAR
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Total Payable", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (canResell && state.currentCustomer.isReseller && state.totalResellerProfit > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFE8F5E9)
                                ) {
                                    Text(
                                        text = "+${formatInr(state.totalResellerProfit)} profit",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = formatInr(payableTotal),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WooPurple
                        )
                    }

                    Button(
                        enabled = !state.isPlacingOrder,
                        onClick = {
                            viewModel.fetchCheckoutQuote(asReseller = canResell && (state.isDropshipOrder || state.currentCustomer.isReseller))
                            viewModel.setCheckoutSheetVisible(true)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("checkout_button")
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Checkout", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: WooCartItem,
    isReseller: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    onMoveToWishlist: () -> Unit,
    onUpdateResellerPrice: (Double) -> Boolean,
    onResetPrice: () -> Unit,
    onClick: () -> Unit
) {
    var priceInput by remember(item.id, item.resellerPrice) {
        mutableStateOf(item.resellerPrice?.toInt()?.toString() ?: "")
    }
    var priceError by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("cart_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                AsyncImage(
                    model = item.product.mainImageUrl,
                    contentDescription = item.product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClick)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.cleanName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )

                    // Vendor Attribution chip
                    val vendorName = item.product.vendorName ?: "WORGCART Official"
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Store, contentDescription = null, tint = WooPurple, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sold by $vendorName",
                            fontSize = 10.sp,
                            color = WooPurple,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (item.selectedAttributes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        val attrsText = item.selectedAttributes.entries.joinToString(" • ") { "${it.key}: ${it.value}" }
                        Text(
                            text = attrsText,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            if (isReseller) {
                                Text(
                                    text = "Wholesale: ${formatInr(item.originalPrice)} / item",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Charged: ${formatInr(item.itemTotal)} (${formatInr(item.effectivePrice)} × ${item.quantity})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WooPurple
                                )
                            } else {
                                Text(
                                    text = "${formatInr(item.itemTotal)} (${formatInr(item.product.price)} × ${item.quantity})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WooPurple
                                )
                            }
                        }

                        // Stepper: Minus, Count, Plus (with 48dp accessible hit targets)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clickable(onClick = onDecrement)
                                    .testTag("decrement_cart_qty_${item.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(14.dp))
                                }
                            }

                            Text(
                                text = item.quantity.toString(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clickable(onClick = onIncrement)
                                    .testTag("increment_cart_qty_${item.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase quantity", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            // RESELLER PRICE EDITING SECTION (Rendered ONLY for Reseller Accounts)
            if (isReseller) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WooPurple.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, WooPurple.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().testTag("reseller_price_editor_${item.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalOffer, contentDescription = null, tint = WooPurple, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Your Selling Price",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WooPurple
                                )
                            }

                            if (item.resellerPrice != null) {
                                TextButton(
                                    onClick = {
                                        priceInput = ""
                                        priceError = null
                                        onResetPrice()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(24.dp).testTag("reset_price_${item.id}")
                                ) {
                                    Text("Reset to Cost", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = priceInput,
                                onValueChange = { newVal ->
                                    val filtered = newVal.filter { it.isDigit() }
                                    priceInput = filtered
                                    val parsed = filtered.toDoubleOrNull()
                                    if (parsed == null || parsed <= 0.0) {
                                        priceError = "Enter valid price"
                                    } else if (parsed < item.originalPrice) {
                                        priceError = "Min ₹${item.originalPrice.toInt()}"
                                    } else {
                                        priceError = null
                                        onUpdateResellerPrice(parsed)
                                    }
                                },
                                label = { Text("Selling Price / item (₹)", fontSize = 10.sp) },
                                placeholder = { Text("e.g. ${(item.originalPrice * 1.3).toInt()}", fontSize = 11.sp) },
                                singleLine = true,
                                isError = priceError != null,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WooPurple,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("reseller_price_input_${item.id}")
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            // Quick Margin Badges (+₹100, +₹200, +₹500)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(100, 200, 500).forEach { bump ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = WooPurple.copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .clickable {
                                                val quickPrice = item.originalPrice + bump
                                                priceInput = quickPrice.toInt().toString()
                                                priceError = null
                                                onUpdateResellerPrice(quickPrice)
                                            }
                                            .testTag("quick_margin_${bump}_${item.id}")
                                    ) {
                                        Text(
                                            text = "+₹$bump",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WooPurple,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (priceError != null) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = priceError ?: "",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // Real-time Profit Calculation Breakdown
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (item.profitPerItem > 0) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (item.profitPerItem > 0)
                                        "Profit: ${item.formattedProfitPerItem}/item"
                                    else
                                        "Enter selling price > ₹${item.originalPrice.toInt()}",
                                    fontSize = 11.sp,
                                    color = if (item.profitPerItem > 0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    text = "Total Profit: ${item.formattedTotalProfit}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.totalProfit > 0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(4.dp))

            // Action Row: Save to Wishlist + Remove
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onMoveToWishlist,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("move_to_wishlist_${item.id}")
                ) {
                    Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Move to Wishlist", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(
                    onClick = onRemove,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("remove_item_${item.id}")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CartTrustBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = WooPurple.copy(alpha = 0.1f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
