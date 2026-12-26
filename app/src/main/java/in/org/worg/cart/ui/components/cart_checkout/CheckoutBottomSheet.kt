package `in`.org.worg.cart.ui.components.cart_checkout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.ResellerCheckoutQuote
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooShippingAddress
import `in`.org.worg.cart.ui.components.shared.WorgRadius
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.util.formatInr
import `in`.org.worg.cart.util.isValidIndianPhone
import `in`.org.worg.cart.util.isValidIndianPincode
import `in`.org.worg.cart.util.pincodeDeliveryEstimate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutBottomSheet(
    subtotal: Double,
    shippingFee: Double,
    discount: Double,
    total: Double,
    taxPercent: Double = 0.0,
    resellerProfit: Double? = null,
    savedCustomer: WooCustomer? = null,
    confirmedOrder: WooOrder? = null,
    isPlacingOrder: Boolean = false,
    canResell: Boolean = false,
    isResellerOrder: Boolean = false,
    resellerMargin: Double? = null,
    customerCollectTotal: Double? = null,
    senderName: String = "",
    serverQuote: ResellerCheckoutQuote? = null,
    isQuoting: Boolean = false,
    onToggleResellerOrder: (Boolean) -> Unit = {},
    onSenderNameChange: (String) -> Unit = {},
    onManageAddresses: () -> Unit = {},
    onViewConfirmedOrder: (WooOrder) -> Unit = {},
    onDismiss: () -> Unit,
    onPlaceOrder: (shipping: WooShippingAddress, paymentMethod: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentStep by remember { mutableIntStateOf(0) } // 0: Address, 1: Payment, 2: Confirm
    var submittedLocally by remember { mutableStateOf(false) }

    val initialShip = savedCustomer?.shipping
    val initialBill = savedCustomer?.billing

    var firstName by remember(savedCustomer?.id) {
        mutableStateOf(initialShip?.firstName?.ifBlank { savedCustomer.firstName } ?: "")
    }
    var lastName by remember(savedCustomer?.id) {
        mutableStateOf(initialShip?.lastName?.ifBlank { savedCustomer.lastName } ?: "")
    }
    var address by remember(savedCustomer?.id) {
        mutableStateOf(initialShip?.address1.orEmpty())
    }
    var city by remember(savedCustomer?.id) {
        mutableStateOf(initialShip?.city.orEmpty())
    }
    var postcode by remember(savedCustomer?.id) {
        mutableStateOf(initialShip?.postcode.orEmpty())
    }
    var email by remember(savedCustomer?.id) {
        mutableStateOf(initialBill?.email?.ifBlank { savedCustomer.email } ?: savedCustomer?.email.orEmpty())
    }
    var phone by remember(savedCustomer?.id) {
        mutableStateOf(initialBill?.phone?.ifBlank { savedCustomer.shipping.phone } ?: "")
    }

    var addressError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var pincodeError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    val paymentMethods = listOf(
        "Razorpay (UPI / Cards / NetBanking)",
        "PhonePe (UPI)",
        "Cash on Delivery (COD)",
        "Direct Bank Transfer"
    )
    var selectedPaymentMethod by remember { mutableStateOf(paymentMethods[0]) }

    val estimatedTax = serverQuote?.tax ?: if (taxPercent > 0.0) ((subtotal - discount).coerceAtLeast(0.0) * taxPercent / 100.0) else 0.0
    val displayShipping = serverQuote?.shipping ?: shippingFee
    val displayDiscount = serverQuote?.discount ?: discount
    val displaySubtotal = serverQuote?.subtotal ?: subtotal
    val quote = serverQuote
    val hasAuthoritativeServerQuote = quote?.isFromServer == true
    val displayMargin = if (isResellerOrder) {
        if (hasAuthoritativeServerQuote) {
            quote.resellerMargin ?: resellerMargin ?: resellerProfit
        } else {
            resellerMargin ?: quote?.resellerMargin ?: resellerProfit
        }
    } else null
    val displayItemCost = (displaySubtotal - displayDiscount).coerceAtLeast(0.0)
    val displayResellerCost = if (hasAuthoritativeServerQuote) {
        quote.resellerCost
    } else {
        (total + estimatedTax).coerceAtLeast(0.0)
    }
    val grandTotal = when {
        hasAuthoritativeServerQuote -> quote.payableTotal
        isResellerOrder && customerCollectTotal != null && customerCollectTotal >= displayResellerCost -> customerCollectTotal
        else -> quote?.payableTotal ?: (total + estimatedTax)
    }
    val busy = isPlacingOrder || (submittedLocally && confirmedOrder == null)

    LaunchedEffect(confirmedOrder) {
        if (confirmedOrder != null) {
            submittedLocally = false
        }
    }

    BackHandler(enabled = true) {
        when {
            confirmedOrder != null -> onDismiss()
            currentStep > 0 && !busy -> currentStep--
            else -> onDismiss()
        }
    }

    fun validateAddressStep(): Boolean {
        var valid = true
        if (firstName.isBlank() || address.isBlank() || city.isBlank()) {
            addressError = "Please complete your name, street address, and city"
            valid = false
        } else {
            addressError = null
        }

        if (!isValidIndianPincode(postcode)) {
            pincodeError = "Enter a valid 6-digit PIN code"
            valid = false
        } else {
            pincodeError = null
        }

        if (!isValidIndianPhone(phone)) {
            phoneError = "Enter a valid 10-digit Indian mobile number"
            valid = false
        } else {
            phoneError = null
        }

        if (email.isBlank() || !email.contains("@") || !email.contains(".")) {
            emailError = "Enter a valid email for your order receipt"
            valid = false
        } else {
            emailError = null
        }
        return valid
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = WorgRadius.sheet, topEnd = WorgRadius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("checkout_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (confirmedOrder != null) {
                CheckoutConfirmationView(
                    order = confirmedOrder,
                    onViewOrder = { onViewConfirmedOrder(confirmedOrder) },
                    onDone = onDismiss
                )
            } else {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = WooPurple,
                        modifier = Modifier.padding(end = 8.dp).size(20.dp)
                    )
                    Text(
                        text = "Secure Checkout",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3-step guided indicator
                CheckoutStepHeader(
                    currentStep = currentStep,
                    onSelectStep = { target ->
                        if (target < currentStep && !busy) {
                            currentStep = target
                        }
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedContent(targetState = currentStep, label = "checkoutStep") { step ->
                    when (step) {
                        0 -> {
                            Column {
                                if (canResell) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isResellerOrder) WooPurple.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isResellerOrder) WooPurple.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_reseller_order_card")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "Placing order for a customer? (Reseller Order)",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = if (isResellerOrder) WooPurple else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Enter your end customer's delivery address below",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = isResellerOrder,
                                                    onCheckedChange = onToggleResellerOrder,
                                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WooPurple),
                                                    modifier = Modifier.testTag("checkout_reseller_toggle")
                                                )
                                            }
                                            if (isResellerOrder) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                OutlinedTextField(
                                                    value = senderName,
                                                    onValueChange = onSenderNameChange,
                                                    label = { Text("From / Sender Name (Optional, white-label slip)") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth().testTag("checkout_sender_name_input")
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isResellerOrder) "End Customer Address" else "Delivery Address",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = WooPurple
                                    )
                                    TextButton(
                                        onClick = onManageAddresses,
                                        modifier = Modifier.testTag("checkout_manage_addresses_btn")
                                    ) {
                                        Icon(Icons.Default.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Saved", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = firstName,
                                        onValueChange = { firstName = it; addressError = null },
                                        label = { Text("First Name") },
                                        modifier = Modifier.weight(1f).testTag("checkout_first_name"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = lastName,
                                        onValueChange = { lastName = it },
                                        label = { Text("Last Name") },
                                        modifier = Modifier.weight(1f).testTag("checkout_last_name"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it; addressError = null },
                                    label = { Text("House / Street / Landmark") },
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_address"),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = city,
                                        onValueChange = { city = it; addressError = null },
                                        label = { Text("City") },
                                        modifier = Modifier.weight(1f).testTag("checkout_city"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = postcode,
                                        onValueChange = {
                                            if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                                postcode = it
                                                pincodeError = null
                                            }
                                        },
                                        label = { Text("PIN Code") },
                                        isError = pincodeError != null,
                                        supportingText = pincodeError?.let { err -> { Text(err) } },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).testTag("checkout_postcode"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                }

                                if (addressError != null) {
                                    Text(
                                        text = addressError ?: "",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it; phoneError = null },
                                    label = { Text("Mobile Number (+91)") },
                                    isError = phoneError != null,
                                    supportingText = phoneError?.let { err -> { Text(err) } },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_phone"),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it; emailError = null },
                                    label = { Text("Email for Receipt") },
                                    isError = emailError != null,
                                    supportingText = emailError?.let { err -> { Text(err) } },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_email"),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                if (isValidIndianPincode(postcode)) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = pincodeDeliveryEstimate(postcode),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WooSuccessGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Button(
                                    onClick = {
                                        if (validateAddressStep()) {
                                            currentStep = 1
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("checkout_next_payment_button")
                                ) {
                                    Text("Continue to Payment", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        1 -> {
                            Column {
                                Text(
                                    text = "Select Payment Method",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = WooPurple
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(6.dp)) {
                                        paymentMethods.forEach { method ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .clickable { selectedPaymentMethod = method }
                                                    .padding(horizontal = 6.dp)
                                            ) {
                                                RadioButton(
                                                    selected = selectedPaymentMethod == method,
                                                    onClick = { selectedPaymentMethod = method },
                                                    colors = RadioButtonDefaults.colors(selectedColor = WooPurple)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = method,
                                                    fontSize = 14.sp,
                                                    fontWeight = if (selectedPaymentMethod == method) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { currentStep = 0 },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(0.42f).height(50.dp)
                                    ) {
                                        Text("Back")
                                    }
                                    Button(
                                        onClick = { currentStep = 2 },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                        modifier = Modifier
                                            .weight(0.58f)
                                            .height(50.dp)
                                            .testTag("checkout_next_confirm_button")
                                    ) {
                                        Text("Review Order", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        else -> {
                            Column {
                                Text(
                                    text = "Review & Confirm",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = WooPurple
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (isResellerOrder) "Deliver to (End Customer)" else "Deliver to",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text("$firstName $lastName".trim(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("$address, $city – $postcode", fontSize = 12.sp)
                                        Text("$phone • $email", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (isResellerOrder && senderName.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "From (Packing Slip): $senderName",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = WooSuccessGreen
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Payment: $selectedPaymentMethod", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = WooPurple)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                val isCod = selectedPaymentMethod.contains("COD", ignoreCase = true) ||
                                    selectedPaymentMethod.contains("Cash", ignoreCase = true)

                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        if (isQuoting) {
                                            Text("Updating live server quote...", fontSize = 11.sp, color = WooPurple)
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        if (isResellerOrder) {
                                            SummaryRow("Item Cost", formatInr(displayItemCost))
                                            if (displayDiscount > 0) {
                                                SummaryRow("Discount", "-${formatInr(displayDiscount)}", valueColor = WooSuccessGreen, bold = true)
                                            }
                                            SummaryRow("Shipping", if (displayShipping == 0.0) "FREE" else formatInr(displayShipping), valueColor = if (displayShipping == 0.0) WooSuccessGreen else null)
                                            if (estimatedTax > 0.0) {
                                                SummaryRow("Tax", formatInr(estimatedTax))
                                            }
                                            SummaryRow("Order Total (Your Cost)", formatInr(displayResellerCost), bold = true)
                                            if (displayMargin != null && displayMargin > 0) {
                                                SummaryRow("Your Margin", "+${formatInr(displayMargin)}", valueColor = WooSuccessGreen, bold = true)
                                            }
                                        } else {
                                            SummaryRow("Subtotal", formatInr(displaySubtotal))
                                            if (displayDiscount > 0) {
                                                SummaryRow("Discount", "-${formatInr(displayDiscount)}", valueColor = WooSuccessGreen, bold = true)
                                            }
                                            SummaryRow("Shipping", if (displayShipping == 0.0) "FREE" else formatInr(displayShipping), valueColor = if (displayShipping == 0.0) WooSuccessGreen else null)
                                            if (estimatedTax > 0.0) {
                                                SummaryRow("Estimated Tax (${taxPercent.toInt()}%)", formatInr(estimatedTax))
                                            }
                                        }

                                        if (isResellerOrder && displayMargin != null && displayMargin > 0) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFE8F5E9),
                                                modifier = Modifier.fillMaxWidth().testTag("checkout_cod_margin_note")
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                                    if (isCod) {
                                                        Text(
                                                            text = "Amount collected from customer: ${formatInr(grandTotal)}",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF166534)
                                                        )
                                                        Text(
                                                            text = "Your margin (+${formatInr(displayMargin)}) is credited after delivery & return window.",
                                                            fontSize = 11.sp,
                                                            color = Color(0xFF2E7D32)
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "Your margin (+${formatInr(displayMargin)}) is tracked in your Reseller Dashboard.",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color(0xFF2E7D32)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isResellerOrder) "Customer Payable Total" else "Total Payable",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(formatInr(grandTotal), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = WooPurple)
                                        }
                                        if (serverQuote?.isFromServer == true) {
                                            Text(
                                                text = "Verified live server quote",
                                                fontSize = 10.sp,
                                                color = WooSuccessGreen
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        enabled = !busy,
                                        onClick = { currentStep = 1 },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(0.32f).height(52.dp)
                                    ) {
                                        Text("Back")
                                    }
                                    Button(
                                        enabled = !busy,
                                        onClick = {
                                            if (!busy) {
                                                submittedLocally = true
                                                val shipping = WooShippingAddress(
                                                    firstName = firstName.trim(),
                                                    lastName = lastName.trim(),
                                                    address1 = address.trim(),
                                                    city = city.trim(),
                                                    postcode = postcode.trim(),
                                                    country = "India",
                                                    email = email.trim(),
                                                    phone = phone.trim()
                                                )
                                                onPlaceOrder(shipping, selectedPaymentMethod)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                                        modifier = Modifier
                                            .weight(0.68f)
                                            .height(52.dp)
                                            .testTag("checkout_place_order_button")
                                    ) {
                                        if (busy) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Placing Order...", fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Place Order (${formatInr(grandTotal)})", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
}

@Composable
private fun CheckoutStepHeader(
    currentStep: Int,
    onSelectStep: (Int) -> Unit
) {
    val steps = listOf("Address", "Payment", "Confirm")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            val completed = index < currentStep
            val active = index == currentStep
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(enabled = completed) { onSelectStep(index) }
                    .padding(vertical = 4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        completed -> WooSuccessGreen
                        active -> WooPurple
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (completed) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        } else {
                            Text(
                                text = "${index + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Normal,
                    color = if (active || completed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (index < steps.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    color = if (index < currentStep) WooSuccessGreen else MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color? = null,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = valueColor ?: MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 13.sp,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CheckoutConfirmationView(
    order: WooOrder,
    onViewOrder: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag("checkout_confirmation_view"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = WooSuccessGreen.copy(alpha = 0.14f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Order placed",
                    tint = WooSuccessGreen,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Order Placed!",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Thank you for shopping with WORGCART. Order ${order.number} is confirmed.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        val isCodOrder = order.paymentMethodTitle.contains("COD", ignoreCase = true) ||
            order.paymentMethodTitle.contains("Cash", ignoreCase = true)
        val marginAmount = order.resellerMargin?.takeIf { it > 0.0 }
        val amountLabel = when {
            order.isResellerOrder && isCodOrder -> "To Collect (COD)"
            order.isResellerOrder -> "Customer Payable"
            isCodOrder -> "Amount Due (COD)"
            else -> "Total Paid"
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Order ID", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(order.number, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(amountLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(order.total), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = WooPurple)
                    }
                }
                if (order.isResellerOrder && marginAmount != null) {
                    val yourCost = (order.total - marginAmount).coerceAtLeast(0.0)
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(8.dp))
                    SummaryRow("Order Total (Your Cost)", formatInr(yourCost))
                    SummaryRow("Your Profit (Margin)", "+${formatInr(marginAmount)}", valueColor = WooSuccessGreen, bold = true)
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onViewOrder,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("checkout_view_order_button")
        ) {
            Text("View Order", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Continue Shopping", fontWeight = FontWeight.SemiBold, color = WooPurple)
        }
    }
}
