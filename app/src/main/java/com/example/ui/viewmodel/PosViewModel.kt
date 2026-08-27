package com.example.ui.viewmodel

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.Addon
import com.example.data.model.AddonSelection
import com.example.data.model.CafeSettings
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.PaymentMethodSales
import com.example.data.model.Product
import com.example.data.model.ProductVariant
import com.example.data.model.ProductWithVariants
import com.example.data.model.SalesSummary
import com.example.data.model.TopProductSales
import com.example.data.model.TransactionWithDetails
import com.example.data.printer.BluetoothDeviceInfo
import com.example.data.printer.BluetoothPrinterManager
import com.example.data.printer.EscPosPrinterHelper
import com.example.data.printer.PrintResult
import com.example.data.repository.PosRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class DateFilterType {
    TODAY, YESTERDAY, LAST_7_DAYS, THIS_MONTH, ALL
}

enum class ReportPeriod {
    TODAY, LAST_7_DAYS, THIS_MONTH, ALL_TIME
}

class PosViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    val repository = PosRepository(database)
    val printerManager = BluetoothPrinterManager(application)

    // --- Cafe Settings ---
    val cafeSettings: StateFlow<CafeSettings> = repository.cafeSettingsFlow
        .combine(MutableStateFlow(Unit)) { settings, _ ->
            settings ?: CafeSettings()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, CafeSettings())

    // --- Master Data ---
    val categories: StateFlow<List<Category>> = repository.activeCategories
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allCategoriesList: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allProductsWithVariants: StateFlow<List<ProductWithVariants>> = repository.activeProductsWithVariants
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allRawProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val activeAddons: StateFlow<List<Addon>> = repository.activeAddons
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allAddonsList: StateFlow<List<Addon>> = repository.allAddons
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // --- POS Filter & Search ---
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val filteredProducts: StateFlow<List<ProductWithVariants>> = combine(
        allProductsWithVariants,
        _selectedCategoryId,
        _searchQuery
    ) { products, catId, query ->
        products.filter { p ->
            val matchCategory = catId == null || p.product.categoryId == catId
            val matchQuery = query.isBlank() ||
                    p.product.name.contains(query, ignoreCase = true) ||
                    p.product.description.contains(query, ignoreCase = true)
            matchCategory && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // --- Cart State ---
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems = _cartItems.asStateFlow()

    private val _discountPercent = MutableStateFlow(0.0)
    val discountPercent = _discountPercent.asStateFlow()

    // Calculated Totals
    val cartSubtotal: Double
        get() = _cartItems.value.sumOf { it.itemSubtotal }

    val discountAmount: Double
        get() = (cartSubtotal * (_discountPercent.value / 100.0))

    val taxBase: Double
        get() = (cartSubtotal - discountAmount).coerceAtLeast(0.0)

    val serviceAmount: Double
        get() {
            val servicePct = cafeSettings.value.servicePercent
            return taxBase * (servicePct / 100.0)
        }

    val taxAmount: Double
        get() {
            val taxPct = cafeSettings.value.taxPercent
            return taxBase * (taxPct / 100.0)
        }

    val grandTotal: Double
        get() = taxBase + serviceAmount + taxAmount

    // --- Checkout & Printing State ---
    private val _lastCompletedTransaction = MutableStateFlow<TransactionWithDetails?>(null)
    val lastCompletedTransaction = _lastCompletedTransaction.asStateFlow()

    private val _printStatus = MutableStateFlow<String?>(null)
    val printStatus = _printStatus.asStateFlow()

    // --- Transactions History State ---
    val allTransactions: StateFlow<List<TransactionWithDetails>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _dateFilter = MutableStateFlow(DateFilterType.TODAY)
    val dateFilter = _dateFilter.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery = _historySearchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow<String?>(null)
    val statusFilter = _statusFilter.asStateFlow()

    val filteredTransactions: StateFlow<List<TransactionWithDetails>> = combine(
        allTransactions,
        _dateFilter,
        _historySearchQuery,
        _statusFilter
    ) { txList, dateFilter, query, status ->
        val range = getDateRangeForFilter(dateFilter)
        txList.filter { item ->
            val tx = item.transaction
            val inDate = tx.transactionDate in range.first..range.second
            val matchStatus = status == null || tx.status == status
            val matchQuery = query.isBlank() ||
                    tx.transactionNumber.contains(query, ignoreCase = true) ||
                    tx.cashier.contains(query, ignoreCase = true) ||
                    tx.paymentMethod.contains(query, ignoreCase = true) ||
                    item.items.any { it.item.productName.contains(query, ignoreCase = true) }
            inDate && matchStatus && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // --- Reports State ---
    private val _reportPeriod = MutableStateFlow(ReportPeriod.TODAY)
    val reportPeriod = _reportPeriod.asStateFlow()

    private val _salesSummary = MutableStateFlow(SalesSummary())
    val salesSummary = _salesSummary.asStateFlow()

    private val _topProducts = MutableStateFlow<List<TopProductSales>>(emptyList())
    val topProducts = _topProducts.asStateFlow()

    private val _paymentBreakdown = MutableStateFlow<List<PaymentMethodSales>>(emptyList())
    val paymentBreakdown = _paymentBreakdown.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            refreshReports()
        }
    }

    // --- Category & Search Filter Actions ---
    fun selectCategory(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Cart Actions ---
    fun addToCart(
        product: Product,
        selectedVariant: ProductVariant? = null,
        selectedAddons: List<AddonSelection> = emptyList(),
        quantity: Int = 1,
        note: String = ""
    ) {
        val currentList = _cartItems.value.toMutableList()
        // Check if an identical item already exists in cart (same product, same variant, same addons, same note)
        val existingIndex = currentList.indexOfFirst {
            it.product.id == product.id &&
                    it.selectedVariant?.id == selectedVariant?.id &&
                    areAddonsEqual(it.selectedAddons, selectedAddons) &&
                    it.note == note
        }

        if (existingIndex >= 0) {
            val existing = currentList[existingIndex]
            currentList[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            currentList.add(
                CartItem(
                    product = product,
                    selectedVariant = selectedVariant,
                    selectedAddons = selectedAddons,
                    quantity = quantity,
                    note = note
                )
            )
        }
        _cartItems.value = currentList
    }

    private fun areAddonsEqual(a: List<AddonSelection>, b: List<AddonSelection>): Boolean {
        if (a.size != b.size) return false
        val mapA = a.associate { it.addon.id to it.quantity }
        val mapB = b.associate { it.addon.id to it.quantity }
        return mapA == mapB
    }

    fun updateCartItemQuantity(cartItemId: String, delta: Int) {
        val currentList = _cartItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.cartItemId == cartItemId }
        if (index >= 0) {
            val item = currentList[index]
            val newQty = item.quantity + delta
            if (newQty <= 0) {
                currentList.removeAt(index)
            } else {
                currentList[index] = item.copy(quantity = newQty)
            }
            _cartItems.value = currentList
        }
    }

    fun removeCartItem(cartItemId: String) {
        _cartItems.value = _cartItems.value.filter { it.cartItemId != cartItemId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _discountPercent.value = 0.0
    }

    fun setDiscountPercent(percent: Double) {
        _discountPercent.value = percent.coerceIn(0.0, 100.0)
    }

    // --- Checkout Flow ---
    fun completeCheckout(
        paymentMethod: String,
        paymentAmount: Double,
        onSuccess: (TransactionWithDetails) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_cartItems.value.isEmpty()) {
            onError("Keranjang belanja masih kosong!")
            return
        }

        val total = grandTotal
        if (paymentMethod == "CASH" && paymentAmount < total) {
            onError("Nominal pembayaran kurang dari Grand Total!")
            return
        }

        val actualPayment = if (paymentMethod == "CASH") paymentAmount else total
        val change = if (paymentMethod == "CASH") (actualPayment - total).coerceAtLeast(0.0) else 0.0

        viewModelScope.launch {
            try {
                val settings = cafeSettings.value
                val tx = repository.checkout(
                    cartItems = _cartItems.value,
                    cashier = settings.cashierName,
                    discountPercent = _discountPercent.value,
                    discountAmount = discountAmount,
                    taxPercent = settings.taxPercent,
                    taxAmount = taxAmount,
                    servicePercent = settings.servicePercent,
                    serviceAmount = serviceAmount,
                    subtotal = cartSubtotal,
                    grandTotal = total,
                    paymentMethod = paymentMethod,
                    paymentAmount = actualPayment,
                    changeAmount = change
                )

                _lastCompletedTransaction.value = tx
                clearCart()
                refreshReports()
                onSuccess(tx)

                // Auto-print if printer MAC is set
                if (!settings.printerMac.isNullOrBlank()) {
                    printTransaction(tx, isReprint = false)
                }
            } catch (e: Exception) {
                onError("Gagal memproses transaksi: ${e.localizedMessage}")
            }
        }
    }

    fun clearLastCompletedTransaction() {
        _lastCompletedTransaction.value = null
    }

    // --- Bluetooth Printer Operations ---
    fun printTransaction(txWithDetails: TransactionWithDetails, isReprint: Boolean = false) {
        viewModelScope.launch {
            val settings = cafeSettings.value
            val mac = settings.printerMac

            if (mac.isNullOrBlank()) {
                _printStatus.value = "Printer belum disetting. Silakan atur printer di menu Pengaturan."
                return@launch
            }

            _printStatus.value = "Mencetak struk..."
            val bytes = EscPosPrinterHelper.buildEscPosBytes(settings, txWithDetails, isReprint)
            val result = printerManager.printBytes(mac, bytes)
            when (result) {
                is PrintResult.Success -> _printStatus.value = result.message
                is PrintResult.Error -> _printStatus.value = result.message
                is PrintResult.Simulated -> _printStatus.value = "Struk simulasi berhasil dibuat"
            }
        }
    }

    fun testPrint() {
        viewModelScope.launch {
            val settings = cafeSettings.value
            val mac = settings.printerMac

            if (mac.isNullOrBlank()) {
                _printStatus.value = "Pilih printer Bluetooth terlebih dahulu di pengaturan."
                return@launch
            }

            _printStatus.value = "Mengirim data uji cetak..."
            val bytes = EscPosPrinterHelper.buildTestPrintBytes(settings)
            val result = printerManager.printBytes(mac, bytes)
            when (result) {
                is PrintResult.Success -> _printStatus.value = result.message
                is PrintResult.Error -> _printStatus.value = result.message
                is PrintResult.Simulated -> _printStatus.value = "Test print simulasi berhasil"
            }
        }
    }

    fun clearPrintStatus() {
        _printStatus.value = null
    }

    fun getPairedBluetoothDevices(): List<BluetoothDeviceInfo> {
        return printerManager.getPairedDevices()
    }

    // --- Void & Refund ---
    fun voidTransaction(
        transactionId: Long,
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val success = repository.voidTransaction(transactionId, reason)
                if (success) {
                    refreshReports()
                    onSuccess()
                } else {
                    onError("Gagal melakukan VOID pada transaksi ini.")
                }
            } catch (e: Exception) {
                onError("Terjadi kesalahan: ${e.localizedMessage}")
            }
        }
    }

    fun refundTransaction(
        transactionId: Long,
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val success = repository.refundTransaction(transactionId, reason)
                if (success) {
                    refreshReports()
                    onSuccess()
                } else {
                    onError("Gagal melakukan REFUND pada transaksi ini.")
                }
            } catch (e: Exception) {
                onError("Terjadi kesalahan: ${e.localizedMessage}")
            }
        }
    }

    // --- History Filter Setters ---
    fun setDateFilter(filter: DateFilterType) {
        _dateFilter.value = filter
    }

    fun setHistorySearchQuery(query: String) {
        _historySearchQuery.value = query
    }

    fun setStatusFilter(status: String?) {
        _statusFilter.value = status
    }

    // --- Reports Refresh ---
    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
        refreshReports()
    }

    fun refreshReports() {
        viewModelScope.launch {
            val range = getDateRangeForReportPeriod(_reportPeriod.value)
            val summary = repository.calculateSalesSummary(range.first, range.second)
            val top = repository.getTopSellingProducts(range.first, range.second, limit = 10)
            val payment = repository.getSalesByPaymentMethod(range.first, range.second)

            _salesSummary.value = summary
            _topProducts.value = top
            _paymentBreakdown.value = payment
        }
    }

    // --- Master Data CRUD ---
    fun saveProduct(
        product: Product,
        variants: List<ProductVariant>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            if (product.id == 0L) {
                val newId = repository.insertProduct(product)
                if (variants.isNotEmpty()) {
                    val updatedVariants = variants.map { it.copy(productId = newId) }
                    database.productDao().insertVariants(updatedVariants)
                }
            } else {
                repository.updateProduct(product)
                database.productDao().deleteVariantsByProduct(product.id)
                if (variants.isNotEmpty()) {
                    val updatedVariants = variants.map { it.copy(productId = product.id) }
                    database.productDao().insertVariants(updatedVariants)
                }
            }
            onDone()
        }
    }

    fun deleteProduct(product: Product, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            onDone()
        }
    }

    fun updateProductStock(productId: Long, stock: Int) {
        viewModelScope.launch {
            repository.updateProductStock(productId, stock)
        }
    }

    fun saveCategory(category: Category, onDone: () -> Unit) {
        viewModelScope.launch {
            if (category.id == 0L) {
                repository.insertCategory(category)
            } else {
                repository.updateCategory(category)
            }
            onDone()
        }
    }

    fun deleteCategory(category: Category, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            onDone()
        }
    }

    fun saveAddon(addon: Addon, onDone: () -> Unit) {
        viewModelScope.launch {
            if (addon.id == 0L) {
                repository.insertAddon(addon)
            } else {
                repository.updateAddon(addon)
            }
            onDone()
        }
    }

    fun deleteAddon(addon: Addon, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAddon(addon)
            onDone()
        }
    }

    fun updateSettings(settings: CafeSettings) {
        viewModelScope.launch {
            repository.updateSettings(settings)
        }
    }

    fun resetSampleData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            refreshReports()
            onDone()
        }
    }

    // --- Date Range Helpers ---
    private fun getDateRangeForFilter(filter: DateFilterType): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis

        return when (filter) {
            DateFilterType.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, System.currentTimeMillis() + 86400000L)
            }
            DateFilterType.YESTERDAY -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                val start = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                Pair(start, cal.timeInMillis)
            }
            DateFilterType.LAST_7_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                Pair(cal.timeInMillis, end + 86400000L)
            }
            DateFilterType.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                Pair(cal.timeInMillis, end + 86400000L)
            }
            DateFilterType.ALL -> {
                Pair(0L, Long.MAX_VALUE)
            }
        }
    }

    private fun getDateRangeForReportPeriod(period: ReportPeriod): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis

        return when (period) {
            ReportPeriod.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, System.currentTimeMillis() + 86400000L)
            }
            ReportPeriod.LAST_7_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                Pair(cal.timeInMillis, end + 86400000L)
            }
            ReportPeriod.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                Pair(cal.timeInMillis, end + 86400000L)
            }
            ReportPeriod.ALL_TIME -> {
                Pair(0L, Long.MAX_VALUE)
            }
        }
    }
}
