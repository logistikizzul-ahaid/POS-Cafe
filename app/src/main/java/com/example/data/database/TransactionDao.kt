package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.PaymentMethodSales
import com.example.data.model.TopProductSales
import com.example.data.model.Transaction as PosTransaction
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionItemAddon
import com.example.data.model.TransactionWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: PosTransaction): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionItems(items: List<TransactionItem>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionItemAddons(addons: List<TransactionItemAddon>): List<Long>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC")
    fun getAllTransactionsWithDetails(): Flow<List<TransactionWithDetails>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionWithDetailsById(id: Long): TransactionWithDetails?

    @Transaction
    @Query("SELECT * FROM transactions WHERE transactionNumber = :txNumber LIMIT 1")
    suspend fun getTransactionByNumber(txNumber: String): TransactionWithDetails?

    @Transaction
    @Query("SELECT * FROM transactions WHERE transactionDate >= :startDate AND transactionDate <= :endDate ORDER BY transactionDate DESC")
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<TransactionWithDetails>>

    @Query("SELECT COUNT(*) FROM transactions WHERE transactionNumber LIKE :datePrefix || '%'")
    suspend fun getDailyTransactionCount(datePrefix: String): Int

    @Query("UPDATE transactions SET status = 'VOID', voidReason = :reason, voidDate = :timestamp WHERE id = :id")
    suspend fun voidTransaction(id: Long, reason: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE transactions SET status = 'REFUNDED', refundReason = :reason, refundDate = :timestamp WHERE id = :id")
    suspend fun refundTransaction(id: Long, reason: String, timestamp: Long = System.currentTimeMillis())

    @Query("""
        SELECT ti.productId, ti.productName, SUM(ti.quantity) as totalQuantity, SUM(ti.subtotal) as totalRevenue
        FROM transaction_items ti
        INNER JOIN transactions t ON ti.transactionId = t.id
        WHERE t.status = 'COMPLETED' AND t.transactionDate >= :startDate AND t.transactionDate <= :endDate
        GROUP BY ti.productId, ti.productName
        ORDER BY totalQuantity DESC
        LIMIT :limit
    """)
    suspend fun getTopSellingProducts(startDate: Long, endDate: Long, limit: Int = 10): List<TopProductSales>

    @Query("""
        SELECT paymentMethod as method, COUNT(*) as count, SUM(grandTotal) as totalAmount
        FROM transactions
        WHERE status = 'COMPLETED' AND transactionDate >= :startDate AND transactionDate <= :endDate
        GROUP BY paymentMethod
    """)
    suspend fun getSalesByPaymentMethod(startDate: Long, endDate: Long): List<PaymentMethodSales>

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()
}
