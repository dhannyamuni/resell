package `in`.org.worg.cart.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity storing locally persisted wishlist product IDs.
 * Syncs with `/wp-json/worgcart/v1/me/wishlist` when the user is signed in.
 */
@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "product_id")
    val productId: Int,

    @ColumnInfo(name = "added_at")
    val addedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "synced_with_server")
    val syncedWithServer: Boolean = false
)
