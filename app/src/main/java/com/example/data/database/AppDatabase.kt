package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.Addon
import com.example.data.model.CafeSettings
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ProductVariant
import com.example.data.model.Transaction
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionItemAddon

@Database(
    entities = [
        CafeSettings::class,
        Category::class,
        Product::class,
        ProductVariant::class,
        Addon::class,
        Transaction::class,
        TransactionItem::class,
        TransactionItemAddon::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pos_cafe_database.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
