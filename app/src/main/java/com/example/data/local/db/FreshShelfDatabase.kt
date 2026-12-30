package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        BatchEntity::class,
        MovementEntity::class,
        ShoppingListItemEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class FreshShelfDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun batchDao(): BatchDao
    abstract fun movementDao(): MovementDao
    abstract fun shoppingListDao(): ShoppingListDao

    companion object {
        private const val DATABASE_NAME = "freshshelf_local.db"

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN min_quantity REAL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shopping_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        product_id TEXT,
                        name TEXT NOT NULL,
                        quantity_needed REAL NOT NULL,
                        note TEXT NOT NULL,
                        is_checked INTEGER NOT NULL,
                        is_auto_added INTEGER NOT NULL,
                        auto_reason TEXT,
                        shop TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL,
                        FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shopping_items_shop_is_checked ON shopping_items(shop, is_checked)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shopping_items_product_id ON shopping_items(product_id)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN photo_uri TEXT")
            }
        }

        @Volatile
        private var instance: FreshShelfDatabase? = null

        fun getInstance(context: Context): FreshShelfDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FreshShelfDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
