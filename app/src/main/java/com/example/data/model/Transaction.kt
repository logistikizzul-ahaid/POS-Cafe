package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionNumber: String, // Format: YYYYMMDD-0001
    val transactionDate: Long = System.currentTimeMillis(),
    val cashier: String = "Kasir",
    val subtotal: Double,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxPercent: Double = 10.0,
    val taxAmount: Double = 0.0,
    val servicePercent: Double = 0.0,
    val serviceAmount: Double = 0.0,
    val grandTotal: Double,
    val paymentMethod: String, // CASH, QRIS, DEBIT, CREDIT, TRANSFER, E-WALLET
    val paymentAmount: Double,
    val changeAmount: Double = 0.0,
    val status: String = "COMPLETED", // COMPLETED, VOID, REFUNDED
    val voidReason: String? = null,
    val voidDate: Long? = null,
    val refundReason: String? = null,
    val refundDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
