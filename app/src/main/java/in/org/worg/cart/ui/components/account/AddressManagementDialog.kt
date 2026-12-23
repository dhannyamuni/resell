package `in`.org.worg.cart.ui.components.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooCustomerAddress
import `in`.org.worg.cart.ui.theme.WooPurple

@Composable
fun AddressManagementDialog(
    customer: WooCustomer,
    onDismiss: () -> Unit,
    onSaveBilling: (WooCustomerAddress) -> Unit,
    onSaveShipping: (WooCustomerAddress) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Billing, 1: Shipping

    // Billing fields
    var bFirst by remember { mutableStateOf(customer.billing.firstName.ifBlank { customer.firstName }) }
    var bLast by remember { mutableStateOf(customer.billing.lastName.ifBlank { customer.lastName }) }
    var bEmail by remember { mutableStateOf(customer.billing.email.ifBlank { customer.email }) }
    var bPhone by remember { mutableStateOf(customer.billing.phone) }
    var bAddr1 by remember { mutableStateOf(customer.billing.address1) }
    var bCity by remember { mutableStateOf(customer.billing.city) }
    var bState by remember { mutableStateOf(customer.billing.state.ifBlank { "Karnataka" }) }
    var bPostcode by remember { mutableStateOf(customer.billing.postcode) }
    var bCountry by remember { mutableStateOf(customer.billing.country.ifBlank { "India" }) }

    // Shipping fields
    var sFirst by remember { mutableStateOf(customer.shipping.firstName.ifBlank { customer.firstName }) }
    var sLast by remember { mutableStateOf(customer.shipping.lastName.ifBlank { customer.lastName }) }
    var sPhone by remember { mutableStateOf(customer.shipping.phone) }
    var sAddr1 by remember { mutableStateOf(customer.shipping.address1) }
    var sCity by remember { mutableStateOf(customer.shipping.city) }
    var sState by remember { mutableStateOf(customer.shipping.state.ifBlank { "Karnataka" }) }
    var sPostcode by remember { mutableStateOf(customer.shipping.postcode) }
    var sCountry by remember { mutableStateOf(customer.shipping.country.ifBlank { "India" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("address_management_dialog"),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (selectedTab == 0) Icons.Default.Home else Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = " Manage Addresses",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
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
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = WooPurple,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Billing Address", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Shipping Address", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedTab == 0) {
                    // Billing form
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bFirst,
                            onValueChange = { bFirst = it },
                            label = { Text("First Name", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bLast,
                            onValueChange = { bLast = it },
                            label = { Text("Last Name", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bEmail,
                        onValueChange = { bEmail = it },
                        label = { Text("Email", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bPhone,
                        onValueChange = { bPhone = it },
                        label = { Text("Phone", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bAddr1,
                        onValueChange = { bAddr1 = it },
                        label = { Text("Street Address", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bCity,
                            onValueChange = { bCity = it },
                            label = { Text("City", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bState,
                            onValueChange = { bState = it },
                            label = { Text("State", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bPostcode,
                            onValueChange = { bPostcode = it },
                            label = { Text("Postal Code", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bCountry,
                            onValueChange = { bCountry = it },
                            label = { Text("Country", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    // Shipping form
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sFirst,
                            onValueChange = { sFirst = it },
                            label = { Text("First Name", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sLast,
                            onValueChange = { sLast = it },
                            label = { Text("Last Name", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sPhone,
                        onValueChange = { sPhone = it },
                        label = { Text("Phone", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sAddr1,
                        onValueChange = { sAddr1 = it },
                        label = { Text("Delivery Address", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sCity,
                            onValueChange = { sCity = it },
                            label = { Text("City", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sState,
                            onValueChange = { sState = it },
                            label = { Text("State", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sPostcode,
                            onValueChange = { sPostcode = it },
                            label = { Text("Postal Code", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sCountry,
                            onValueChange = { sCountry = it },
                            label = { Text("Country", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTab == 0) {
                        onSaveBilling(
                            WooCustomerAddress(
                                firstName = bFirst,
                                lastName = bLast,
                                email = bEmail,
                                phone = bPhone,
                                address1 = bAddr1,
                                city = bCity,
                                state = bState,
                                postcode = bPostcode,
                                country = bCountry
                            )
                        )
                    } else {
                        onSaveShipping(
                            WooCustomerAddress(
                                firstName = sFirst,
                                lastName = sLast,
                                phone = sPhone,
                                address1 = sAddr1,
                                city = sCity,
                                state = sState,
                                postcode = sPostcode,
                                country = sCountry
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_address_button")
            ) {
                Text("Save Address")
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
