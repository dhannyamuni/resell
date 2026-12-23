package `in`.org.worg.cart.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Data Transfer Objects (DTOs) for WooCommerce REST API (v3)
 * Handles raw JSON serialization and deserialization from the network.
 */

@JsonClass(generateAdapter = true)
data class WooImageDto(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "src") val src: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "alt") val alt: String? = null
)

@JsonClass(generateAdapter = true)
data class WooCategoryRefDto(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "slug") val slug: String? = null
)

@JsonClass(generateAdapter = true)
data class WooAttributeDto(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "position") val position: Int? = null,
    @Json(name = "visible") val visible: Boolean? = null,
    @Json(name = "variation") val variation: Boolean? = null,
    @Json(name = "options") val options: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class WooVendorStoreDto(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "shop_name") val shopName: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "address") val address: String? = null
)

@JsonClass(generateAdapter = true)
data class WooProductDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String? = null,
    @Json(name = "slug") val slug: String? = null,
    @Json(name = "permalink") val permalink: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "featured") val featured: Boolean? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "short_description") val shortDescription: String? = null,
    @Json(name = "sku") val sku: String? = null,
    @Json(name = "price") val price: String? = null,
    @Json(name = "regular_price") val regularPrice: String? = null,
    @Json(name = "sale_price") val salePrice: String? = null,
    @Json(name = "on_sale") val onSale: Boolean? = null,
    @Json(name = "total_sales") val totalSales: Int? = null,
    @Json(name = "stock_quantity") val stockQuantity: Int? = null,
    @Json(name = "stock_status") val stockStatus: String? = null,
    @Json(name = "average_rating") val averageRating: String? = null,
    @Json(name = "rating_count") val ratingCount: Int? = null,
    @Json(name = "categories") val categories: List<WooCategoryRefDto>? = null,
    @Json(name = "images") val images: List<WooImageDto>? = null,
    @Json(name = "attributes") val attributes: List<WooAttributeDto>? = null,
    @Json(name = "store") val store: WooVendorStoreDto? = null
)

@JsonClass(generateAdapter = true)
data class WooCategoryDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String? = null,
    @Json(name = "slug") val slug: String? = null,
    @Json(name = "parent") val parent: Int? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "display") val display: String? = null,
    @Json(name = "image") val image: WooImageDto? = null,
    @Json(name = "menu_order") val menuOrder: Int? = null,
    @Json(name = "count") val count: Int? = null
)
