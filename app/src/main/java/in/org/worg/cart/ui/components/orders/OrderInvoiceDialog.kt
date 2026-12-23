package `in`.org.worg.cart.ui.components.orders

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.util.formatInr

@Composable
fun OrderInvoiceDialog(
    order: WooOrder,
    onDismiss: () -> Unit,
    onDownloadInvoice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("order_invoice_dialog"),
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
                    Text(
                        text = "Tax Invoice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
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
                // Printable style receipt container
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DividerDefaults.color.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("WORGCART", fontWeight = FontWeight.Black, fontSize = 16.sp, color = WooPurple)
                                Text("worg.org.in Marketplace", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("GSTIN: 29AABCS1429B1Z8", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("INVOICE", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Inv: INV-${order.id}", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text("Date: ${order.dateCreated}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Customer & Billing info
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("BILLED TO:", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${order.billing.firstName} ${order.billing.lastName}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${order.billing.address1}", fontSize = 11.sp)
                                Text("${order.billing.city}, ${order.billing.postcode}", fontSize = 11.sp)
                                Text("Phone: ${order.billing.phone}", fontSize = 10.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("PAYMENT:", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(order.paymentMethodTitle, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text("Status: Paid", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                Text("Order No: ${order.number}", fontSize = 10.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Line items table
                        Text("ORDER PARTICULARS", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))

                        order.lineItems.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.cleanName, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    Text("Qty: ${item.quantity} × ${item.formattedPrice}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(item.formattedTotal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Totals summary
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", fontSize = 11.sp)
                            Text(formatInr(order.total), fontSize = 11.sp)
                        }
                        if (order.discountTotal > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Discount", fontSize = 11.sp, color = Color(0xFF10B981))
                                Text("-${formatInr(order.discountTotal)}", fontSize = 11.sp, color = Color(0xFF10B981))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery Fee", fontSize = 11.sp)
                            Text(if (order.shippingTotal == 0.0) "FREE" else formatInr(order.shippingTotal), fontSize = 11.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CGST + SGST (Included)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("18% GST Paid", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(thickness = 1.5.dp, color = WooPurple.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Text(formatInr(order.total), fontWeight = FontWeight.Black, fontSize = 15.sp, color = WooPurple)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadInvoice,
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download PDF")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    val summary = buildString {
                        appendLine("WORGCART Tax Invoice (INV-${order.id})")
                        appendLine("Order: ${order.number} • Date: ${order.dateCreated}")
                        appendLine("Billed To: ${order.billing.firstName} ${order.billing.lastName}")
                        order.lineItems.forEach { item ->
                            appendLine("- ${item.cleanName} x${item.quantity}: ${formatInr(item.total)}")
                        }
                        appendLine("Grand Total: ${formatInr(order.total)} (${order.paymentMethodTitle})")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "WORGCART Invoice INV-${order.id}")
                        putExtra(Intent.EXTRA_TEXT, summary)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Invoice"))
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("share_invoice_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share")
            }
        }
    )
}
