package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        BatchEntity::class,
        MovementEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class FreshShelfDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun batchDao(): BatchDao
    abstract fun movementDao(): MovementDao

    companion object {
        private const val DATABASE_NAME = "freshshelf_local.db"

        @Volatile
        private var instance: FreshShelfDatabase? = null

        fun getInstance(context: Context): FreshShelfDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FreshShelfDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
