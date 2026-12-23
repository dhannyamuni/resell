package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.WooOrder
import com.example.ui.theme.WooPurple
import com.example.ui.theme.WooSuccessGreen

@Composable
fun OrderDetailsDialog(
    order: WooOrder,
    onDismiss: () -> Unit,
    isGuest: Boolean = false,
    onCreateAccountClick: () -> Unit = {},
    onCancelOrder: (orderId: Int) -> Unit = {},
    onReorder: (order: WooOrder) -> Unit = {},
    onRequestRefundClick: (order: WooOrder) -> Unit = {},
    onViewInvoiceClick: (order: WooOrder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val statusColor = Color(order.statusBadgeColorHex)
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showContactSellerDialog by remember { mutableStateOf(false) }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel Order ${order.number}?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to cancel this order? The payment will be refunded to your source account within 24-48 hours.") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelOrder(order.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Yes, Cancel Order")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCancelConfirm = false }) {
                    Text("Keep Order")
                }
            }
        )
    }

    if (showContactSellerDialog) {
        AlertDialog(
            onDismissRequest = { showContactSellerDialog = false },
            title = { Text("Contact Merchant / Support", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Store: WORGCART Multi-Vendor Marketplace", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Email: support@worg.org.in\nPhone: +91 94481 23450\nHours: 9:00 AM - 8:00 PM (IST)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Reference Order #${order.number} when contacting customer support.", fontSize = 11.sp, color = WooPurple)
                }
            },
            confirmButton = {
                Button(onClick = { showContactSellerDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = WooPurple)) {
                    Text("Close")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("order_details_dialog"),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Order ${order.number}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Placed on ${order.dateCreated}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(20.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (isGuest) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WooPurple.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("post_purchase_guest_account_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Order Placed as Guest",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = WooPurple
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create an account with Email or Google using ${order.shipping.email.ifBlank { "your email" }} to track orders, save addresses, and view invoices.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onCreateAccountClick()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .testTag("post_purchase_create_account_btn")
                            ) {
                                Text("Create Account to Save Details", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Status banner
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (order.status == "cancelled") Icons.Default.Cancel else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Status: ${order.status.uppercase()}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = statusColor
                            )
                            if (order.refundRequested) {
                                Text(
                                    text = "Refund Requested (${order.refundReason ?: "Pending review"})",
                                    fontSize = 11.sp,
                                    color = Color(0xFFFFA000),
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "Payment via ${order.paymentMethodTitle}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Shipping & Tracking Timeline
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delivery Tracking", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Courier: ${order.trackingCarrier ?: "BlueDart Express"}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "AWB Tracking No: ${order.trackingNumber ?: "BD82947192IN"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Visual timeline tracker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackingStep(label = "Placed", isCompleted = true, isCurrent = false)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = WooPurple)
                            TrackingStep(label = "Packed", isCompleted = order.status != "pending" && order.status != "cancelled", isCurrent = order.status == "processing")
                            HorizontalDivider(modifier = Modifier.weight(1f), color = if (order.status == "completed") WooPurple else DividerDefaults.color)
                            TrackingStep(label = "Shipped", isCompleted = order.status == "completed", isCurrent = false)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = if (order.status == "completed") WooPurple else DividerDefaults.color)
                            TrackingStep(label = "Delivered", isCompleted = order.status == "completed", isCurrent = order.status == "completed")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Items list
                Text(
                    text = "Items in Order (${order.lineItems.sumOf { it.quantity }})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                order.lineItems.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!item.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.imageUrl,
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.cleanName, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text("Qty: ${item.quantity} × ${item.formattedPrice}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = item.formattedTotal,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        // Reseller Order Item Profit breakdown
                        if (item.isResellerItem && item.resellerProfit != null && item.resellerProfit > 0) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFE8F5E9),
                                modifier = Modifier.fillMaxWidth().padding(start = if (!item.imageUrl.isNullOrBlank()) 52.dp else 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Cost: ₹${item.originalPrice?.toInt() ?: 0} • Selling: ₹${item.resellerSellingPrice?.toInt() ?: item.price.toInt()}",
                                        fontSize = 10.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                    Text(
                                        text = "Profit: +₹${item.resellerProfit.toInt()}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(10.dp))

                // Totals
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Paid", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(order.formattedTotal, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = WooPurple)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Addresses breakdown
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Shipping Address
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Shipping To", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = WooPurple)
                            Text(
                                text = "${order.shipping.firstName} ${order.shipping.lastName}\n${order.shipping.address1}\n${order.shipping.city} ${order.shipping.postcode}",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Billing Address
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Billed To", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = WooPurple)
                            Text(
                                text = "${order.billing.firstName} ${order.billing.lastName}\n${order.billing.address1}\n${order.billing.city} ${order.billing.postcode}",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Phase 3 Order Action Buttons
                Text("Order Actions", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Reorder
                    OutlinedButton(
                        onClick = { onReorder(order) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reorder", fontSize = 11.sp)
                    }

                    // View Invoice
                    OutlinedButton(
                        onClick = { onViewInvoiceClick(order) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Invoice", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Cancel order (if permitted)
                    if (order.canCancel) {
                        Button(
                            onClick = { showCancelConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel", fontSize = 11.sp)
                        }
                    }

                    // Request Refund (if delivered or processing)
                    if (order.canRefund) {
                        OutlinedButton(
                            onClick = { onRequestRefundClick(order) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refund", fontSize = 11.sp)
                        }
                    }

                    // Contact seller
                    OutlinedButton(
                        onClick = { showContactSellerDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Support", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun TrackingStep(
    label: String,
    isCompleted: Boolean,
    isCurrent: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = when {
                isCompleted -> WooPurple
                isCurrent -> WooPurple.copy(alpha = 0.3f)
                else -> Color.Gray.copy(alpha = 0.2f)
            },
            modifier = Modifier.size(18.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isCompleted) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isCompleted || isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCompleted || isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
