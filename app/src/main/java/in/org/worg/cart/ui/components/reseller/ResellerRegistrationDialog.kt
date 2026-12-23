package `in`.org.worg.cart.ui.components.reseller

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.ResellerApplication
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.util.ResellerMediaHelper
import `in`.org.worg.cart.util.isValidIndianPhone

private val RESELLER_CHANNELS = listOf("WhatsApp", "Instagram", "Offline Shop", "YouTube/Telegram")

/**
 * Simple 2-step keyboard-safe Reseller onboarding dialog.
 * Step 1: Business/Store Name, 10-digit Indian WhatsApp/Phone, City/State, Selling Channels.
 * Step 2: Payout Details (UPI ID or Bank Account with IFSC validation) + Reseller Terms.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResellerRegistrationDialog(
    customer: WooCustomer,
    existingApplication: ResellerApplication? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        fullName: String,
        email: String,
        phone: String,
        businessName: String,
        socialLink: String,
        monthlyOrders: String,
        bankOrUpi: String
    ) -> Unit,
    onSubmitDetailed: ((
        fullName: String,
        email: String,
        phone: String,
        businessName: String,
        cityState: String,
        sellingChannels: List<String>,
        socialLink: String,
        monthlyOrders: String,
        payoutType: String,
        bankOrUpi: String,
        bankAccountHolder: String,
        bankAccountNumber: String,
        bankIfsc: String
    ) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) } // 0: Business Info, 1: Payout Details

    // Step 1 fields
    var businessName by remember {
        mutableStateOf(existingApplication?.businessOrChannelName.orEmpty().ifBlank {
            if (customer.firstName.isNotBlank()) "${customer.firstName}'s Boutique" else ""
        })
    }
    var phone by remember {
        mutableStateOf(existingApplication?.phone.orEmpty().ifBlank { customer.billing.phone })
    }
    var cityState by remember {
        mutableStateOf(existingApplication?.cityState.orEmpty().ifBlank { customer.shipping.city })
    }
    var socialLink by remember { mutableStateOf(existingApplication?.socialProfileLink.orEmpty()) }
    val selectedChannels = remember {
        mutableStateListOf<String>().apply {
            val existing = existingApplication?.sellingChannels.orEmpty()
            if (existing.isNotEmpty()) addAll(existing) else add("WhatsApp")
        }
    }

    // Step 2 fields
    var payoutType by remember { mutableStateOf(existingApplication?.payoutType ?: "UPI") } // UPI | BANK
    var upiId by remember {
        mutableStateOf(
            if (existingApplication?.payoutType != "BANK") existingApplication?.bankAccountOrUpi.orEmpty() else ""
        )
    }
    var accountHolder by remember {
        mutableStateOf(existingApplication?.bankAccountHolder.orEmpty().ifBlank { customer.fullName })
    }
    var accountNumber by remember { mutableStateOf(existingApplication?.bankAccountNumber.orEmpty()) }
    var ifscCode by remember { mutableStateOf(existingApplication?.bankIfsc.orEmpty()) }
    var agreeToTerms by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = true) {
        if (step > 0) {
            step = 0
            errorMessage = null
        } else {
            onDismiss()
        }
    }

    fun validateStep1(): Boolean {
        return when {
            businessName.trim().length < 2 -> {
                errorMessage = "Enter your Business or Store Name"
                false
            }
            !isValidIndianPhone(phone) -> {
                errorMessage = "Enter a valid 10-digit Indian WhatsApp/mobile number"
                false
            }
            cityState.trim().length < 2 -> {
                errorMessage = "Enter your City and State"
                false
            }
            selectedChannels.isEmpty() -> {
                errorMessage = "Select at least one selling channel"
                false
            }
            else -> {
                errorMessage = null
                true
            }
        }
    }

    fun validateStep2(): Boolean {
        if (payoutType == "UPI") {
            if (!ResellerMediaHelper.isValidUpiId(upiId)) {
                errorMessage = "Enter a valid UPI ID (e.g., yourname@okaxis)"
                return false
            }
        } else {
            if (accountHolder.trim().length < 2) {
                errorMessage = "Enter the bank account holder name"
                return false
            }
            if (!ResellerMediaHelper.isValidBankAccount(accountNumber)) {
                errorMessage = "Enter a valid 9–18 digit bank account number"
                return false
            }
            if (!ResellerMediaHelper.isValidIfsc(ifscCode)) {
                errorMessage = "Enter a valid 11-character IFSC code (e.g., HDFC0001234)"
                return false
            }
        }
        if (!agreeToTerms) {
            errorMessage = "Please accept the Reseller Terms to submit your application"
            return false
        }
        errorMessage = null
        return true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier
            .imePadding()
            .navigationBarsPadding()
            .testTag("reseller_registration_dialog"),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (step == 0) Icons.Default.Store else Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (existingApplication?.status == "rejected") "Update & Reapply" else "Become a Reseller",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Step ${step + 1} of 2 • ${if (step == 0) "Business Info" else "Payout Details"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Step progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = WooPurple,
                        modifier = Modifier.weight(1f).height(4.dp)
                    ) {}
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (step == 1) WooPurple else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f).height(4.dp)
                    ) {}
                }

                AnimatedContent(targetState = step, label = "reseller_reg_step") { currentStep ->
                    if (currentStep == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it; errorMessage = null },
                                label = { Text("Business / Store Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("reseller_business_name_input")
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it; errorMessage = null },
                                label = { Text("WhatsApp / Phone (10 digits)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("reseller_phone_input")
                            )

                            OutlinedTextField(
                                value = cityState,
                                onValueChange = { cityState = it; errorMessage = null },
                                label = { Text("City / State") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("reseller_city_state_input")
                            )

                            OutlinedTextField(
                                value = socialLink,
                                onValueChange = { socialLink = it },
                                label = { Text("Social Page / Catalog Link (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Selling Channels",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RESELLER_CHANNELS.forEach { channel ->
                                    val selected = channel in selectedChannels
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) selectedChannels.remove(channel) else selectedChannels.add(channel)
                                            errorMessage = null
                                        },
                                        label = { Text(channel, fontSize = 12.sp) },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = WooPurple,
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = Color.White
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Choose Payout Method",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("UPI" to "UPI ID", "BANK" to "Bank Account").forEach { (key, label) ->
                                    val isSelected = payoutType == key
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { payoutType = key; errorMessage = null },
                                        label = { Text(label, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = WooSuccessGreen,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("payout_type_${key.lowercase()}")
                                    )
                                }
                            }

                            if (payoutType == "UPI") {
                                OutlinedTextField(
                                    value = upiId,
                                    onValueChange = { upiId = it; errorMessage = null },
                                    label = { Text("UPI ID (e.g. name@okaxis)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reseller_upi_input")
                                )
                            } else {
                                OutlinedTextField(
                                    value = accountHolder,
                                    onValueChange = { accountHolder = it; errorMessage = null },
                                    label = { Text("Account Holder Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reseller_bank_holder_input")
                                )
                                OutlinedTextField(
                                    value = accountNumber,
                                    onValueChange = { accountNumber = it.filter { ch -> ch.isDigit() }; errorMessage = null },
                                    label = { Text("Bank Account Number") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reseller_bank_account_input")
                                )
                                OutlinedTextField(
                                    value = ifscCode,
                                    onValueChange = { ifscCode = it.uppercase().take(11); errorMessage = null },
                                    label = { Text("IFSC Code (11 characters)") },
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reseller_bank_ifsc_input")
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Checkbox(
                                    checked = agreeToTerms,
                                    onCheckedChange = { agreeToTerms = it; errorMessage = null },
                                    colors = CheckboxDefaults.colors(checkedColor = WooPurple),
                                    modifier = Modifier.testTag("reseller_terms_checkbox")
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "I accept the WORGCART Reseller Terms, payout window, and white-label shipping policy.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("reseller_reg_error")
                    )
                }
            }
        },
        dismissButton = {
            if (step == 1) {
                OutlinedButton(
                    onClick = { step = 0; errorMessage = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Back")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (step == 0) {
                        if (validateStep1()) step = 1
                    } else if (validateStep2()) {
                        val payoutSummary = if (payoutType == "UPI") upiId.trim() else "Bank ••••${accountNumber.takeLast(4)} (${ifscCode.trim()})"
                        if (onSubmitDetailed != null) {
                            onSubmitDetailed(
                                customer.fullName,
                                customer.email,
                                phone.trim(),
                                businessName.trim(),
                                cityState.trim(),
                                selectedChannels.toList(),
                                socialLink.trim(),
                                "10 - 50 orders / month",
                                payoutType,
                                if (payoutType == "UPI") upiId.trim() else payoutSummary,
                                accountHolder.trim(),
                                accountNumber.trim(),
                                ifscCode.trim().uppercase()
                            )
                        } else {
                            onSubmit(
                                customer.fullName,
                                customer.email,
                                phone.trim(),
                                businessName.trim(),
                                socialLink.trim(),
                                "10 - 50 orders / month",
                                payoutSummary
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("reseller_reg_primary_btn")
            ) {
                Text(if (step == 0) "Next: Payouts" else "Submit Application", fontWeight = FontWeight.Bold)
            }
        }
    )
}
