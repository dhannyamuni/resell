package `in`.org.worg.cart.ui.components.vendor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import `in`.org.worg.cart.data.model.VendorApplication
import `in`.org.worg.cart.ui.theme.WooPurple

@Composable
fun VendorRegistrationDialog(
    onDismiss: () -> Unit,
    onSubmitApplication: (VendorApplication) -> Unit,
    modifier: Modifier = Modifier
) {
    var storeName by remember { mutableStateOf("Worg Artisan Crafts") }
    var ownerName by remember { mutableStateOf("Selva Rani") }
    var email by remember { mutableStateOf("selvarani0216@gmail.com") }
    var phone by remember { mutableStateOf("+91 98765 43210") }
    var storeAddress by remember { mutableStateOf("45 MG Road, Indiranagar, Bangalore, KA") }
    var businessInfo by remember { mutableStateOf("GSTIN: 29AABCS9912D1Z4") }
    var bankName by remember { mutableStateOf("HDFC Bank Ltd.") }
    var accountNumber by remember { mutableStateOf("50100293819284") }
    var ifscOrUpi by remember { mutableStateOf("HDFC0001824") }
    var agreeToTerms by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("vendor_registration_dialog"),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Mercado Vendor Onboarding",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Sell products on worg.org.in marketplace",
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
                // Info notice regarding Administrator approval
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = WooPurple.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notice: In accordance with WorgCart & Mercado Pro multi-vendor policy, newly registered vendor accounts require Administrator Approval before items can be published live.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                        lineHeight = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (errorText != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText ?: "",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 1. Store & Owner Identity
                Text("Store Details", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WooPurple)
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it; errorText = null },
                    label = { Text("Store Name") },
                    leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, tint = WooPurple) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it; errorText = null },
                    label = { Text("Owner Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = WooPurple) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorText = null },
                        label = { Text("Business Email", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorText = null },
                        label = { Text("Contact Phone", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = storeAddress,
                    onValueChange = { storeAddress = it; errorText = null },
                    label = { Text("Store Physical Address") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(10.dp))

                // 2. Business & Tax Information
                Text("Business & Tax Compliance", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WooPurple)
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = businessInfo,
                    onValueChange = { businessInfo = it },
                    label = { Text("GSTIN / Tax ID / Business Reg") },
                    leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, tint = WooPurple) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(10.dp))

                // 3. Bank / Settlement Details
                Text("Settlement & Payout Account", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WooPurple)
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank Name") },
                    leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = WooPurple) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = { Text("Account Number", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = ifscOrUpi,
                        onValueChange = { ifscOrUpi = it },
                        label = { Text("IFSC / UPI ID", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { agreeToTerms = !agreeToTerms }
                ) {
                    Checkbox(
                        checked = agreeToTerms,
                        onCheckedChange = { agreeToTerms = it },
                        colors = CheckboxDefaults.colors(checkedColor = WooPurple)
                    )
                    Text(
                        text = "I accept Mercado Multi-Vendor commission terms (15% platform fee) and seller guidelines.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (storeName.isBlank()) {
                        errorText = "Please enter your store name."
                    } else if (ownerName.isBlank()) {
                        errorText = "Please enter the store owner's name."
                    } else if (email.isBlank() || !email.contains("@")) {
                        errorText = "Please enter a valid business email."
                    } else if (phone.isBlank()) {
                        errorText = "Please provide your contact phone number."
                    } else if (!agreeToTerms) {
                        errorText = "Please accept the vendor agreement terms."
                    } else {
                        onSubmitApplication(
                            VendorApplication(
                                storeName = storeName,
                                ownerName = ownerName,
                                email = email,
                                phone = phone,
                                storeAddress = storeAddress,
                                businessInfo = businessInfo,
                                bankName = bankName,
                                accountNumber = accountNumber,
                                ifscOrUpi = ifscOrUpi,
                                agreeToTerms = agreeToTerms
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("submit_vendor_application_button")
            ) {
                Text("Submit Application")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
