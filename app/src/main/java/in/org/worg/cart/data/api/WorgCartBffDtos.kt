package `in`.org.worg.cart.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ---------------------------------------------------------------------------
// Generic Sync & Pagination Envelopes
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffMessageResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class BffCatalogCategoriesResponse(
    @Json(name = "items") val items: List<BffCategoryDto> = emptyList(),
    @Json(name = "sync_cursor") val syncCursor: String? = null
)

@JsonClass(generateAdapter = true)
data class BffCatalogProductsResponse(
    @Json(name = "items") val items: List<BffProductDto> = emptyList(),
    @Json(name = "page") val page: Int = 1,
    @Json(name = "per_page") val perPage: Int = 30,
    @Json(name = "total") val total: Int = 0,
    @Json(name = "total_pages") val totalPages: Int = 1,
    @Json(name = "sync_cursor") val syncCursor: String? = null
)

@JsonClass(generateAdapter = true)
data class BffPagedResponse<T>(
    @Json(name = "items") val items: List<T> = emptyList(),
    @Json(name = "page") val page: Int = 1,
    @Json(name = "per_page") val perPage: Int = 20,
    @Json(name = "total") val total: Int = 0,
    @Json(name = "total_pages") val totalPages: Int = 1
)

// ---------------------------------------------------------------------------
// A. Public Catalog, Content & Storefronts
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffImageDto(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "src") val src: String = "",
    @Json(name = "alt") val alt: String? = null
)

@JsonClass(generateAdapter = true)
data class BffCategoryRefDto(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "slug") val slug: String = ""
)

@JsonClass(generateAdapter = true)
data class BffCategoryDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "parent") val parent: Int = 0,
    @Json(name = "image") val image: BffImageDto? = null,
    @Json(name = "count") val count: Int = 0,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class BffAttributeDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "options") val options: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BffSpecRowDto(
    @Json(name = "label") val label: String,
    @Json(name = "value") val value: String
)

@JsonClass(generateAdapter = true)
data class BffVendorSummaryDto(
    @Json(name = "id") val id: Int,
    @Json(name = "store_name") val storeName: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "rating") val rating: Double = 0.0,
    @Json(name = "avatar_url") val avatarUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class BffProductVariationDto(
    @Json(name = "id") val id: Int,
    @Json(name = "price") val price: String = "0.00",
    @Json(name = "regular_price") val regularPrice: String = "0.00",
    @Json(name = "reseller_price") val resellerPrice: String? = null,
    @Json(name = "stock_status") val stockStatus: String = "instock",
    @Json(name = "attributes") val attributes: Map<String, String> = emptyMap(),
    @Json(name = "image") val image: BffImageDto? = null,
    @Json(name = "image_url") val imageUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class BffProductDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "sku") val sku: String? = null,
    @Json(name = "price") val price: String = "0.00",
    @Json(name = "regular_price") val regularPrice: String = "0.00",
    @Json(name = "sale_price") val salePrice: String? = null,
    @Json(name = "reseller_price") val resellerPrice: String? = null,
    @Json(name = "on_sale") val onSale: Boolean = false,
    @Json(name = "description") val description: String = "",
    @Json(name = "short_description") val shortDescription: String = "",
    @Json(name = "featured_image") val featuredImage: String? = null,
    @Json(name = "images") val images: List<BffImageDto> = emptyList(),
    @Json(name = "categories") val categories: List<BffCategoryRefDto> = emptyList(),
    @Json(name = "average_rating") val averageRating: String = "0.0",
    @Json(name = "rating_count") val ratingCount: Int = 0,
    @Json(name = "stock_status") val stockStatus: String = "instock",
    @Json(name = "attributes") val attributes: List<BffAttributeDto> = emptyList(),
    @Json(name = "specs") val specs: List<BffSpecRowDto> = emptyList(),
    @Json(name = "variations") val variations: List<BffProductVariationDto> = emptyList(),
    @Json(name = "vendor") val vendor: BffVendorSummaryDto? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class BffVendorStorefrontDto(
    @Json(name = "id") val id: Int,
    @Json(name = "store_name") val storeName: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "bio") val bio: String = "",
    @Json(name = "banner_url") val bannerUrl: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "rating") val rating: Double = 0.0,
    @Json(name = "review_count") val reviewCount: Int = 0,
    @Json(name = "shipping_policy") val shippingPolicy: String = "",
    @Json(name = "refund_policy") val refundPolicy: String = "",
    @Json(name = "products_endpoint") val productsEndpoint: String? = null
)

@JsonClass(generateAdapter = true)
data class BffBlogPostDto(
    @Json(name = "id") val id: Int,
    @Json(name = "title") val title: String = "",
    @Json(name = "summary") val summary: String = "",
    @Json(name = "content_html") val contentHtml: String = "",
    @Json(name = "category") val category: String = "",
    @Json(name = "published_at") val publishedAt: String = "",
    @Json(name = "read_time") val readTime: String = "",
    @Json(name = "featured_media_url") val featuredMediaUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class BffPublicConfigResponse(
    @Json(name = "currency_code") val currencyCode: String = "INR",
    @Json(name = "currency_symbol") val currencySymbol: String = "₹",
    @Json(name = "active_shipping_zones") val activeShippingZones: List<String> = emptyList(),
    @Json(name = "cod_enabled") val codEnabled: Boolean = true,
    @Json(name = "payment_providers") val paymentProviders: List<String> = emptyList(),
    @Json(name = "min_app_version") val minAppVersion: String = "1.0.0",
    @Json(name = "maintenance_mode") val maintenanceMode: Boolean = false,
    @Json(name = "announcement_banner") val announcementBanner: String? = null,
    @Json(name = "free_shipping_threshold") val freeShippingThreshold: Double? = null,
    @Json(name = "standard_shipping_fee") val standardShippingFee: Double? = null
)

// ---------------------------------------------------------------------------
// B. Auth, Profile & Addresses
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffFirebaseExchangeRequest(
    @Json(name = "id_token") val idToken: String
)

@JsonClass(generateAdapter = true)
data class BffLoginRequest(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class BffRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class BffLogoutRequest(
    @Json(name = "refresh_token") val refreshToken: String? = null
)

@JsonClass(generateAdapter = true)
data class BffAuthTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "expires_in") val expiresIn: Long = 1200L,
    @Json(name = "token_type") val tokenType: String = "Bearer",
    @Json(name = "user") val user: BffUserProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class BffUserProfileDto(
    @Json(name = "id") val id: Int,
    @Json(name = "email") val email: String = "",
    @Json(name = "first_name") val firstName: String = "",
    @Json(name = "last_name") val lastName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "roles") val roles: List<String> = emptyList(),
    @Json(name = "vendor_id") val vendorId: Int? = null,
    @Json(name = "reseller_id") val resellerId: String? = null,
    @Json(name = "application_statuses") val applicationStatuses: Map<String, String> = emptyMap(),
    @Json(name = "unread_notifications") val unreadNotifications: Int = 0
)

@JsonClass(generateAdapter = true)
data class BffUpdateProfileRequest(
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class BffChangePasswordRequest(
    @Json(name = "current_password") val currentPassword: String,
    @Json(name = "new_password") val newPassword: String
)

@JsonClass(generateAdapter = true)
data class BffAddressDto(
    @Json(name = "key") val key: String = "shipping",
    @Json(name = "type") val type: String = "shipping", // billing | shipping
    @Json(name = "first_name") val firstName: String = "",
    @Json(name = "last_name") val lastName: String = "",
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
data class BffNotificationDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String = "",
    @Json(name = "body") val body: String = "",
    @Json(name = "type") val type: String = "order",
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class BffWishlistResponse(
    @Json(name = "product_ids") val productIds: List<Int> = emptyList(),
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class BffWishlistUpdateRequest(
    @Json(name = "product_ids") val productIds: List<Int>
)

// ---------------------------------------------------------------------------
// C. Cart Quote, Checkout, Orders, Invoices & Refunds
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffCartItemInputDto(
    @Json(name = "product_id") val productId: Int,
    @Json(name = "variation_id") val variationId: Int? = null,
    @Json(name = "qty") val qty: Int
)

@JsonClass(generateAdapter = true)
data class BffCheckoutQuoteRequest(
    @Json(name = "items") val items: List<BffCartItemInputDto>,
    @Json(name = "coupon_code") val couponCode: String? = null,
    @Json(name = "address_id") val addressId: String? = null,
    @Json(name = "as_reseller") val asReseller: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BffCheckoutQuoteResponse(
    @Json(name = "currency_code") val currencyCode: String = "INR",
    @Json(name = "subtotal") val subtotal: Double = 0.0,
    @Json(name = "discount") val discount: Double = 0.0,
    @Json(name = "shipping") val shipping: Double = 0.0,
    @Json(name = "tax") val tax: Double = 0.0,
    @Json(name = "payable_total") val payableTotal: Double = 0.0,
    @Json(name = "reseller_margin") val resellerMargin: Double? = null,
    @Json(name = "applied_coupon") val appliedCoupon: String? = null
)

@JsonClass(generateAdapter = true)
data class BffCreateOrderRequest(
    @Json(name = "items") val items: List<BffCartItemInputDto>,
    @Json(name = "coupon_code") val couponCode: String? = null,
    @Json(name = "address_id") val addressId: String? = null,
    @Json(name = "shipping_address") val shippingAddress: BffAddressDto? = null,
    @Json(name = "payment_method") val paymentMethod: String = "cod",
    @Json(name = "as_reseller") val asReseller: Boolean = false,
    @Json(name = "sender_name") val senderName: String? = null
)

@JsonClass(generateAdapter = true)
data class BffCreateOrderResponse(
    @Json(name = "order_id") val orderId: Int,
    @Json(name = "order_number") val orderNumber: String = "",
    @Json(name = "status") val status: String = "pending",
    @Json(name = "payable_total") val payableTotal: Double = 0.0,
    @Json(name = "checkout_url") val checkoutUrl: String? = null,
    @Json(name = "payment_intent_id") val paymentIntentId: String? = null
)

@JsonClass(generateAdapter = true)
data class BffOrderLineItemDto(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "product_id") val productId: Int = 0,
    @Json(name = "variation_id") val variationId: Int? = null,
    @Json(name = "name") val name: String = "",
    @Json(name = "quantity") val quantity: Int = 1,
    @Json(name = "unit_price") val unitPrice: Double = 0.0,
    @Json(name = "total") val total: Double = 0.0,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "vendor_id") val vendorId: Int? = null,
    @Json(name = "tracking_id") val trackingId: String? = null,
    @Json(name = "courier_name") val courierName: String? = null
)

@JsonClass(generateAdapter = true)
data class BffOrderDto(
    @Json(name = "id") val id: Int,
    @Json(name = "number") val number: String = "",
    @Json(name = "status") val status: String = "pending",
    @Json(name = "total") val total: Double = 0.0,
    @Json(name = "subtotal") val subtotal: Double = 0.0,
    @Json(name = "discount_total") val discountTotal: Double = 0.0,
    @Json(name = "shipping_total") val shippingTotal: Double = 0.0,
    @Json(name = "tax_total") val taxTotal: Double = 0.0,
    @Json(name = "currency") val currency: String = "INR",
    @Json(name = "date_created") val dateCreated: String = "",
    @Json(name = "payment_method_title") val paymentMethodTitle: String = "",
    @Json(name = "tracking_id") val trackingId: String? = null,
    @Json(name = "courier_name") val courierName: String? = null,
    @Json(name = "allowed_actions") val allowedActions: List<String> = emptyList(),
    @Json(name = "line_items") val lineItems: List<BffOrderLineItemDto> = emptyList(),
    @Json(name = "shipping") val shipping: BffAddressDto? = null,
    @Json(name = "reseller_margin") val resellerMargin: Double? = null,
    @Json(name = "is_reseller_order") val isResellerOrder: Boolean = false,
    @Json(name = "sender_name") val senderName: String? = null
)

@JsonClass(generateAdapter = true)
data class BffInvoiceLineDto(
    @Json(name = "name") val name: String,
    @Json(name = "hsn_code") val hsnCode: String? = null,
    @Json(name = "qty") val qty: Int = 1,
    @Json(name = "unit_price") val unitPrice: Double = 0.0,
    @Json(name = "tax_rate_percent") val taxRatePercent: Double = 0.0,
    @Json(name = "tax_amount") val taxAmount: Double = 0.0,
    @Json(name = "line_total") val lineTotal: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class BffInvoiceResponse(
    @Json(name = "invoice_number") val invoiceNumber: String,
    @Json(name = "order_id") val orderId: Int,
    @Json(name = "issued_at") val issuedAt: String = "",
    @Json(name = "billing") val billing: BffAddressDto? = null,
    @Json(name = "shipping") val shipping: BffAddressDto? = null,
    @Json(name = "lines") val lines: List<BffInvoiceLineDto> = emptyList(),
    @Json(name = "subtotal") val subtotal: Double = 0.0,
    @Json(name = "tax_total") val taxTotal: Double = 0.0,
    @Json(name = "grand_total") val grandTotal: Double = 0.0,
    @Json(name = "signed_pdf_url") val signedPdfUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class BffRefundRequestPayload(
    @Json(name = "reason") val reason: String,
    @Json(name = "evidence_upload_id") val evidenceUploadId: String? = null
)

@JsonClass(generateAdapter = true)
data class BffRefundRequestDto(
    @Json(name = "id") val id: String,
    @Json(name = "order_id") val orderId: Int,
    @Json(name = "reason") val reason: String = "",
    @Json(name = "status") val status: String = "pending",
    @Json(name = "requested_amount") val requestedAmount: Double = 0.0,
    @Json(name = "created_at") val createdAt: String = ""
)

// ---------------------------------------------------------------------------
// D. Reseller Flow
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffResellerApplyRequest(
    @Json(name = "business_name") val businessName: String,
    @Json(name = "social_profile_link") val socialProfileLink: String? = null,
    @Json(name = "expected_monthly_orders") val expectedMonthlyOrders: String? = null,
    @Json(name = "payout_upi_or_bank") val payoutUpiOrBank: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "city_state") val cityState: String? = null,
    @Json(name = "selling_channels") val sellingChannels: List<String> = emptyList(),
    @Json(name = "payout_type") val payoutType: String = "upi",
    @Json(name = "bank_account_holder") val bankAccountHolder: String? = null,
    @Json(name = "bank_account_number") val bankAccountNumber: String? = null,
    @Json(name = "bank_ifsc") val bankIfsc: String? = null
)

@JsonClass(generateAdapter = true)
data class BffResellerPayoutDto(
    @Json(name = "id") val id: String,
    @Json(name = "date") val date: String = "",
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "reference_id") val referenceId: String = "",
    @Json(name = "destination") val destination: String = "",
    @Json(name = "status") val status: String = "paid"
)

@JsonClass(generateAdapter = true)
data class BffResellerMeResponse(
    @Json(name = "reseller_id") val resellerId: String? = null,
    @Json(name = "business_name") val businessName: String? = null,
    @Json(name = "application_status") val applicationStatus: String = "none", // none | pending | approved | rejected
    @Json(name = "submitted_at") val submittedAt: String? = null,
    @Json(name = "rejection_reason") val rejectionReason: String? = null,
    @Json(name = "tier") val tier: String = "standard",
    @Json(name = "total_orders") val totalOrders: Int = 0,
    @Json(name = "completed_orders") val completedOrders: Int = 0,
    @Json(name = "pending_orders") val pendingOrders: Int = 0,
    @Json(name = "available_balance") val availableBalance: Double = 0.0,
    @Json(name = "pending_balance") val pendingBalance: Double = 0.0,
    @Json(name = "total_paid_out") val totalPaidOut: Double = 0.0,
    @Json(name = "total_sales") val totalSales: Double = 0.0,
    @Json(name = "total_profit") val totalProfit: Double = 0.0,
    @Json(name = "payout_summary") val payoutSummary: String? = null,
    @Json(name = "payouts") val payouts: List<BffResellerPayoutDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BffResellerPriceLookupDto(
    @Json(name = "product_id") val productId: Int,
    @Json(name = "retail_price") val retailPrice: Double = 0.0,
    @Json(name = "wholesale_price") val wholesalePrice: Double = 0.0,
    @Json(name = "suggested_margin") val suggestedMargin: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class BffResellerCatalogPricingResponse(
    @Json(name = "items") val items: List<BffResellerPriceLookupDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BffResellerDropshipOrderRequest(
    @Json(name = "items") val items: List<BffCartItemInputDto>,
    @Json(name = "buyer_shipping_address") val buyerShippingAddress: BffAddressDto,
    @Json(name = "payment_method") val paymentMethod: String = "cod",
    @Json(name = "coupon_code") val couponCode: String? = null,
    @Json(name = "sender_name") val senderName: String? = null
)

// ---------------------------------------------------------------------------
// E. Vendor Flow
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffVendorApplyRequest(
    @Json(name = "store_name") val storeName: String,
    @Json(name = "slug") val slug: String,
    @Json(name = "business_info") val businessInfo: String,
    @Json(name = "support_email") val supportEmail: String,
    @Json(name = "phone") val phone: String
)

@JsonClass(generateAdapter = true)
data class BffVendorStoreProfileDto(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "store_name") val storeName: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "banner_url") val bannerUrl: String? = null,
    @Json(name = "logo_url") val logoUrl: String? = null,
    @Json(name = "support_email") val supportEmail: String? = null,
    @Json(name = "shipping_policy") val shippingPolicy: String? = null,
    @Json(name = "status") val status: String = "pending"
)

@JsonClass(generateAdapter = true)
data class BffVendorProductUpsertRequest(
    @Json(name = "name") val name: String,
    @Json(name = "regular_price") val regularPrice: String,
    @Json(name = "sale_price") val salePrice: String? = null,
    @Json(name = "description") val description: String = "",
    @Json(name = "category_ids") val categoryIds: List<Int> = emptyList(),
    @Json(name = "stock_status") val stockStatus: String = "instock"
)

@JsonClass(generateAdapter = true)
data class BffVendorFulfillmentRequest(
    @Json(name = "courier_name") val courierName: String,
    @Json(name = "tracking_id") val trackingId: String,
    @Json(name = "status") val status: String = "shipped"
)

@JsonClass(generateAdapter = true)
data class BffVendorPayoutEntryDto(
    @Json(name = "id") val id: String,
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "commission_deducted") val commissionDeducted: Double = 0.0,
    @Json(name = "status") val status: String = "pending",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class BffVendorPayoutsResponse(
    @Json(name = "available_balance") val availableBalance: Double = 0.0,
    @Json(name = "pending_balance") val pendingBalance: Double = 0.0,
    @Json(name = "commission_rate_percent") val commissionRatePercent: Double = 15.0,
    @Json(name = "ledger") val ledger: List<BffVendorPayoutEntryDto> = emptyList()
)

// ---------------------------------------------------------------------------
// F. Admin & Store Settings Flow
// ---------------------------------------------------------------------------

@JsonClass(generateAdapter = true)
data class BffAdminDashboardResponse(
    @Json(name = "total_revenue") val totalRevenue: Double = 0.0,
    @Json(name = "orders_by_status") val ordersByStatus: Map<String, Int> = emptyMap(),
    @Json(name = "pending_vendor_applications") val pendingVendorApplications: Int = 0,
    @Json(name = "pending_reseller_applications") val pendingResellerApplications: Int = 0,
    @Json(name = "open_refund_requests") val openRefundRequests: Int = 0
)

@JsonClass(generateAdapter = true)
data class BffAdminApplicationDto(
    @Json(name = "id") val id: String,
    @Json(name = "type") val type: String, // vendor | reseller
    @Json(name = "user_id") val userId: Int,
    @Json(name = "display_name") val displayName: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "business_name") val businessName: String = "",
    @Json(name = "status") val status: String = "pending",
    @Json(name = "submitted_at") val submittedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class BffAdminDecisionRequest(
    @Json(name = "decision") val decision: String, // approve | reject
    @Json(name = "reason") val reason: String? = null
)

@JsonClass(generateAdapter = true)
data class BffAdminStoreSettingsDto(
    @Json(name = "min_app_version") val minAppVersion: String = "1.0.0",
    @Json(name = "maintenance_mode") val maintenanceMode: Boolean = false,
    @Json(name = "default_vendor_commission_percent") val defaultVendorCommissionPercent: Double = 15.0,
    @Json(name = "cod_enabled") val codEnabled: Boolean = true,
    @Json(name = "auto_approve_vendors") val autoApproveVendors: Boolean = false,
    @Json(name = "auto_approve_resellers") val autoApproveResellers: Boolean = false,
    @Json(name = "announcement_banner") val announcementBanner: String? = null
)
