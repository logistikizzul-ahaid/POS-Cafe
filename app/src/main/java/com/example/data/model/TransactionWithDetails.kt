package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class ProductWithVariants(
    @Embedded val product: Product,
    @Relation(
        parentColumn = "id",
        entityColumn = "productId"
    )
    val variants: List<ProductVariant> = emptyList()
)

data class TransactionItemWithAddons(
    @Embedded val item: TransactionItem,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionItemId"
    )
    val addons: List<TransactionItemAddon> = emptyList()
)

data class TransactionWithDetails(
    @Embedded val transaction: Transaction,
    @Relation(
        entity = TransactionItem::class,
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val items: List<TransactionItemWithAddons> = emptyList()
)
