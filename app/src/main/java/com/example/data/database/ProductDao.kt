package com.example.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.Addon
import com.example.data.model.Product
import com.example.data.model.ProductVariant
import com.example.data.model.ProductWithVariants
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    // --- Products ---
    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY name ASC")
    fun getActiveProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE categoryId = :categoryId AND isActive = 1 ORDER BY name ASC")
    fun getProductsByCategory(categoryId: Long): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): Product?

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductWithVariantsById(id: Long): ProductWithVariants?

    @Transaction
    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY name ASC")
    fun getActiveProductsWithVariants(): Flow<List<ProductWithVariants>>

    @Transaction
    @Query("SELECT * FROM products WHERE categoryId = :categoryId AND isActive = 1 ORDER BY name ASC")
    fun getActiveProductsWithVariantsByCategory(categoryId: Long): Flow<List<ProductWithVariants>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>): List<Long>

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("UPDATE products SET stock = stock - :quantity, updatedAt = :updatedAt WHERE id = :productId AND trackStock = 1")
    suspend fun deductStock(productId: Long, quantity: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE products SET stock = stock + :quantity, updatedAt = :updatedAt WHERE id = :productId AND trackStock = 1")
    suspend fun restoreStock(productId: Long, quantity: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE products SET stock = :newStock, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun updateStock(productId: Long, newStock: Int, updatedAt: Long = System.currentTimeMillis())

    // --- Variants ---
    @Query("SELECT * FROM product_variants WHERE productId = :productId AND isActive = 1")
    fun getVariantsByProduct(productId: Long): Flow<List<ProductVariant>>

    @Query("SELECT * FROM product_variants WHERE productId = :productId")
    suspend fun getVariantsListByProduct(productId: Long): List<ProductVariant>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariant(variant: ProductVariant): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariants(variants: List<ProductVariant>): List<Long>

    @Update
    suspend fun updateVariant(variant: ProductVariant)

    @Delete
    suspend fun deleteVariant(variant: ProductVariant)

    @Query("DELETE FROM product_variants WHERE productId = :productId")
    suspend fun deleteVariantsByProduct(productId: Long)

    // --- Addons ---
    @Query("SELECT * FROM addons WHERE isActive = 1 ORDER BY name ASC")
    fun getActiveAddons(): Flow<List<Addon>>

    @Query("SELECT * FROM addons ORDER BY id DESC")
    fun getAllAddons(): Flow<List<Addon>>

    @Query("SELECT * FROM addons WHERE id = :id LIMIT 1")
    suspend fun getAddonById(id: Long): Addon?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddon(addon: Addon): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddons(addons: List<Addon>): List<Long>

    @Update
    suspend fun updateAddon(addon: Addon)

    @Delete
    suspend fun deleteAddon(addon: Addon)
}
