package `in`.org.worg.cart.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.Locale

@JsonClass(generateAdapter = true)
data class WooImage(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "src") val src: String = "",
    @Json(name = "alt") val alt: String? = null
)

@JsonClass(generateAdapter = true)
data class WooCategoryRef(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "slug") val slug: String = ""
) {
    val cleanName: String
        get() = name
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#8217;", "'")
            .replace("&nbsp;", " ")
}

@JsonClass(generateAdapter = true)
data class WooCategory(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "image") val image: WooImage? = null,
    @Json(name = "count") val count: Int = 0
) {
    val cleanName: String
        get() = name
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#8217;", "'")
            .replace("&nbsp;", " ")
}

@JsonClass(generateAdapter = true)
data class WooAttribute(
    @Json(name = "name") val name: String = "",
    @Json(name = "options") val options: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WooProduct(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String,
    @Json(name = "slug") val slug: String = "",
    @Json(name = "price") val priceString: String = "0.0",
    @Json(name = "regular_price") val regularPriceString: String = "0.0",
    @Json(name = "sale_price") val salePriceString: String? = null,
    @Json(name = "on_sale") val onSale: Boolean = false,
    @Json(name = "description") val description: String = "",
    @Json(name = "short_description") val shortDescription: String = "",
    @Json(name = "images") val images: List<WooImage> = emptyList(),
    @Json(name = "categories") val categories: List<WooCategoryRef> = emptyList(),
    @Json(name = "average_rating") val averageRatingString: String = "5.0",
    @Json(name = "rating_count") val ratingCount: Int = 0,
    @Json(name = "stock_status") val stockStatus: String = "instock",
    @Json(name = "stock_quantity") val stockQuantity: Int? = null,
    @Json(name = "reseller_price") val resellerPriceString: String? = null,
    @Json(name = "attributes") val attributes: List<WooAttribute> = emptyList(),
    @Json(name = "sku") val sku: String = "",
    val featuredImageUrl: String = "",
    val variationImageUrls: List<String> = emptyList(),
    val vendorId: Int? = null,
    val vendorName: String? = null
) {
    val cleanName: String
        get() = name
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#8217;", "'")
            .replace("&nbsp;", " ")

    val cleanDescription: String
        get() {
            val raw = description.ifBlank { shortDescription }
            return raw.replace(Regex("<[^>]*>"), "")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&#8217;", "'")
                .replace("&nbsp;", " ")
                .trim()
        }

    val price: Double
        get() = priceString.toDoubleOrNull() ?: 0.0

    val regularPrice: Double
        get() = regularPriceString.toDoubleOrNull() ?: price

    val resellerPrice: Double?
        get() = resellerPriceString?.toDoubleOrNull()?.takeIf { it > 0.0 }

    val averageRating: Double
        get() = averageRatingString.toDoubleOrNull() ?: 5.0

    val formattedPrice: String
        get() = if (price % 1.0 == 0.0) "₹${price.toInt()}" else String.format(Locale.US, "₹%.2f", price)

    val formattedRegularPrice: String
        get() = if (regularPrice % 1.0 == 0.0) "₹${regularPrice.toInt()}" else String.format(Locale.US, "₹%.2f", regularPrice)

    val discountPercentage: Int
        get() = if (regularPrice > price && regularPrice > 0) {
            (((regularPrice - price) / regularPrice) * 100).toInt()
        } else {
            0
        }

    val isInStock: Boolean
        get() = stockStatus == "instock"

    val mainImageUrl: String
        get() = featuredImageUrl.ifBlank { images.firstOrNull { it.src.isNotBlank() }?.src.orEmpty() }

    /**
     * Collects featured image, every gallery image, and every unique variation image URL
     * in order, deduplicated, skipping blank or non-http(s) URLs.
     */
    val allUniqueImageUrls: List<String>
        get() {
            val ordered = LinkedHashSet<String>()
            fun addIfValid(raw: String?) {
                val clean = raw?.trim().orEmpty()
                if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
                    ordered.add(clean)
                }
            }
            addIfValid(featuredImageUrl)
            images.forEach { addIfValid(it.src) }
            variationImageUrls.forEach { addIfValid(it) }
            return ordered.toList()
        }
}

data class WooCartItem(
    val id: String,
    val product: WooProduct,
    val quantity: Int,
    val selectedAttributes: Map<String, String> = emptyMap(),
    val resellerPrice: Double? = null
) {
    val originalPrice: Double
        get() = product.price

    val effectivePrice: Double
        get() = resellerPrice ?: originalPrice

    val originalCost: Double
        get() = originalPrice * quantity

    val resellerSellingTotal: Double
        get() = effectivePrice * quantity

    val profitPerItem: Double
        get() = (effectivePrice - originalPrice).coerceAtLeast(0.0)

    val totalProfit: Double
        get() = profitPerItem * quantity

    val itemTotal: Double
        get() = resellerSellingTotal

    val isResellerPriceCustomized: Boolean
        get() = resellerPrice != null && resellerPrice > originalPrice

    val formattedItemTotal: String
        get() = if (itemTotal % 1.0 == 0.0) "₹${itemTotal.toInt()}" else String.format(Locale.US, "₹%.2f", itemTotal)

    val formattedOriginalPrice: String
        get() = if (originalPrice % 1.0 == 0.0) "₹${originalPrice.toInt()}" else String.format(Locale.US, "₹%.2f", originalPrice)

    val formattedEffectivePrice: String
        get() = if (effectivePrice % 1.0 == 0.0) "₹${effectivePrice.toInt()}" else String.format(Locale.US, "₹%.2f", effectivePrice)

    val formattedOriginalCost: String
        get() = if (originalCost % 1.0 == 0.0) "₹${originalCost.toInt()}" else String.format(Locale.US, "₹%.2f", originalCost)

    val formattedProfitPerItem: String
        get() = if (profitPerItem % 1.0 == 0.0) "₹${profitPerItem.toInt()}" else String.format(Locale.US, "₹%.2f", profitPerItem)

    val formattedTotalProfit: String
        get() = if (totalProfit % 1.0 == 0.0) "₹${totalProfit.toInt()}" else String.format(Locale.US, "₹%.2f", totalProfit)
}

data class WooCoupon(
    val code: String,
    val discountPercent: Double = 0.0,
    val fixedDiscount: Double = 0.0,
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class WooOrderLineItem(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "product_id") val productId: Int = 0,
    @Json(name = "quantity") val quantity: Int = 1,
    @Json(name = "price") val price: Double = 0.0,
    @Json(name = "total") val total: Double = 0.0,
    val imageUrl: String? = null,
    val originalPrice: Double? = null,
    val resellerSellingPrice: Double? = null,
    val resellerProfit: Double? = null
) {
    val cleanName: String
        get() = name
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#8217;", "'")
            .replace("&nbsp;", " ")

    val formattedPrice: String
        get() = if (price % 1.0 == 0.0) "₹${price.toInt()}" else String.format(Locale.US, "₹%.2f", price)

    val formattedTotal: String
        get() = if (total % 1.0 == 0.0) "₹${total.toInt()}" else String.format(Locale.US, "₹%.2f", total)

    val isResellerItem: Boolean
        get() = resellerSellingPrice != null && originalPrice != null && resellerSellingPrice > originalPrice
}

@JsonClass(generateAdapter = true)
data class WooShippingAddress(
    @Json(name = "first_name") val firstName: String = "Selva",
    @Json(name = "last_name") val lastName: String = "Rani",
    @Json(name = "address_1") val address1: String = "12 Main Market Road",
    @Json(name = "city") val city: String = "Bangalore",
    @Json(name = "postcode") val postcode: String = "560001",
    @Json(name = "country") val country: String = "India",
    @Json(name = "email") val email: String = "selvarani0216@gmail.com",
    @Json(name = "phone") val phone: String = "+91 98765 43210"
)

@JsonClass(generateAdapter = true)
data class WooOrder(
    @Json(name = "id") val id: Int,
    @Json(name = "number") val number: String,
    @Json(name = "status") val status: String, // pending, processing, on-hold, completed, cancelled
    @Json(name = "date_created") val dateCreated: String,
    @Json(name = "total") val total: Double,
    @Json(name = "shipping_total") val shippingTotal: Double = 0.0,
    @Json(name = "discount_total") val discountTotal: Double = 0.0,
    @Json(name = "payment_method_title") val paymentMethodTitle: String = "Razorpay (UPI / Cards)",
    @Json(name = "line_items") val lineItems: List<WooOrderLineItem> = emptyList(),
    @Json(name = "shipping") val shipping: WooShippingAddress = WooShippingAddress(),
    val billing: WooCustomerAddress = WooCustomerAddress(),
    val trackingCarrier: String? = "BlueDart Logistics",
    val trackingNumber: String? = "BD82947192IN",
    val trackingUrl: String? = "https://track.worg.org.in/BD82947192IN",
    val refundRequested: Boolean = false,
    val refundReason: String? = null,
    val resellerMargin: Double? = null,
    val isResellerOrder: Boolean = false,
    val senderName: String? = null
) {
    val formattedTotal: String
        get() = if (total % 1.0 == 0.0) "₹${total.toInt()}" else String.format(Locale.US, "₹%.2f", total)

    val canCancel: Boolean
        get() = status.lowercase() in listOf("pending", "on-hold")

    val canRefund: Boolean
        get() = status.lowercase() in listOf("completed", "processing") && !refundRequested

    val statusBadgeColorHex: Long
        get() = when (status.lowercase()) {
            "completed" -> 0xFF10B981
            "processing" -> 0xFF7F54B3
            "on-hold" -> 0xFFFFA000
            "cancelled" -> 0xFFEF4444
            else -> 0xFF6B7280
        }
}

data class WooStoreConfig(
    val storeUrl: String = "https://worg.org.in",
    val currencySymbol: String = "₹",
    val isDemoMode: Boolean = false,
    val minAppVersion: String = "1.0.0",
    val codEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val announcementBanner: String? = null,
    val freeShippingThreshold: Double = DEFAULT_FREE_SHIPPING_THRESHOLD,
    val standardShippingFee: Double = DEFAULT_STANDARD_SHIPPING_FEE,
    val estimatedTaxPercent: Double = 0.0
) {
    companion object {
        const val DEFAULT_FREE_SHIPPING_THRESHOLD = 999.0
        const val DEFAULT_STANDARD_SHIPPING_FEE = 49.0
    }
}

data class WooBlogPost(
    val id: Int,
    val title: String,
    val summary: String,
    val content: String,
    val category: String,
    val date: String,
    val readTime: String,
    val imageUrl: String
)

data class HorizonCategoryItem(
    val title: String,
    val colorHex: Long,
    val imageUrl: String,
    val searchKeyword: String
)

enum class WooNavTab(val title: String) {
    CATEGORY("Category"),
    WISHLIST("Wishlist"),
    HOME("Home"),
    CART("Cart"),
    PROFILE("Profile");

    companion object {
        val SHOP get() = HOME
        val EXPLORE get() = CATEGORY
        val ACCOUNT get() = PROFILE
    }
}

@JsonClass(generateAdapter = true)
data class WooCustomerAddress(
    @Json(name = "first_name") val firstName: String = "",
    @Json(name = "last_name") val lastName: String = "",
    @Json(name = "company") val company: String = "",
    @Json(name = "address_1") val address1: String = "",
    @Json(name = "address_2") val address2: String = "",
    @Json(name = "city") val city: String = "",
    @Json(name = "state") val state: String = "",
    @Json(name = "postcode") val postcode: String = "",
    @Json(name = "country") val country: String = "IN",
    @Json(name = "email") val email: String = "",
    @Json(name = "phone") val phone: String = ""
)

@JsonClass(generateAdapter = true)
data class WooCustomer(
    @Json(name = "id") val id: Int = 1,
    @Json(name = "email") val email: String = "selvarani0216@gmail.com",
    @Json(name = "first_name") val firstName: String = "Selva",
    @Json(name = "last_name") val lastName: String = "Rani",
    @Json(name = "username") val username: String = "selvarani0216",
    @Json(name = "role") val role: String = "customer",
    @Json(name = "avatar_url") val avatarUrl: String = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200&q=80",
    @Json(name = "billing") val billing: WooCustomerAddress = WooCustomerAddress(
        firstName = "Selva",
        lastName = "Rani",
        address1 = "12 Main Market Road",
        city = "Bangalore",
        postcode = "560001",
        country = "India",
        email = "selvarani0216@gmail.com",
        phone = "+91 98765 43210"
    ),
    @Json(name = "shipping") val shipping: WooCustomerAddress = WooCustomerAddress(
        firstName = "Selva",
        lastName = "Rani",
        address1 = "12 Main Market Road",
        city = "Bangalore",
        postcode = "560001",
        country = "India",
        phone = "+91 98765 43210"
    ),
    val isConnected: Boolean = true,
    val isResellerMode: Boolean = true,
    val roles: List<String> = emptyList()
) {
    val allRolesNormalized: Set<String>
        get() = buildSet {
            if (role.isNotBlank()) add(role.trim().lowercase(Locale.ROOT))
            roles.forEach { raw ->
                val clean = raw.trim().lowercase(Locale.ROOT)
                if (clean.isNotEmpty()) add(clean)
            }
        }

    val fullName: String
        get() = if (firstName.isBlank() && lastName.isBlank()) username else "$firstName $lastName".trim()

    val isGuest: Boolean
        get() = (role.equals("guest", ignoreCase = true) && roles.isEmpty()) || !isConnected || id == 0

    val isAdmin: Boolean
        get() = !isGuest && (
            "administrator" in allRolesNormalized ||
                "admin" in allRolesNormalized ||
                "shop_manager" in allRolesNormalized
            )

    val isShopManager: Boolean
        get() = !isGuest && "shop_manager" in allRolesNormalized

    val isResellerPending: Boolean
        get() = !isGuest && "reseller_pending" in allRolesNormalized

    val isVendorPending: Boolean
        get() = !isGuest && "vendor_pending" in allRolesNormalized

    val isReseller: Boolean
        get() = !isGuest && ("reseller" in allRolesNormalized || isAdmin || isResellerMode)

    val isVendor: Boolean
        get() = !isGuest && ("vendor" in allRolesNormalized || "seller" in allRolesNormalized)

    val isCustomer: Boolean
        get() = !isGuest && (
            "customer" in allRolesNormalized ||
                isResellerPending ||
                isVendorPending ||
                ("reseller" !in allRolesNormalized && !isVendor && !isAdmin)
            )

    // Strict WordPress Capability Checks for UI Visibility (pending roles never elevate)
    val hasAdminCapability: Boolean
        get() = !isGuest && (
            "administrator" in allRolesNormalized ||
                "admin" in allRolesNormalized ||
                "shop_manager" in allRolesNormalized
            )

    val hasResellerCapability: Boolean
        get() = !isGuest

    val hasVendorCapability: Boolean
        get() = !isGuest && ("vendor" in allRolesNormalized || "seller" in allRolesNormalized || hasAdminCapability)
}

@JsonClass(generateAdapter = true)
data class WooVendor(
    val id: Int,
    val storeName: String,
    val slug: String,
    val ownerName: String,
    val email: String,
    val phone: String,
    val address: String = "104 Commercial Street, Bangalore, KA",
    val businessInfo: String = "GSTIN: 29AABCS1429B1Z8",
    val bio: String = "Authentic handcrafted Indian ethnic fashion, silk wear and accessories.",
    val bannerUrl: String = "https://images.unsplash.com/photo-1441986300917-64674bd600d8?w=1000&q=80",
    val avatarUrl: String = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200&q=80",
    val rating: Double = 4.9,
    val reviewCount: Int = 128,
    val isApproved: Boolean = true,
    val commissionRate: Double = 0.15, // 15% marketplace commission
    val totalSales: Double = 84500.0,
    val totalOrders: Int = 42,
    val availableBalance: Double = 34200.0,
    val pendingBalance: Double = 7600.0,
    val bankName: String = "HDFC Bank Ltd.",
    val accountNumber: String = "••••••••4819",
    val ifscOrUpi: String = "HDFC0001824",
    val shippingPolicy: String = "Dispatched within 24 hours. Free shipping across India on orders above ₹999.",
    val refundPolicy: String = "7-day hassle-free returns on unworn items with tags intact.",
    val cancellationPolicy: String = "Orders can be cancelled before dispatch."
) {
    val formattedSales: String
        get() = if (totalSales % 1.0 == 0.0) "₹${totalSales.toInt()}" else String.format(Locale.US, "₹%.2f", totalSales)

    val formattedAvailableBalance: String
        get() = if (availableBalance % 1.0 == 0.0) "₹${availableBalance.toInt()}" else String.format(Locale.US, "₹%.2f", availableBalance)

    val formattedPendingBalance: String
        get() = if (pendingBalance % 1.0 == 0.0) "₹${pendingBalance.toInt()}" else String.format(Locale.US, "₹%.2f", pendingBalance)
}

data class VendorApplication(
    val storeName: String,
    val ownerName: String,
    val email: String,
    val phone: String,
    val storeAddress: String,
    val businessInfo: String,
    val bankName: String,
    val accountNumber: String,
    val ifscOrUpi: String,
    val category: String = "Fashion & Apparel",
    val agreeToTerms: Boolean = true
)

@JsonClass(generateAdapter = true)
data class WooWithdrawalRequest(
    val id: String,
    val vendorId: Int,
    val amount: Double,
    val date: String,
    val paymentMethod: String = "Bank Transfer (NEFT/RTGS)",
    val status: String = "Processing", // Pending, Processing, Approved, Paid
    val notes: String? = null
) {
    val formattedAmount: String
        get() = if (amount % 1.0 == 0.0) "₹${amount.toInt()}" else String.format(Locale.US, "₹%.2f", amount)
}

/**
 * Reseller Catalog item for custom pricing & product curation
 */
data class ResellerCatalogItem(
    val product: WooProduct,
    val customSellingPrice: Double,
    val dateAdded: String = "Nov 03, 2026",
    val isAvailableForResale: Boolean = true
) {
    val wholesaleCost: Double
        get() = product.price

    val profitPerItem: Double
        get() = (customSellingPrice - wholesaleCost).coerceAtLeast(0.0)

    val formattedSellingPrice: String
        get() = if (customSellingPrice % 1.0 == 0.0) "₹${customSellingPrice.toInt()}" else String.format(Locale.US, "₹%.2f", customSellingPrice)

    val formattedProfitPerItem: String
        get() = if (profitPerItem % 1.0 == 0.0) "₹${profitPerItem.toInt()}" else String.format(Locale.US, "₹%.2f", profitPerItem)
}

/**
 * Reseller Registration Application with admin approval gate
 */
data class ResellerApplication(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val businessOrChannelName: String,
    val socialProfileLink: String = "",
    val expectedMonthlyOrders: String = "10 - 50",
    val bankAccountOrUpi: String = "",
    val status: String = "pending", // pending, approved, rejected
    val dateSubmitted: String = "Nov 03, 2026",
    val cityState: String = "",
    val sellingChannels: List<String> = emptyList(),
    val payoutType: String = "UPI",
    val bankAccountHolder: String = "",
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val rejectionReason: String? = null
)

/**
 * Payout Ledger Entry for Reseller Dashboard
 */
data class ResellerPayoutEntry(
    val id: String,
    val date: String,
    val amount: Double,
    val referenceId: String,
    val destination: String,
    val status: String = "Paid" // Processing, Paid, Failed
)

/**
 * Server-authoritative or locally previewed checkout quote for regular / reseller dropship orders.
 */
data class ResellerCheckoutQuote(
    val subtotal: Double,
    val resellerCost: Double,
    val discount: Double,
    val shipping: Double,
    val tax: Double,
    val payableTotal: Double,
    val resellerMargin: Double?,
    val isFromServer: Boolean = false
)

/**
 * Reseller Profile & Financial Overview
 */
data class ResellerProfile(
    val resellerId: String = "RSL-901",
    val businessName: String = "Selva Resale Hub",
    val totalOrders: Int = 18,
    val completedOrders: Int = 14,
    val pendingOrders: Int = 4,
    val totalSales: Double = 18450.0,
    val totalProfit: Double = 4280.0,
    val availableBalance: Double = 3120.0,
    val pendingBalance: Double = 1160.0,
    val isApproved: Boolean = true,
    val applicationStatus: String = "approved", // none | pending | approved | rejected
    val submittedDate: String? = null,
    val rejectionReason: String? = null,
    val totalPaidOut: Double = 0.0,
    val payoutMethodSummary: String? = null,
    val payouts: List<ResellerPayoutEntry> = emptyList()
) {
    val formattedTotalSales: String
        get() = if (totalSales % 1.0 == 0.0) "₹${totalSales.toInt()}" else String.format(Locale.US, "₹%.2f", totalSales)

    val formattedTotalProfit: String
        get() = if (totalProfit % 1.0 == 0.0) "₹${totalProfit.toInt()}" else String.format(Locale.US, "₹%.2f", totalProfit)

    val formattedAvailableBalance: String
        get() = if (availableBalance % 1.0 == 0.0) "₹${availableBalance.toInt()}" else String.format(Locale.US, "₹%.2f", availableBalance)
}

/**
 * Admin Marketplace Configuration & Platform Controls
 */
data class AdminMarketplaceConfig(
    val defaultVendorCommissionPercent: Double = 15.0,
    val minimumResellerMarkupPercent: Double = 5.0,
    val autoApproveResellers: Boolean = false,
    val autoApproveVendors: Boolean = false,
    val payoutThreshold: Double = 1000.0
)

