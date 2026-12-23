package `in`.org.worg.cart.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity storing delta-sync cursors (`updated_after`) and pagination state
 * for offline-first stale-while-revalidate caching.
 */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "resource_key")
    val resourceKey: String,

    @ColumnInfo(name = "updated_after_cursor")
    val updatedAfterCursor: String? = null,

    @ColumnInfo(name = "last_synced_at_ms")
    val lastSyncedAtMs: Long = 0L,

    @ColumnInfo(name = "last_page_loaded")
    val lastPageLoaded: Int = 1,

    @ColumnInfo(name = "total_pages")
    val totalPages: Int = 1
)
