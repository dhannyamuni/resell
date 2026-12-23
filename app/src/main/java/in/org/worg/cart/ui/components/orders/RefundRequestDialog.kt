package `in`.org.worg.cart.ui.components.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.util.formatInr

@Composable
fun RefundRequestDialog(
    order: WooOrder,
    onDismiss: () -> Unit,
    onSubmitRefund: (reason: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val commonReasons = listOf(
        "Size / Fit Issue",
        "Damaged or Defective",
        "Item Different from Image",
        "Delivery Delay",
        "Changed Mind"
    )
    var selectedReason by remember { mutableStateOf(commonReasons[0]) }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    BackHandler(enabled = true) { if (!isSubmitting) onDismiss() }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        modifier = modifier.imePadding().testTag("refund_request_dialog"),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.AssignmentReturn,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Request Refund",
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
                Text(
                    text = "Order ${order.number} • ${formatInr(order.total)}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = WooPurple
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Select reason for return / refund under WorgCart 7-day buyer protection policy:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    commonReasons.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WooPurple.copy(alpha = 0.2f),
                                selectedLabelColor = WooPurple
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Additional notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (!isSubmitting) {
                        isSubmitting = true
                        val fullReason = if (notes.isNotBlank()) "$selectedReason: $notes" else selectedReason
                        onSubmitRefund(fullReason)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("submit_refund_button")
            ) {
                Text(if (isSubmitting) "Submitting..." else "Submit Request")
            }
        },
        dismissButton = {
            OutlinedButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
