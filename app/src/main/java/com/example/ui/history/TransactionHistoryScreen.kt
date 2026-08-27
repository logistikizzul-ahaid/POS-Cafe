package com.example.ui.history

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CafeSettings
import com.example.data.model.TransactionWithDetails
import com.example.ui.components.AdminPinDialog
import com.example.ui.components.MetroHeader
import com.example.ui.components.ReceiptView
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroCobalt
import com.example.ui.theme.MetroCrimson
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroNavy
import com.example.ui.viewmodel.DateFilterType
import com.example.ui.viewmodel.PosViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionHistoryScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val transactions by viewModel.filteredTransactions.collectAsState()
    val dateFilter by viewModel.dateFilter.collectAsState()
    val searchQuery by viewModel.historySearchQuery.collectAsState()
    val statusFilter by viewModel.statusFilter.collectAsState()
    val settings by viewModel.cafeSettings.collectAsState()

    var selectedTxForDetail by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var txToVoid by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var txToRefund by remember { mutableStateOf<TransactionWithDetails?>(null) }

    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MetroHeader(
            title = "RIWAYAT TRANSAKSI",
            subtitle = "Daftar penjualan, cetak ulang struk, void & refund"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setHistorySearchQuery(it) },
                placeholder = { Text("Cari nomor transaksi, kasir, produk, pembayaran...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setHistorySearchQuery("") }) {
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

            Spacer(modifier = Modifier.height(10.dp))

            // Date Filters Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 6.dp)
            ) {
                val dateFilters = listOf(
                    DateFilterType.TODAY to "HARI INI",
                    DateFilterType.YESTERDAY to "KEMARIN",
                    DateFilterType.LAST_7_DAYS to "7 HARI",
                    DateFilterType.THIS_MONTH to "BULAN INI",
                    DateFilterType.ALL to "SEMUA"
                )

                items(dateFilters) { (filterType, label) ->
                    val isSelected = dateFilter == filterType
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) MetroCobalt else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { viewModel.setDateFilter(filterType) }
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Status Filter Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                val statusList = listOf(
                    null to "SEMUA STATUS",
                    "COMPLETED" to "SELESAI",
                    "VOID" to "VOID / BATAL",
                    "REFUNDED" to "REFUND"
                )

                statusList.forEach { (status, label) ->
                    val isSelected = statusFilter == status
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) MetroNavy else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { viewModel.setStatusFilter(status) }
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Transactions List
            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Tidak ada data transaksi", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.transaction.id }) { item ->
                        TransactionItemCard(
                            item = item,
                            settings = settings,
                            onClick = { selectedTxForDetail = item },
                            onPrintClick = {
                                viewModel.printTransaction(item, isReprint = true)
                            }
                        )
                    }
                }
            }
        }
    }

    // Detail & Actions Modal
    selectedTxForDetail?.let { txWithDetails ->
        val tx = txWithDetails.transaction

        Dialog(onDismissRequest = { selectedTxForDetail = null }) {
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
                    ReceiptView(
                        settings = settings,
                        txWithDetails = txWithDetails,
                        isReprint = true,
                        onPrintClick = {
                            viewModel.printTransaction(txWithDetails, isReprint = true)
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Void / Refund Action Buttons if Completed
                    if (tx.status == "COMPLETED") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    txToVoid = txWithDetails
                                    selectedTxForDetail = null
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MetroCrimson)
                            ) {
                                Text("VOID TRANSAKSI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    txToRefund = txWithDetails
                                    selectedTxForDetail = null
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MetroAmber)
                            ) {
                                Text("REFUND", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { selectedTxForDetail = null },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text("TUTUP")
                    }
                }
            }
        }
    }

    // Void Admin PIN Dialog
    txToVoid?.let { targetTx ->
        AdminPinDialog(
            title = "Otorisasi Void Transaksi",
            subtitle = "Membatalkan TRX ${targetTx.transaction.transactionNumber} dan mengembalikan stok",
            correctPin = settings.adminPin,
            requireReason = true,
            reasonLabel = "Alasan Pembatalan (Void)",
            onDismiss = { txToVoid = null },
            onConfirmed = { reason ->
                viewModel.voidTransaction(
                    transactionId = targetTx.transaction.id,
                    reason = reason,
                    onSuccess = {
                        Toast.makeText(context, "Transaksi berhasil di-VOID", Toast.LENGTH_SHORT).show()
                        txToVoid = null
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    // Refund Admin PIN Dialog
    txToRefund?.let { targetTx ->
        AdminPinDialog(
            title = "Otorisasi Refund Transaksi",
            subtitle = "Refund TRX ${targetTx.transaction.transactionNumber} dan mengembalikan stok",
            correctPin = settings.adminPin,
            requireReason = true,
            reasonLabel = "Alasan Refund",
            onDismiss = { txToRefund = null },
            onConfirmed = { reason ->
                viewModel.refundTransaction(
                    transactionId = targetTx.transaction.id,
                    reason = reason,
                    onSuccess = {
                        Toast.makeText(context, "Transaksi berhasil di-REFUND", Toast.LENGTH_SHORT).show()
                        txToRefund = null
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }
}

@Composable
fun TransactionItemCard(
    item: TransactionWithDetails,
    settings: CafeSettings,
    onClick: () -> Unit,
    onPrintClick: () -> Unit
) {
    val tx = item.transaction
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    val statusColor = when (tx.status) {
        "COMPLETED" -> MetroEmerald
        "VOID" -> MetroCrimson
        "REFUNDED" -> MetroAmber
        else -> Color.Gray
    }

    Card(
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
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
                        text = tx.transactionNumber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = statusColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = tx.status,
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "${dateFormat.format(Date(tx.transactionDate))} • Kasir: ${tx.cashier}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "${item.items.size} item (${item.items.joinToString { it.item.productName }.take(35)}...)",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${settings.currency} ${formatter.format(tx.grandTotal)}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = if (tx.status == "VOID") Color.Gray else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tx.paymentMethod,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MetroCobalt
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onPrintClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.Print, contentDescription = "Cetak", tint = MetroCobalt, modifier = Modifier.size(20.dp))
            }
        }
    }
}
