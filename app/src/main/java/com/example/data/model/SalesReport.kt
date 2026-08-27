package com.example.data.model

data class SalesSummary(
    val totalTransactions: Int = 0,
    val totalItemsSold: Int = 0,
    val grossSales: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val totalTax: Double = 0.0,
    val totalService: Double = 0.0,
    val netSales: Double = 0.0,
    val totalHpp: Double = 0.0,
    val grossProfit: Double = 0.0
)

data class TopProductSales(
    val productId: Long,
    val productName: String,
    val totalQuantity: Int,
    val totalRevenue: Double
)

data class PaymentMethodSales(
    val method: String,
    val count: Int,
    val totalAmount: Double
)

data class CategorySales(
    val categoryName: String,
    val colorHex: String,
    val count: Int,
    val totalAmount: Double
)
