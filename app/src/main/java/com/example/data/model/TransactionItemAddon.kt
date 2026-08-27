package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_item_addons",
    foreignKeys = [
        ForeignKey(
            entity = TransactionItem::class,
            parentColumns = ["id"],
            childColumns = ["transactionItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("transactionItemId")]
)
data class TransactionItemAddon(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionItemId: Long,
    val addonName: String,
    val price: Double,
    val quantity: Int = 1,
    val subtotal: Double
)
