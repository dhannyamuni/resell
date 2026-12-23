package `in`.org.worg.cart.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import `in`.org.worg.cart.data.local.converters.RoomConverters
import `in`.org.worg.cart.data.local.dao.CategoryDao
import `in`.org.worg.cart.data.local.dao.ProductDao
import `in`.org.worg.cart.data.local.dao.SyncStateDao
import `in`.org.worg.cart.data.local.dao.WishlistDao
import `in`.org.worg.cart.data.local.entity.CategoryEntity
import `in`.org.worg.cart.data.local.entity.ProductEntity
import `in`.org.worg.cart.data.local.entity.SyncStateEntity
import `in`.org.worg.cart.data.local.entity.WishlistItemEntity

/**
 * Local SQLite Database via Room for offline catalog caching, delta-sync cursors,
 * and persistent wishlist storage.
 */
@Database(
    entities = [
        ProductEntity::class,
        CategoryEntity::class,
        WishlistItemEntity::class,
        SyncStateEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class WorgCartDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao
    abstract fun categoryDao(): CategoryDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun syncStateDao(): SyncStateDao

    companion object {
        const val DATABASE_NAME = "worgcart_catalog.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wishlist_items` (
                        `product_id` INTEGER NOT NULL,
                        `added_at` INTEGER NOT NULL,
                        `synced_with_server` INTEGER NOT NULL,
                        PRIMARY KEY(`product_id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_state` (
                        `resource_key` TEXT NOT NULL,
                        `updated_after_cursor` TEXT,
                        `last_synced_at_ms` INTEGER NOT NULL,
                        `last_page_loaded` INTEGER NOT NULL,
                        `total_pages` INTEGER NOT NULL,
                        PRIMARY KEY(`resource_key`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: WorgCartDatabase? = null

        fun getInstance(context: Context): WorgCartDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WorgCartDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
