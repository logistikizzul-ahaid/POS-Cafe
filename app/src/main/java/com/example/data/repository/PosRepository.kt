package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.model.Addon
import com.example.data.model.CafeSettings
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.PaymentMethodSales
import com.example.data.model.Product
import com.example.data.model.ProductVariant
import com.example.data.model.ProductWithVariants
import com.example.data.model.SalesSummary
import com.example.data.model.TopProductSales
import com.example.data.model.Transaction
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionItemAddon
import com.example.data.model.TransactionWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PosRepository(private val database: AppDatabase) {
    private val settingsDao = database.settingsDao()
    private val categoryDao = database.categoryDao()
    private val productDao = database.productDao()
    private val transactionDao = database.transactionDao()

    // --- Settings ---
    val cafeSettingsFlow: Flow<CafeSettings?> = settingsDao.getSettingsFlow()

    suspend fun getSettings(): CafeSettings {
        return settingsDao.getSettings() ?: CafeSettings().also {
            settingsDao.insertOrUpdate(it)
        }
    }

    suspend fun updateSettings(settings: CafeSettings) {
        settingsDao.insertOrUpdate(settings)
    }

    // --- Categories ---
    val activeCategories: Flow<List<Category>> = categoryDao.getActiveCategories()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()

    suspend fun insertCategory(category: Category): Long = categoryDao.insertCategory(category)
    suspend fun updateCategory(category: Category) = categoryDao.updateCategory(category)
    suspend fun deleteCategory(category: Category) = categoryDao.deleteCategory(category)

    // --- Products & Relations ---
    val activeProducts: Flow<List<Product>> = productDao.getActiveProducts()
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val activeProductsWithVariants: Flow<List<ProductWithVariants>> = productDao.getActiveProductsWithVariants()

    fun getProductsByCategory(categoryId: Long): Flow<List<Product>> = productDao.getProductsByCategory(categoryId)
    fun getActiveProductsWithVariantsByCategory(categoryId: Long): Flow<List<ProductWithVariants>> =
        productDao.getActiveProductsWithVariantsByCategory(categoryId)

    suspend fun getProductWithVariantsById(id: Long): ProductWithVariants? = productDao.getProductWithVariantsById(id)
    suspend fun insertProduct(product: Product): Long = productDao.insertProduct(product)
    suspend fun updateProduct(product: Product) = productDao.updateProduct(product)
    suspend fun deleteProduct(product: Product) = productDao.deleteProduct(product)
    suspend fun updateProductStock(productId: Long, stock: Int) = productDao.updateStock(productId, stock)

    // --- Variants ---
    fun getVariantsByProduct(productId: Long): Flow<List<ProductVariant>> = productDao.getVariantsByProduct(productId)
    suspend fun insertVariant(variant: ProductVariant): Long = productDao.insertVariant(variant)
    suspend fun updateVariant(variant: ProductVariant) = productDao.updateVariant(variant)
    suspend fun deleteVariant(variant: ProductVariant) = productDao.deleteVariant(variant)

    // --- Addons ---
    val activeAddons: Flow<List<Addon>> = productDao.getActiveAddons()
    val allAddons: Flow<List<Addon>> = productDao.getAllAddons()
    suspend fun insertAddon(addon: Addon): Long = productDao.insertAddon(addon)
    suspend fun updateAddon(addon: Addon) = productDao.updateAddon(addon)
    suspend fun deleteAddon(addon: Addon) = productDao.deleteAddon(addon)

    // --- Transactions ---
    val allTransactions: Flow<List<TransactionWithDetails>> = transactionDao.getAllTransactionsWithDetails()

    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<TransactionWithDetails>> =
        transactionDao.getTransactionsByDateRange(startDate, endDate)

    suspend fun getTransactionById(id: Long): TransactionWithDetails? =
        transactionDao.getTransactionWithDetailsById(id)

    /**
     * Generate sequential Transaction Number in format YYYYMMDD-0001
     */
    suspend fun generateTransactionNumber(): String {
        val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        val datePrefix = dateFormat.format(Date())
        val countToday = transactionDao.getDailyTransactionCount(datePrefix)
        val nextSeq = countToday + 1
        return String.format(Locale.US, "%s-%04d", datePrefix, nextSeq)
    }

    /**
     * Complete POS checkout atomically:
     * 1. Save Transaction record
     * 2. Save all items & selected addons
     * 3. Deduct stock for trackStock items
     */
    suspend fun checkout(
        cartItems: List<CartItem>,
        cashier: String,
        discountPercent: Double,
        discountAmount: Double,
        taxPercent: Double,
        taxAmount: Double,
        servicePercent: Double,
        serviceAmount: Double,
        subtotal: Double,
        grandTotal: Double,
        paymentMethod: String,
        paymentAmount: Double,
        changeAmount: Double
    ): TransactionWithDetails {
        val transactionNumber = generateTransactionNumber()
        val now = System.currentTimeMillis()

        return database.withTransaction {
            val transactionEntity = Transaction(
                transactionNumber = transactionNumber,
                transactionDate = now,
                cashier = cashier,
                subtotal = subtotal,
                discountPercent = discountPercent,
                discountAmount = discountAmount,
                taxPercent = taxPercent,
                taxAmount = taxAmount,
                servicePercent = servicePercent,
                serviceAmount = serviceAmount,
                grandTotal = grandTotal,
                paymentMethod = paymentMethod,
                paymentAmount = paymentAmount,
                changeAmount = changeAmount,
                status = "COMPLETED",
                createdAt = now
            )

            val transactionId = transactionDao.insertTransaction(transactionEntity)

            for (cartItem in cartItems) {
                val itemEntity = TransactionItem(
                    transactionId = transactionId,
                    productId = cartItem.product.id,
                    productName = cartItem.product.name,
                    basePrice = cartItem.product.price,
                    variantName = cartItem.selectedVariant?.name,
                    variantPrice = cartItem.selectedVariant?.additionalPrice ?: 0.0,
                    quantity = cartItem.quantity,
                    subtotal = cartItem.itemSubtotal,
                    note = cartItem.note.ifBlank { null }
                )

                val itemId = transactionDao.insertTransactionItems(listOf(itemEntity)).first()

                if (cartItem.selectedAddons.isNotEmpty()) {
                    val addonEntities = cartItem.selectedAddons.map { addonSel ->
                        TransactionItemAddon(
                            transactionItemId = itemId,
                            addonName = addonSel.addon.name,
                            price = addonSel.addon.price,
                            quantity = addonSel.quantity,
                            subtotal = addonSel.addon.price * addonSel.quantity
                        )
                    }
                    transactionDao.insertTransactionItemAddons(addonEntities)
                }

                // Deduct stock if tracking enabled
                if (cartItem.product.trackStock) {
                    productDao.deductStock(cartItem.product.id, cartItem.quantity)
                }
            }

            transactionDao.getTransactionWithDetailsById(transactionId)
                ?: throw IllegalStateException("Transaction could not be retrieved after insert")
        }
    }

    /**
     * Void a transaction with Admin authorization and restore inventory stock
     */
    suspend fun voidTransaction(transactionId: Long, reason: String): Boolean {
        return database.withTransaction {
            val txWithDetails = transactionDao.getTransactionWithDetailsById(transactionId) ?: return@withTransaction false
            if (txWithDetails.transaction.status != "COMPLETED") return@withTransaction false

            transactionDao.voidTransaction(transactionId, reason)

            // Restore stock
            for (item in txWithDetails.items) {
                val product = productDao.getProductById(item.item.productId)
                if (product != null && product.trackStock) {
                    productDao.restoreStock(product.id, item.item.quantity)
                }
            }
            true
        }
    }

    /**
     * Refund a transaction with Admin authorization and restore inventory stock
     */
    suspend fun refundTransaction(transactionId: Long, reason: String): Boolean {
        return database.withTransaction {
            val txWithDetails = transactionDao.getTransactionWithDetailsById(transactionId) ?: return@withTransaction false
            if (txWithDetails.transaction.status != "COMPLETED") return@withTransaction false

            transactionDao.refundTransaction(transactionId, reason)

            // Restore stock
            for (item in txWithDetails.items) {
                val product = productDao.getProductById(item.item.productId)
                if (product != null && product.trackStock) {
                    productDao.restoreStock(product.id, item.item.quantity)
                }
            }
            true
        }
    }

    // --- Reports Calculation ---
    suspend fun calculateSalesSummary(startDate: Long, endDate: Long): SalesSummary {
        val transactions = transactionDao.getTransactionsByDateRange(startDate, endDate).firstOrNull() ?: emptyList()
        val completed = transactions.filter { it.transaction.status == "COMPLETED" }

        var totalItems = 0
        var grossSales = 0.0
        var totalDiscount = 0.0
        var totalTax = 0.0
        var totalService = 0.0
        var netSales = 0.0
        var totalHpp = 0.0

        for (tx in completed) {
            grossSales += tx.transaction.subtotal
            totalDiscount += tx.transaction.discountAmount
            totalTax += tx.transaction.taxAmount
            totalService += tx.transaction.serviceAmount
            netSales += (tx.transaction.subtotal - tx.transaction.discountAmount)

            for (itemWithAddons in tx.items) {
                totalItems += itemWithAddons.item.quantity
                val product = productDao.getProductById(itemWithAddons.item.productId)
                val cost = product?.costPrice ?: 0.0
                totalHpp += (cost * itemWithAddons.item.quantity)
            }
        }

        val grossProfit = netSales - totalHpp

        return SalesSummary(
            totalTransactions = completed.size,
            totalItemsSold = totalItems,
            grossSales = grossSales,
            totalDiscount = totalDiscount,
            totalTax = totalTax,
            totalService = totalService,
            netSales = netSales,
            totalHpp = totalHpp,
            grossProfit = grossProfit
        )
    }

    suspend fun getTopSellingProducts(startDate: Long, endDate: Long, limit: Int = 10): List<TopProductSales> =
        transactionDao.getTopSellingProducts(startDate, endDate, limit)

    suspend fun getSalesByPaymentMethod(startDate: Long, endDate: Long): List<PaymentMethodSales> =
        transactionDao.getSalesByPaymentMethod(startDate, endDate)

    /**
     * Initial Database Seeder: Seeds realistic sample Cafe data if DB is fresh
     */
    suspend fun seedInitialDataIfEmpty() {
        val existingCats = categoryDao.getAllCategories().firstOrNull()
        if (!existingCats.isNullOrEmpty()) return

        // 1. Seed Cafe Settings
        val defaultSettings = CafeSettings(
            cafeName = "Kopi Senja Cafe",
            address = "Jl. Melati No. 28, Jakarta Selatan",
            phone = "0812-3456-7890",
            receiptHeader = "Kopi & Roti Terbaik Setiap Hari",
            receiptFooter = "Terima Kasih Telah Berkunjung!\nFollow IG: @kopisenja.cafe",
            taxPercent = 10.0,
            servicePercent = 5.0,
            currency = "Rp",
            paperWidth = 58,
            adminPin = "1234",
            cashierName = "Budi (Kasir)"
        )
        settingsDao.insertOrUpdate(defaultSettings)

        // 2. Seed Categories
        val coffeeCatId = categoryDao.insertCategory(
            Category(name = "Coffee", iconName = "coffee", colorHex = "#0078D7", sortOrder = 1)
        )
        val nonCoffeeCatId = categoryDao.insertCategory(
            Category(name = "Non Coffee", iconName = "beverage", colorHex = "#008272", sortOrder = 2)
        )
        val foodCatId = categoryDao.insertCategory(
            Category(name = "Makanan Utama", iconName = "food", colorHex = "#E81123", sortOrder = 3)
        )
        val snackCatId = categoryDao.insertCategory(
            Category(name = "Snack & Bites", iconName = "snack", colorHex = "#FF8C00", sortOrder = 4)
        )
        val dessertCatId = categoryDao.insertCategory(
            Category(name = "Dessert & Pastry", iconName = "dessert", colorHex = "#68217A", sortOrder = 5)
        )

        // 3. Seed Products & Variants
        // Cappuccino
        val cappId = productDao.insertProduct(
            Product(
                categoryId = coffeeCatId,
                name = "Cappuccino",
                description = "Espresso kental dengan steamed milk dan foam lembut khas Italia.",
                price = 22000.0,
                costPrice = 9000.0,
                stock = 50,
                trackStock = true
            )
        )
        productDao.insertVariants(
            listOf(
                ProductVariant(productId = cappId, name = "Regular (Hot)", additionalPrice = 0.0),
                ProductVariant(productId = cappId, name = "Large (Iced)", additionalPrice = 5000.0),
                ProductVariant(productId = cappId, name = "Extra Large (Iced)", additionalPrice = 8000.0)
            )
        )

        // Americano
        val americanoId = productDao.insertProduct(
            Product(
                categoryId = coffeeCatId,
                name = "Americano",
                description = "Double shot espresso dengan air panas/dingin yang menyegarkan.",
                price = 18000.0,
                costPrice = 6000.0,
                stock = 60,
                trackStock = true
            )
        )
        productDao.insertVariants(
            listOf(
                ProductVariant(productId = americanoId, name = "Hot", additionalPrice = 0.0),
                ProductVariant(productId = americanoId, name = "Iced", additionalPrice = 2000.0),
                ProductVariant(productId = americanoId, name = "Large Iced", additionalPrice = 6000.0)
            )
        )

        // Cafe Latte
        val latteId = productDao.insertProduct(
            Product(
                categoryId = coffeeCatId,
                name = "Cafe Latte",
                description = "Kombinasi espresso seimbang dengan fresh milk manis alami.",
                price = 24000.0,
                costPrice = 10000.0,
                stock = 45,
                trackStock = true
            )
        )
        productDao.insertVariants(
            listOf(
                ProductVariant(productId = latteId, name = "Regular", additionalPrice = 0.0),
                ProductVariant(productId = latteId, name = "Large", additionalPrice = 5000.0)
            )
        )

        // Caramel Macchiato
        val caramelId = productDao.insertProduct(
            Product(
                categoryId = coffeeCatId,
                name = "Caramel Macchiato",
                description = "Vanilla milk berlapis espresso dengan saus karamel leleh.",
                price = 28000.0,
                costPrice = 12000.0,
                stock = 30,
                trackStock = true
            )
        )
        productDao.insertVariants(
            listOf(
                ProductVariant(productId = caramelId, name = "Regular", additionalPrice = 0.0),
                ProductVariant(productId = caramelId, name = "Large", additionalPrice = 5000.0)
            )
        )

        // Matcha Latte
        val matchaId = productDao.insertProduct(
            Product(
                categoryId = nonCoffeeCatId,
                name = "Matcha Green Tea",
                description = "Matcha murni Uji Jepang dengan susu segar creamy.",
                price = 25000.0,
                costPrice = 11000.0,
                stock = 35,
                trackStock = true
            )
        )
        productDao.insertVariants(
            listOf(
                ProductVariant(productId = matchaId, name = "Iced Regular", additionalPrice = 0.0),
                ProductVariant(productId = matchaId, name = "Iced Large", additionalPrice = 5000.0)
            )
        )

        // Chocolate Hazelnut
        productDao.insertProduct(
            Product(
                categoryId = nonCoffeeCatId,
                name = "Signature Chocolate",
                description = "Dark chocolate Belgia dengan sentuhan hazelnut hangat.",
                price = 24000.0,
                costPrice = 10000.0,
                stock = 40,
                trackStock = true
            )
        )

        // Nasi Goreng Cafe
        productDao.insertProduct(
            Product(
                categoryId = foodCatId,
                name = "Nasi Goreng Spesial Senja",
                description = "Nasi goreng bumbu rempah dengan telur mata sapi, ayam suwir & kerupuk.",
                price = 32000.0,
                costPrice = 14000.0,
                stock = 25,
                trackStock = true
            )
        )

        // Beef Burger
        productDao.insertProduct(
            Product(
                categoryId = foodCatId,
                name = "Classic Beef Burger",
                description = "100% Australian beef patty, melted cheddar, caramelized onion.",
                price = 38000.0,
                costPrice = 18000.0,
                stock = 20,
                trackStock = true
            )
        )

        // French Fries
        productDao.insertProduct(
            Product(
                categoryId = snackCatId,
                name = "Crispy French Fries",
                description = "Kentang goreng renyah dengan taburan bumbu barbeque/truffle.",
                price = 18000.0,
                costPrice = 7000.0,
                stock = 50,
                trackStock = true
            )
        )

        // Churros
        productDao.insertProduct(
            Product(
                categoryId = snackCatId,
                name = "Churros Cinnamon",
                description = "Churros renyah dengan saus cokelat celup hangat.",
                price = 20000.0,
                costPrice = 8000.0,
                stock = 30,
                trackStock = true
            )
        )

        // Croissant Butter
        productDao.insertProduct(
            Product(
                categoryId = dessertCatId,
                name = "Butter Croissant",
                description = "French flaky croissant panggang dengan pure French butter.",
                price = 22000.0,
                costPrice = 9000.0,
                stock = 15,
                trackStock = true
            )
        )

        // New York Cheesecake
        productDao.insertProduct(
            Product(
                categoryId = dessertCatId,
                name = "NY Cheese Cake",
                description = "Cheesecake padat lembut dengan base biskuit gurih.",
                price = 28000.0,
                costPrice = 13000.0,
                stock = 12,
                trackStock = true
            )
        )

        // 4. Seed Addons / Toppings
        productDao.insertAddons(
            listOf(
                Addon(name = "Extra Espresso Shot", price = 5000.0),
                Addon(name = "Oat Milk Upgrade", price = 7000.0),
                Addon(name = "Caramel Syrup", price = 4000.0),
                Addon(name = "Vanilla Syrup", price = 4000.0),
                Addon(name = "Whipped Cream", price = 4000.0),
                Addon(name = "Boba Pearl", price = 4000.0),
                Addon(name = "Extra Cheese Slice", price = 5000.0)
            )
        )
    }

    suspend fun resetToSampleData() {
        database.withTransaction {
            transactionDao.clearAllTransactions()
            // We can re-trigger seed
        }
    }
}
