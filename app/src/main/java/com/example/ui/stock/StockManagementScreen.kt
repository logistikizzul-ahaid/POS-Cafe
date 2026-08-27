package com.example.ui.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MetroHeader
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroCobalt
import com.example.ui.theme.MetroCrimson
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroNavy
import com.example.ui.theme.MetroTeal
import com.example.ui.viewmodel.PosViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun StockManagementScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    val allProducts by viewModel.allRawProducts.collectAsState()
    val settings by viewModel.cafeSettings.collectAsState()
    val trackedProducts = allProducts.filter { it.trackStock }

    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    val totalTrackedItems = trackedProducts.size
    val totalStockQty = trackedProducts.sumOf { it.stock }
    val totalStockValue = trackedProducts.sumOf { it.costPrice * it.stock }
    val lowStockCount = trackedProducts.count { it.stock < 10 }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MetroHeader(
            title = "MANAJEMEN STOK & INVENTARIS",
            subtitle = "Pantau persediaan bahan, kurangi/tambah stok secara real-time"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Metro Metrics Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MetroNavy,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("TOTAL STOK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("$totalStockQty Pcs", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("$totalTrackedItems Menu Dilacak", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }

                Surface(
                    color = if (lowStockCount > 0) MetroCrimson else MetroEmerald,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("STOK MENIPIS (<10)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("$lowStockCount Produk", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Perlu restock segera", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }

                Surface(
                    color = MetroTeal,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("VALUASI MODAL STOK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(formatMoney(totalStockValue), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, fontFamily = FontFamily.Monospace)
                        Text("Berdasarkan HPP", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (trackedProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Inventory, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Belum ada produk dengan pelacakan stok aktif.", color = Color.Gray, fontSize = 13.sp)
                        Text("Aktifkan 'Track Stock' pada menu Manajemen Menu.", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trackedProducts, key = { it.id }) { product ->
                        val isLowStock = product.stock < 10
                        val isOutOfStock = product.stock <= 0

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
                                            text = product.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isOutOfStock) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(shape = RoundedCornerShape(2.dp), color = MetroCrimson) {
                                                Text(
                                                    text = "HABIS",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else if (isLowStock) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(shape = RoundedCornerShape(2.dp), color = MetroAmber) {
                                                Text(
                                                    text = "MENIPIS",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Harga Jual: ${formatMoney(product.price)} • HPP: ${formatMoney(product.costPrice)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Nilai Stok: ${formatMoney(product.costPrice * product.stock)}",
                                        fontSize = 11.sp,
                                        color = MetroCobalt,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                // Stock modifier +/-
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (product.stock > 0) {
                                                    viewModel.updateProductStock(product.id, product.stock - 1)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Kurang", modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    Text(
                                        text = "${product.stock}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isOutOfStock) MetroCrimson else if (isLowStock) MetroAmber else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.width(40.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )

                                    Surface(
                                        shape = CircleShape,
                                        color = MetroCobalt,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                viewModel.updateProductStock(product.id, product.stock + 1)
                                            }
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = Color.White, modifier = Modifier.size(16.dp))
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
