package `in`.org.worg.cart.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import `in`.org.worg.cart.data.local.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for delta-sync cursor and pagination metadata.
 */
@Dao
interface SyncStateDao {

    @Query("SELECT * FROM sync_state WHERE resource_key = :key LIMIT 1")
    fun observeSyncState(key: String): Flow<SyncStateEntity?>

    @Query("SELECT * FROM sync_state WHERE resource_key = :key LIMIT 1")
    suspend fun getSyncState(key: String): SyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncState(state: SyncStateEntity)

    @Query("DELETE FROM sync_state WHERE resource_key = :key")
    suspend fun deleteSyncState(key: String)
}
