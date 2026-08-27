package com.example.ui.products

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Addon
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ProductVariant
import com.example.data.model.ProductWithVariants
import com.example.ui.components.MetroHeader
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroCobalt
import com.example.ui.theme.MetroCrimson
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroMagenta
import com.example.ui.theme.MetroNavy
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.MetroTeal
import com.example.ui.viewmodel.PosViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProductManagementScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("PRODUK", "KATEGORI", "ADD-ON / TOPPING")

    val allProductsWithVariants by viewModel.allProductsWithVariants.collectAsState()
    val allCategories by viewModel.allCategoriesList.collectAsState()
    val allAddons by viewModel.allAddonsList.collectAsState()
    val settings by viewModel.cafeSettings.collectAsState()

    var productToEdit by remember { mutableStateOf<ProductWithVariants?>(null) }
    var isAddingProduct by remember { mutableStateOf(false) }

    var categoryToEdit by remember { mutableStateOf<Category?>(null) }
    var isAddingCategory by remember { mutableStateOf(false) }

    var addonToEdit by remember { mutableStateOf<Addon?>(null) }
    var isAddingAddon by remember { mutableStateOf(false) }

    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MetroHeader(
            title = "MANAJEMEN MENU & MASTER DATA",
            subtitle = "Kelola produk, varian, kategori dan topping cafe",
            actions = {
                Button(
                    onClick = {
                        when (selectedTabIndex) {
                            0 -> isAddingProduct = true
                            1 -> isAddingCategory = true
                            2 -> isAddingAddon = true
                        }
                    },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (selectedTabIndex) {
                            0 -> "TAMBAH PRODUK"
                            1 -> "TAMBAH KATEGORI"
                            else -> "TAMBAH ADD-ON"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )

        // Metro Tabs
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MetroCobalt
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            when (selectedTabIndex) {
                0 -> {
                    // Products Tab
                    if (allProductsWithVariants.isEmpty()) {
                        EmptyPlaceholder("Belum ada produk. Tekan 'Tambah Produk' untuk membuat menu baru.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allProductsWithVariants, key = { it.product.id }) { item ->
                                val prod = item.product
                                val cat = allCategories.find { it.id == prod.categoryId }

                                Card(
                                    shape = RoundedCornerShape(4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = prod.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (cat != null) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(2.dp),
                                                        color = MetroCobalt.copy(alpha = 0.12f)
                                                    ) {
                                                        Text(
                                                            text = cat.name,
                                                            color = MetroCobalt,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(2.dp))

                                            Text(
                                                text = "Harga Jual: ${formatMoney(prod.price)} • HPP: ${formatMoney(prod.costPrice)}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            if (prod.trackStock) {
                                                Text(
                                                    text = "Stok: ${prod.stock} unit (Tracking aktif)",
                                                    fontSize = 11.sp,
                                                    color = if (prod.stock <= 5) MetroCrimson else MetroEmerald,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            if (item.variants.isNotEmpty()) {
                                                Text(
                                                    text = "Varian (${item.variants.size}): " + item.variants.joinToString { it.name },
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }

                                        Row {
                                            IconButton(onClick = { productToEdit = item }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MetroCobalt)
                                            }
                                            IconButton(onClick = {
                                                viewModel.deleteProduct(prod) {
                                                    Toast.makeText(context, "Produk dihapus", Toast.LENGTH_SHORT).show()
                                                }
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MetroCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Categories Tab
                    if (allCategories.isEmpty()) {
                        EmptyPlaceholder("Belum ada kategori.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allCategories, key = { it.id }) { cat ->
                                val catColor = try {
                                    Color(android.graphics.Color.parseColor(cat.colorHex))
                                } catch (_: Exception) {
                                    MetroTeal
                                }

                                Card(
                                    shape = RoundedCornerShape(4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(catColor)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = cat.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                                Text(
                                                    text = "Urutan Tampil: ${cat.sortOrder}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Row {
                                            IconButton(onClick = { categoryToEdit = cat }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MetroCobalt)
                                            }
                                            IconButton(onClick = {
                                                viewModel.deleteCategory(cat) {
                                                    Toast.makeText(context, "Kategori dihapus", Toast.LENGTH_SHORT).show()
                                                }
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MetroCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Add-ons Tab
                    if (allAddons.isEmpty()) {
                        EmptyPlaceholder("Belum ada add-on / topping.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allAddons, key = { it.id }) { addon ->
                                Card(
                                    shape = RoundedCornerShape(4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = addon.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Harga Tambahan: ${formatMoney(addon.price)}",
                                                fontSize = 12.sp,
                                                color = MetroCobalt,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Row {
                                            IconButton(onClick = { addonToEdit = addon }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MetroCobalt)
                                            }
                                            IconButton(onClick = {
                                                viewModel.deleteAddon(addon) {
                                                    Toast.makeText(context, "Add-on dihapus", Toast.LENGTH_SHORT).show()
                                                }
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MetroCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal: Add / Edit Product
    if (isAddingProduct || productToEdit != null) {
        ProductEditDialog(
            initialProduct = productToEdit,
            categories = allCategories,
            currency = settings.currency,
            onDismiss = {
                isAddingProduct = false
                productToEdit = null
            },
            onSave = { product, variants ->
                viewModel.saveProduct(product, variants) {
                    Toast.makeText(context, "Produk berhasil disimpan", Toast.LENGTH_SHORT).show()
                    isAddingProduct = false
                    productToEdit = null
                }
            }
        )
    }

    // Modal: Add / Edit Category
    if (isAddingCategory || categoryToEdit != null) {
        CategoryEditDialog(
            initialCategory = categoryToEdit,
            onDismiss = {
                isAddingCategory = false
                categoryToEdit = null
            },
            onSave = { category ->
                viewModel.saveCategory(category) {
                    Toast.makeText(context, "Kategori berhasil disimpan", Toast.LENGTH_SHORT).show()
                    isAddingCategory = false
                    categoryToEdit = null
                }
            }
        )
    }

    // Modal: Add / Edit Addon
    if (isAddingAddon || addonToEdit != null) {
        AddonEditDialog(
            initialAddon = addonToEdit,
            currency = settings.currency,
            onDismiss = {
                isAddingAddon = false
                addonToEdit = null
            },
            onSave = { addon ->
                viewModel.saveAddon(addon) {
                    Toast.makeText(context, "Add-on berhasil disimpan", Toast.LENGTH_SHORT).show()
                    isAddingAddon = false
                    addonToEdit = null
                }
            }
        )
    }
}

@Composable
fun EmptyPlaceholder(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Color.Gray, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductEditDialog(
    initialProduct: ProductWithVariants?,
    categories: List<Category>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Product, List<ProductVariant>) -> Unit
) {
    val existingProd = initialProduct?.product
    var name by remember { mutableStateOf(existingProd?.name ?: "") }
    var description by remember { mutableStateOf(existingProd?.description ?: "") }
    var priceStr by remember { mutableStateOf(existingProd?.price?.toInt()?.toString() ?: "") }
    var costPriceStr by remember { mutableStateOf(existingProd?.costPrice?.toInt()?.toString() ?: "0") }
    var stockStr by remember { mutableStateOf(existingProd?.stock?.toString() ?: "0") }
    var trackStock by remember { mutableStateOf(existingProd?.trackStock ?: false) }
    var selectedCategoryId by remember {
        mutableStateOf(existingProd?.categoryId ?: categories.firstOrNull()?.id ?: 1L)
    }

    val variantsList = remember {
        mutableStateListOf<ProductVariant>().apply {
            initialProduct?.variants?.let { addAll(it) }
        }
    }

    var newVariantName by remember { mutableStateOf("") }
    var newVariantPriceStr by remember { mutableStateOf("0") }

    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (existingProd == null) "TAMBAH PRODUK BARU" else "EDIT PRODUK",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Produk") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Kategori Selector
                Text("Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategoryId == cat.id
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) MetroCobalt else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { selectedCategoryId = cat.id }
                        ) {
                            Text(
                                text = cat.name,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { if (it.all { c -> c.isDigit() }) priceStr = it },
                        label = { Text("Harga Jual ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = costPriceStr,
                        onValueChange = { if (it.all { c -> c.isDigit() }) costPriceStr = it },
                        label = { Text("HPP Modal ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Stock tracking toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Manajemen Stok (Track Stock)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Stok akan berkurang otomatis tiap penjualan", fontSize = 10.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = trackStock,
                        onCheckedChange = { trackStock = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = MetroEmerald)
                    )
                }

                if (trackStock) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = stockStr,
                        onValueChange = { if (it.all { c -> c.isDigit() }) stockStr = it },
                        label = { Text("Jumlah Stok") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Variants Section
                Text("VARIAN PRODUK (OPSIONAL)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))

                variantsList.forEachIndexed { index, v ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("• ${v.name} (+${v.additionalPrice.toInt()})", fontSize = 12.sp)
                        IconButton(
                            onClick = { variantsList.removeAt(index) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Hapus Varian", tint = Color.Gray, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newVariantName,
                        onValueChange = { newVariantName = it },
                        placeholder = { Text("Nama Varian (cth: Large)", fontSize = 11.sp) },
                        modifier = Modifier.weight(1.2f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newVariantPriceStr,
                        onValueChange = { if (it.all { c -> c.isDigit() }) newVariantPriceStr = it },
                        placeholder = { Text("+Harga", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            if (newVariantName.isNotBlank()) {
                                variantsList.add(
                                    ProductVariant(
                                        productId = existingProd?.id ?: 0L,
                                        name = newVariantName.trim(),
                                        additionalPrice = newVariantPriceStr.toDoubleOrNull() ?: 0.0
                                    )
                                )
                                newVariantName = ""
                                newVariantPriceStr = "0"
                            }
                        },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroCobalt)
                    ) {
                        Text("+", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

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
                            if (name.isBlank()) return@Button
                            val prod = Product(
                                id = existingProd?.id ?: 0L,
                                categoryId = selectedCategoryId,
                                name = name.trim(),
                                description = description.trim(),
                                price = priceStr.toDoubleOrNull() ?: 0.0,
                                costPrice = costPriceStr.toDoubleOrNull() ?: 0.0,
                                stock = stockStr.toIntOrNull() ?: 0,
                                trackStock = trackStock
                            )
                            onSave(prod, variantsList.toList())
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryEditDialog(
    initialCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit
) {
    var name by remember { mutableStateOf(initialCategory?.name ?: "") }
    var sortOrderStr by remember { mutableStateOf(initialCategory?.sortOrder?.toString() ?: "1") }
    var selectedColor by remember { mutableStateOf(initialCategory?.colorHex ?: "#0078D7") }

    val colorPresets = listOf(
        "#0078D7", "#008272", "#107C41", "#FF8C00",
        "#E81123", "#68217A", "#D80073", "#5A5A5A"
    )

    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(20.dp)
            ) {
                Text(
                    text = if (initialCategory == null) "TAMBAH KATEGORI" else "EDIT KATEGORI",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kategori") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = sortOrderStr,
                    onValueChange = { if (it.all { c -> c.isDigit() }) sortOrderStr = it },
                    label = { Text("Urutan Tampil") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Pilih Warna Metro UI", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colorPresets.forEach { hex ->
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        val color = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                                .clickable { selectedColor = hex }
                                .then(
                                    if (isSelected) Modifier.padding(2.dp)
                                    else Modifier
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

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
                            if (name.isBlank()) return@Button
                            val cat = Category(
                                id = initialCategory?.id ?: 0L,
                                name = name.trim(),
                                colorHex = selectedColor,
                                sortOrder = sortOrderStr.toIntOrNull() ?: 1
                            )
                            onSave(cat)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddonEditDialog(
    initialAddon: Addon?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Addon) -> Unit
) {
    var name by remember { mutableStateOf(initialAddon?.name ?: "") }
    var priceStr by remember { mutableStateOf(initialAddon?.price?.toInt()?.toString() ?: "") }

    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(20.dp)
            ) {
                Text(
                    text = if (initialAddon == null) "TAMBAH ADD-ON / TOPPING" else "EDIT ADD-ON",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Topping / Add-on") },
                    placeholder = { Text("Contoh: Extra Shot, Boba...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { if (it.all { c -> c.isDigit() }) priceStr = it },
                    label = { Text("Harga Tambahan ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(20.dp))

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
                            if (name.isBlank()) return@Button
                            val addon = Addon(
                                id = initialAddon?.id ?: 0L,
                                name = name.trim(),
                                price = priceStr.toDoubleOrNull() ?: 0.0
                            )
                            onSave(addon)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
