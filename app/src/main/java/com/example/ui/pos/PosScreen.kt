package com.example.ui.pos

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.Badge
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CafeSettings
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ProductWithVariants
import com.example.data.model.TransactionWithDetails
import com.example.ui.components.MetroTile
import com.example.ui.components.ReceiptView
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroCobalt
import com.example.ui.theme.MetroCrimson
import com.example.ui.theme.MetroDarkCard
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroNavy
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.MetroTeal
import com.example.ui.viewmodel.PosViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.cafeSettings.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCatId by viewModel.selectedCategoryId.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val products by viewModel.filteredProducts.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val discountPercent by viewModel.discountPercent.collectAsState()
    val addons by viewModel.activeAddons.collectAsState()
    val lastCompletedTx by viewModel.lastCompletedTransaction.collectAsState()
    val printStatusMsg by viewModel.printStatus.collectAsState()

    var customizingProduct by remember { mutableStateOf<ProductWithVariants?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var showCartBottomSheet by remember { mutableStateOf(false) }

    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    // Show toast for printer status update if any
    printStatusMsg?.let { msg ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearPrintStatus()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // LANDSCAPE LAYOUT: Split Left (Products Grid & Categories) and Right (Live Cart & Checkout)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Left: Products Section
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .padding(12.dp)
                ) {
                    // Search & Stats Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Cari menu, kopi, makanan...", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Hapus")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(4.dp)
                        )

                        Surface(
                            color = MetroNavy,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocalCafe, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = settings.cashierName,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Categories Horizontal Bar
                    CategoryTabsBar(
                        categories = categories,
                        selectedCategoryId = selectedCatId,
                        onCategorySelected = { viewModel.selectCategory(it) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Products Grid
                    ProductsGridSection(
                        products = products,
                        settings = settings,
                        onProductClick = { productWithVariants ->
                            val hasVariants = productWithVariants.variants.isNotEmpty()
                            val hasAddons = addons.isNotEmpty()
                            if (hasVariants || hasAddons) {
                                customizingProduct = productWithVariants
                            } else {
                                viewModel.addToCart(productWithVariants.product)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Right: Cart & Checkout Section
                Surface(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    CartPane(
                        cartItems = cartItems,
                        subtotal = viewModel.cartSubtotal,
                        discountPercent = discountPercent,
                        discountAmount = viewModel.discountAmount,
                        taxPercent = settings.taxPercent,
                        taxAmount = viewModel.taxAmount,
                        servicePercent = settings.servicePercent,
                        serviceAmount = viewModel.serviceAmount,
                        grandTotal = viewModel.grandTotal,
                        settings = settings,
                        onQtyChange = { id, delta -> viewModel.updateCartItemQuantity(id, delta) },
                        onRemove = { id -> viewModel.removeCartItem(id) },
                        onClearCart = { viewModel.clearCart() },
                        onDiscountClick = { showDiscountDialog = true },
                        onPayClick = {
                            if (cartItems.isNotEmpty()) showPaymentDialog = true
                        }
                    )
                }
            }
        } else {
            // PORTRAIT LAYOUT: Responsive Single Column with Sticky Bottom Cart Action Bar
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (cartItems.isNotEmpty()) 72.dp else 0.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Cari produk...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Hapus")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Categories Horizontal Bar
                    CategoryTabsBar(
                        categories = categories,
                        selectedCategoryId = selectedCatId,
                        onCategorySelected = { viewModel.selectCategory(it) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Products Grid
                    ProductsGridSection(
                        products = products,
                        settings = settings,
                        onProductClick = { productWithVariants ->
                            val hasVariants = productWithVariants.variants.isNotEmpty()
                            val hasAddons = addons.isNotEmpty()
                            if (hasVariants || hasAddons) {
                                customizingProduct = productWithVariants
                            } else {
                                viewModel.addToCart(productWithVariants.product)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Sticky Bottom Bar for Cart in Portrait
                if (cartItems.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(68.dp),
                        color = MetroNavy,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.clickable { showCartBottomSheet = true }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${cartItems.sumOf { it.quantity }} Item",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = formatMoney(viewModel.grandTotal),
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showCartBottomSheet = true },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Text("Lihat Cart", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                Button(
                                    onClick = { showPaymentDialog = true },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
                                ) {
                                    Text("BAYAR", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal: Product Customization (Variants, Addons, Note, Qty)
    customizingProduct?.let { productWithVariants ->
        ProductCustomizationDialog(
            productWithVariants = productWithVariants,
            availableAddons = addons,
            settings = settings,
            onDismiss = { customizingProduct = null },
            onAddToCart = { prod, variant, selectedAddons, qty, note ->
                viewModel.addToCart(prod, variant, selectedAddons, qty, note)
            }
        )
    }

    // Modal: Payment Dialog
    if (showPaymentDialog) {
        PaymentDialog(
            grandTotal = viewModel.grandTotal,
            subtotal = viewModel.cartSubtotal,
            discountAmount = viewModel.discountAmount,
            taxAmount = viewModel.taxAmount,
            serviceAmount = viewModel.serviceAmount,
            settings = settings,
            onDismiss = { showPaymentDialog = false },
            onConfirmPayment = { method, amount ->
                viewModel.completeCheckout(
                    paymentMethod = method,
                    paymentAmount = amount,
                    onSuccess = {
                        showPaymentDialog = false
                        showCartBottomSheet = false
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    // Modal: Discount Selector Dialog
    if (showDiscountDialog) {
        DiscountSelectorDialog(
            currentDiscount = discountPercent,
            onDismiss = { showDiscountDialog = false },
            onSelectDiscount = {
                viewModel.setDiscountPercent(it)
                showDiscountDialog = false
            }
        )
    }

    // Bottom Sheet: Cart in Portrait Mode
    if (showCartBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCartBottomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Box(modifier = Modifier.fillMaxHeight(0.85f)) {
                CartPane(
                    cartItems = cartItems,
                    subtotal = viewModel.cartSubtotal,
                    discountPercent = discountPercent,
                    discountAmount = viewModel.discountAmount,
                    taxPercent = settings.taxPercent,
                    taxAmount = viewModel.taxAmount,
                    servicePercent = settings.servicePercent,
                    serviceAmount = viewModel.serviceAmount,
                    grandTotal = viewModel.grandTotal,
                    settings = settings,
                    onQtyChange = { id, delta -> viewModel.updateCartItemQuantity(id, delta) },
                    onRemove = { id -> viewModel.removeCartItem(id) },
                    onClearCart = { viewModel.clearCart() },
                    onDiscountClick = { showDiscountDialog = true },
                    onPayClick = {
                        showPaymentDialog = true
                    }
                )
            }
        }
    }

    // Transaction Success Dialog with 58mm Thermal Receipt View
    lastCompletedTx?.let { txWithDetails ->
        Dialog(onDismissRequest = { viewModel.clearLastCompletedTransaction() }) {
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TRANSAKSI BERHASIL!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MetroEmerald,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "No: ${txWithDetails.transaction.transactionNumber}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ReceiptView(
                        settings = settings,
                        txWithDetails = txWithDetails,
                        isReprint = false,
                        onPrintClick = {
                            viewModel.printTransaction(txWithDetails, isReprint = false)
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.clearLastCompletedTransaction() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroCobalt)
                    ) {
                        Text("TRANSAKSI BARU", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryTabsBar(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onCategorySelected: (Long?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        // "ALL" Category Tile
        item {
            val isSelected = selectedCategoryId == null
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (isSelected) MetroCobalt else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onCategorySelected(null) }
            ) {
                Text(
                    text = "SEMUA MENU",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(categories) { category ->
            val isSelected = selectedCategoryId == category.id
            val catColor = try {
                Color(android.graphics.Color.parseColor(category.colorHex))
            } catch (_: Exception) {
                MetroTeal
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (isSelected) catColor else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onCategorySelected(category.id) }
            ) {
                Text(
                    text = category.name.uppercase(),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ProductsGridSection(
    products: List<ProductWithVariants>,
    settings: CafeSettings,
    onProductClick: (ProductWithVariants) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))

    if (products.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.RestaurantMenu, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Tidak ada produk ditemukan", color = Color.Gray, fontSize = 14.sp)
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 140.dp),
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(products, key = { it.product.id }) { item ->
                val prod = item.product
                val isOutOfStock = prod.trackStock && prod.stock <= 0
                val badgeText = if (prod.trackStock) {
                    if (isOutOfStock) "HABIS" else "Stok: ${prod.stock}"
                } else null

                MetroTile(
                    title = prod.name,
                    subtitle = "${settings.currency} ${formatter.format(prod.price)}",
                    badgeText = badgeText,
                    backgroundColor = if (isOutOfStock) Color(0xFF64748B) else MetroCobalt,
                    contentColor = Color.White,
                    height = 110.dp,
                    onClick = {
                        if (!isOutOfStock) {
                            onProductClick(item)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun CartPane(
    cartItems: List<CartItem>,
    subtotal: Double,
    discountPercent: Double,
    discountAmount: Double,
    taxPercent: Double,
    taxAmount: Double,
    servicePercent: Double,
    serviceAmount: Double,
    grandTotal: Double,
    settings: CafeSettings,
    onQtyChange: (cartItemId: String, delta: Int) -> Unit,
    onRemove: (cartItemId: String) -> Unit,
    onClearCart: () -> Unit,
    onDiscountClick: () -> Unit,
    onPayClick: () -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Cart Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "KERANJANG",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = MetroCobalt
                ) {
                    Text(
                        text = "${cartItems.sumOf { it.quantity }}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            if (cartItems.isNotEmpty()) {
                IconButton(onClick = onClearCart) {
                    Icon(Icons.Default.Delete, contentDescription = "Kosongkan Keranjang", tint = MetroCrimson)
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Cart Items List
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Keranjang Kosong", color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("Sentuh menu untuk menambahkan", color = Color.LightGray, fontSize = 11.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cartItems, key = { it.cartItemId }) { item ->
                    CartItemRow(
                        item = item,
                        settings = settings,
                        onIncrease = { onQtyChange(item.cartItemId, 1) },
                        onDecrease = { onQtyChange(item.cartItemId, -1) },
                        onDelete = { onRemove(item.cartItemId) }
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Summary Calculations
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Subtotal", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMoney(subtotal), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            // Discount Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDiscountClick() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Discount, contentDescription = null, tint = MetroAmber, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (discountPercent > 0) "Diskon (${discountPercent.toInt()}%)" else "Tambah Diskon",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (discountPercent > 0) MetroAmber else MetroCobalt
                    )
                }
                Text(
                    text = if (discountAmount > 0) "-${formatMoney(discountAmount)}" else "0%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (discountAmount > 0) MetroCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (serviceAmount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Service Charge (${servicePercent.toInt()}%)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(serviceAmount), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (taxAmount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pajak PB1 (${taxPercent.toInt()}%)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(taxAmount), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Big Metro Pay Button
        Button(
            onClick = onPayClick,
            enabled = cartItems.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BAYAR",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = formatMoney(grandTotal),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun CartItemRow(
    item: CartItem,
    settings: CafeSettings,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (item.selectedVariant != null) {
                        Text(
                            text = "Varian: ${item.selectedVariant.name}",
                            fontSize = 11.sp,
                            color = MetroCobalt,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (item.selectedAddons.isNotEmpty()) {
                        val addonsStr = item.selectedAddons.joinToString { "+ ${it.addon.name}" }
                        Text(
                            text = addonsStr,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (item.note.isNotBlank()) {
                        Text(
                            text = "Catatan: ${item.note}",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }

                Text(
                    text = "${settings.currency} ${formatter.format(item.itemSubtotal)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quantity controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@ ${settings.currency} ${formatter.format(item.unitPrice)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onDecrease() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Remove, contentDescription = "Kurang", modifier = Modifier.size(14.dp))
                        }
                    }

                    Text(
                        text = "${item.quantity}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Surface(
                        shape = CircleShape,
                        color = MetroCobalt,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onIncrease() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.Gray, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun DiscountSelectorDialog(
    currentDiscount: Double,
    onDismiss: () -> Unit,
    onSelectDiscount: (Double) -> Unit
) {
    val presets = listOf(0.0, 5.0, 10.0, 15.0, 20.0, 25.0, 50.0)
    var customInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "PILIH DISKON (%)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.take(4).forEach { pct ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (currentDiscount == pct) MetroAmber else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onSelectDiscount(pct) }
                        ) {
                            Text(
                                text = "${pct.toInt()}%",
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (currentDiscount == pct) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.drop(4).forEach { pct ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (currentDiscount == pct) MetroAmber else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onSelectDiscount(pct) }
                        ) {
                            Text(
                                text = "${pct.toInt()}%",
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (currentDiscount == pct) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = customInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) customInput = it },
                    label = { Text("Persentase Kustom (%)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text("Batal")
                    }

                    Button(
                        onClick = {
                            val custom = customInput.toDoubleOrNull() ?: 0.0
                            onSelectDiscount(custom)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroAmber)
                    ) {
                        Text("Terapkan", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
