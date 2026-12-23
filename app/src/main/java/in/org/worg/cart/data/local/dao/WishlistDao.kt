package `in`.org.worg.cart.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import `in`.org.worg.cart.data.local.entity.WishlistItemEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for local wishlist persistence.
 */
@Dao
interface WishlistDao {

    @Query("SELECT product_id FROM wishlist_items ORDER BY added_at DESC")
    fun observeWishlistProductIds(): Flow<List<Int>>

    @Query("SELECT * FROM wishlist_items ORDER BY added_at DESC")
    suspend fun getAllWishlistItems(): List<WishlistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlistItem(item: WishlistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlistItems(items: List<WishlistItemEntity>)

    @Query("DELETE FROM wishlist_items WHERE product_id = :productId")
    suspend fun removeWishlistItem(productId: Int)

    @Query("DELETE FROM wishlist_items")
    suspend fun clearWishlist()

    @Query("SELECT COUNT(*) FROM wishlist_items")
    suspend fun getWishlistCount(): Int
}
