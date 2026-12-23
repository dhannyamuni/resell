package `in`.org.worg.cart.data.mapper

import `in`.org.worg.cart.data.api.BffCategoryDto
import `in`.org.worg.cart.data.api.BffCheckoutQuoteResponse
import `in`.org.worg.cart.data.api.BffOrderDto
import `in`.org.worg.cart.data.api.BffProductDto
import `in`.org.worg.cart.data.api.BffResellerMeResponse
import `in`.org.worg.cart.data.api.BffUserProfileDto
import `in`.org.worg.cart.data.model.ResellerCheckoutQuote
import `in`.org.worg.cart.data.model.ResellerPayoutEntry
import `in`.org.worg.cart.data.model.ResellerProfile
import `in`.org.worg.cart.data.model.WooAttribute
import `in`.org.worg.cart.data.model.WooCategory
import `in`.org.worg.cart.data.model.WooCategoryRef
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooCustomerAddress
import `in`.org.worg.cart.data.model.WooImage
import `in`.org.worg.cart.data.model.WooOrder
import `in`.org.worg.cart.data.model.WooOrderLineItem
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.data.model.WooShippingAddress

/**
 * Maps zero-trust BFF DTOs (`/wp-json/worgcart/v1/...`) to app domain models.
 */
object WorgCartBffMapper {

    fun toDomain(dto: BffCategoryDto): WooCategory = WooCategory(
        id = dto.id,
        name = dto.name,
        slug = dto.slug,
        image = dto.image?.let { WooImage(id = it.id, src = it.src, alt = it.alt) },
        count = dto.count
    )

    fun toDomain(dto: BffProductDto): WooProduct = WooProduct(
        id = dto.id,
        name = dto.name,
        slug = dto.slug,
        priceString = dto.price,
        regularPriceString = dto.regularPrice,
        salePriceString = dto.salePrice,
        onSale = dto.onSale,
        description = dto.description,
        shortDescription = dto.shortDescription,
        images = dto.images.map { WooImage(id = it.id, src = it.src, alt = it.alt) },
        categories = dto.categories.map { WooCategoryRef(id = it.id, name = it.name, slug = it.slug) },
        averageRatingString = dto.averageRating,
        ratingCount = dto.ratingCount,
        stockStatus = dto.stockStatus,
        resellerPriceString = dto.resellerPrice,
        attributes = dto.attributes.map { WooAttribute(name = it.name, options = it.options) },
        sku = dto.sku.orEmpty(),
        featuredImageUrl = dto.featuredImage.orEmpty(),
        variationImageUrls = dto.variations.mapNotNull { v ->
            v.image?.src?.takeIf { it.isNotBlank() } ?: v.imageUrl?.takeIf { it.isNotBlank() }
        }.distinct(),
        vendorId = dto.vendor?.id,
        vendorName = dto.vendor?.storeName
    )

    fun toDomain(dto: BffUserProfileDto): WooCustomer {
        val primaryRole = resolvePrimaryRole(dto.roles)
        return WooCustomer(
            id = dto.id,
            email = dto.email,
            firstName = dto.firstName,
            lastName = dto.lastName,
            username = dto.email.substringBefore("@").ifBlank { "user_${dto.id}" },
            role = primaryRole,
            avatarUrl = dto.avatarUrl.orEmpty(),
            billing = WooCustomerAddress(
                firstName = dto.firstName,
                lastName = dto.lastName,
                email = dto.email,
                phone = dto.phone
            ),
            shipping = WooCustomerAddress(
                firstName = dto.firstName,
                lastName = dto.lastName,
                phone = dto.phone
            ),
            isConnected = true,
            isResellerMode = primaryRole.equals("reseller", ignoreCase = true)
        )
    }

    fun toDomain(dto: BffOrderDto): WooOrder = WooOrder(
        id = dto.id,
        number = dto.number.ifBlank { "#${dto.id}" },
        status = dto.status,
        total = dto.total,
        dateCreated = dto.dateCreated,
        paymentMethodTitle = dto.paymentMethodTitle,
        lineItems = dto.lineItems.map { item ->
            WooOrderLineItem(
                id = item.id,
                name = item.name,
                productId = item.productId,
                quantity = item.quantity,
                price = item.unitPrice,
                total = item.total,
                imageUrl = item.imageUrl.orEmpty()
            )
        },
        shipping = dto.shipping?.let { addr ->
            WooShippingAddress(
                firstName = addr.firstName,
                lastName = addr.lastName,
                address1 = addr.address1,
                city = addr.city,
                postcode = addr.postcode,
                country = addr.country,
                phone = addr.phone,
                email = addr.email
            )
        } ?: WooShippingAddress(),
        discountTotal = dto.discountTotal,
        shippingTotal = dto.shippingTotal,
        trackingCarrier = dto.courierName,
        trackingNumber = dto.trackingId,
        trackingUrl = dto.trackingId?.let { "https://track.worg.org.in/$it" },
        resellerMargin = dto.resellerMargin,
        isResellerOrder = dto.isResellerOrder || (dto.resellerMargin != null && dto.resellerMargin > 0),
        senderName = dto.senderName
    )

    fun toDomain(dto: BffResellerMeResponse): ResellerProfile = ResellerProfile(
        resellerId = dto.resellerId.orEmpty().ifBlank { "Pending" },
        businessName = dto.businessName.orEmpty().ifBlank { "WORGCART Reseller" },
        totalOrders = dto.totalOrders,
        completedOrders = dto.completedOrders,
        pendingOrders = dto.pendingOrders,
        totalSales = dto.totalSales,
        totalProfit = dto.totalProfit,
        availableBalance = dto.availableBalance,
        pendingBalance = dto.pendingBalance,
        isApproved = dto.applicationStatus.equals("approved", ignoreCase = true),
        applicationStatus = dto.applicationStatus.lowercase(),
        submittedDate = dto.submittedAt,
        rejectionReason = dto.rejectionReason,
        totalPaidOut = dto.totalPaidOut,
        payoutMethodSummary = dto.payoutSummary,
        payouts = dto.payouts.map { p ->
            ResellerPayoutEntry(
                id = p.id,
                date = p.date,
                amount = p.amount,
                referenceId = p.referenceId,
                destination = p.destination,
                status = p.status.replaceFirstChar { it.uppercase() }
            )
        }
    )

    fun toDomain(dto: BffCheckoutQuoteResponse, resellerCost: Double): ResellerCheckoutQuote =
        ResellerCheckoutQuote(
            subtotal = dto.subtotal,
            resellerCost = resellerCost,
            discount = dto.discount,
            shipping = dto.shipping,
            tax = dto.tax,
            payableTotal = dto.payableTotal,
            resellerMargin = dto.resellerMargin,
            isFromServer = true
        )

    private fun resolvePrimaryRole(roles: List<String>): String {
        val normalized = roles.map { it.lowercase() }.toSet()
        return when {
            "administrator" in normalized -> "administrator"
            "shop_manager" in normalized -> "shop_manager"
            "vendor" in normalized -> "vendor"
            "reseller" in normalized -> "reseller"
            "vendor_pending" in normalized -> "vendor_pending"
            "reseller_pending" in normalized -> "reseller_pending"
            "customer" in normalized -> "customer"
            else -> "customer"
        }
    }
}
