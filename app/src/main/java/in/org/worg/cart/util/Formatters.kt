package `in`.org.worg.cart.util

import java.text.NumberFormat
import java.util.Locale

private val indianLocale: Locale = Locale("en", "IN")

/**
 * Formats an amount in crisp Indian Rupee notation (e.g. ₹1,299, ₹84,500, ₹1,250.50).
 */
fun formatInr(amount: Double, showDecimalsIfNonZero: Boolean = true): String {
    val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
        val hasDecimals = showDecimalsIfNonZero && (amount % 1.0 != 0.0)
        minimumFractionDigits = if (hasDecimals) 2 else 0
        maximumFractionDigits = if (hasDecimals) 2 else 0
    }
    val safe = if (amount < 0) -amount else amount
    val prefix = if (amount < 0) "-₹" else "₹"
    return "$prefix${formatter.format(safe)}"
}

/**
 * Converts technical HTTP/network errors into concise, friendly user-facing messages.
 */
fun friendlyErrorMessage(raw: String?): String {
    if (raw.isNullOrBlank()) {
        return "We couldn't load the latest updates right now. Please try again."
    }
    val lower = raw.lowercase(Locale.US)
    return when {
        "unknownhost" in lower || "network" in lower || "unable to resolve" in lower || "offline" in lower ->
            "You appear to be offline. Check your connection and try again."
        "timeout" in lower || "timed out" in lower ->
            "The store is taking too long to respond. Please try again in a moment."
        "401" in lower || "unauthorized" in lower || "expired" in lower ->
            "Your session has expired. Please sign in again to continue."
        "403" in lower || "forbidden" in lower ->
            "You don't have permission to access this section right now."
        "404" in lower || "not found" in lower ->
            "We couldn't find that item right now. It may have been updated or moved."
        "429" in lower || "too many" in lower ->
            "Too many requests at once. Please wait a moment and try again."
        "500" in lower || "502" in lower || "503" in lower || "504" in lower || "server" in lower ->
            "Our store is temporarily busy. Please try again shortly."
        "http " in lower || "exception" in lower || "json" in lower || "eof" in lower ->
            "Something went wrong while connecting to the store. Please try again."
        else -> raw
    }
}

/**
 * Validates Indian mobile numbers (10 digits starting 6–9, ignoring +91/0/spaces/hyphens).
 */
fun isValidIndianPhone(raw: String): Boolean {
    val digits = raw.filter { it.isDigit() }
    val normalized = when {
        digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
        digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
        else -> digits
    }
    return normalized.length == 10 && normalized.first() in '6'..'9'
}

/**
 * Validates Indian 6-digit postal PIN codes (cannot start with 0).
 */
fun isValidIndianPincode(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.length == 6 && trimmed.all { it.isDigit() } && trimmed.first() != '0'
}

/**
 * Returns a helpful estimated delivery window for a validated 6-digit Indian PIN code.
 */
fun pincodeDeliveryEstimate(pincode: String): String {
    if (!isValidIndianPincode(pincode)) return ""
    return when (pincode.first()) {
        '1', '4', '5', '6' -> "Express delivery in 2–3 business days"
        '2', '3', '7' -> "Standard delivery in 3–5 business days"
        else -> "Delivery in 4–6 business days"
    }
}
