package `in`.org.worg.cart.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a WooCommerce product in the local SQLite database.
 * Supports offline catalog browsing, search indexing, and resilient local retrieval.
 */
@Entity(
    tableName = "products",
    indices = [
        Index(value = ["slug"]),
        Index(value = ["vendorId"]),
        Index(value = ["stock_status"]),
        Index(value = ["on_sale"])
    ]
)
data class ProductEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "slug")
    val slug: String = "",

    @ColumnInfo(name = "price_string")
    val priceString: String = "0.0",

    @ColumnInfo(name = "regular_price_string")
    val regularPriceString: String = "0.0",

    @ColumnInfo(name = "sale_price_string")
    val salePriceString: String? = null,

    @ColumnInfo(name = "on_sale")
    val onSale: Boolean = false,

    @ColumnInfo(name = "description")
    val description: String = "",

    @ColumnInfo(name = "short_description")
    val shortDescription: String = "",

    @ColumnInfo(name = "average_rating")
    val averageRating: Double = 5.0,

    @ColumnInfo(name = "rating_count")
    val ratingCount: Int = 0,

    @ColumnInfo(name = "stock_status")
    val stockStatus: String = "instock",

    @ColumnInfo(name = "main_image_url")
    val mainImageUrl: String = "",

    @ColumnInfo(name = "image_urls_json")
    val imageUrlsJson: String = "[]",

    @ColumnInfo(name = "category_ids_json")
    val categoryIdsJson: String = "[]",

    @ColumnInfo(name = "category_names_json")
    val categoryNamesJson: String = "[]",

    @ColumnInfo(name = "attributes_json")
    val attributesJson: String = "[]",

    @ColumnInfo(name = "vendorId")
    val vendorId: Int? = null,

    @ColumnInfo(name = "vendorName")
    val vendorName: String? = null,

    @ColumnInfo(name = "cached_at")
    val cachedAt: Long = System.currentTimeMillis()
)
