package com.example.data.model

import java.util.UUID

data class CartItem(
    val cartItemId: String = UUID.randomUUID().toString(),
    val product: Product,
    val selectedVariant: ProductVariant? = null,
    val selectedAddons: List<AddonSelection> = emptyList(),
    var quantity: Int = 1,
    var note: String = ""
) {
    val unitPrice: Double
        get() {
            val variantPrice = selectedVariant?.additionalPrice ?: 0.0
            val addonTotal = selectedAddons.sumOf { it.addon.price * it.quantity }
            return product.price + variantPrice + addonTotal
        }

    val itemSubtotal: Double
        get() = unitPrice * quantity
}

data class AddonSelection(
    val addon: Addon,
    val quantity: Int = 1
)
