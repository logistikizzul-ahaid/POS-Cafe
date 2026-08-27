package com.example.ui.reports

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.MetroTeal
import com.example.ui.viewmodel.PosViewModel
import com.example.ui.viewmodel.ReportPeriod
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val summary by viewModel.salesSummary.collectAsState()
    val topProducts by viewModel.topProducts.collectAsState()
    val paymentBreakdown by viewModel.paymentBreakdown.collectAsState()
    val reportPeriod by viewModel.reportPeriod.collectAsState()
    val settings by viewModel.cafeSettings.collectAsState()

    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    val periods = listOf(
        ReportPeriod.TODAY to "HARI INI",
        ReportPeriod.LAST_7_DAYS to "7 HARI TERAKHIR",
        ReportPeriod.THIS_MONTH to "BULAN INI",
        ReportPeriod.ALL_TIME to "SEMUA WAKTU"
    )

    val averageTicket = if (summary.totalTransactions > 0) summary.grossSales / summary.totalTransactions else 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MetroHeader(
            title = "LAPORAN & ANALITIK PENJUALAN",
            subtitle = "Ringkasan omset, produk terlaris, laba kotor & metode pembayaran",
            actions = {
                Button(
                    onClick = {
                        val reportText = buildString {
                            appendLine("=== LAPORAN PENJUALAN ${settings.cafeName.uppercase()} ===")
                            appendLine("Periode: ${reportPeriod.name}")
                            appendLine("Waktu Cetak: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}")
                            appendLine("--------------------------------")
                            appendLine("Total Omset Kotor : ${formatMoney(summary.grossSales)}")
                            appendLine("Total Omset Bersih: ${formatMoney(summary.netSales)}")
                            appendLine("Total Transaksi   : ${summary.totalTransactions} transaksi")
                            appendLine("Total Item Terjual: ${summary.totalItemsSold} pcs")
                            appendLine("Rata-rata Order   : ${formatMoney(averageTicket)}")
                            appendLine("Total Pajak (PB1) : ${formatMoney(summary.totalTax)}")
                            appendLine("Total Service     : ${formatMoney(summary.totalService)}")
                            appendLine("Total Diskon      : ${formatMoney(summary.totalDiscount)}")
                            appendLine("Total Modal (HPP) : ${formatMoney(summary.totalHpp)}")
                            appendLine("Estimasi Laba Kotor: ${formatMoney(summary.grossProfit)}")
                            appendLine("--------------------------------")
                            appendLine("TOP PRODUK TERLARIS:")
                            topProducts.forEachIndexed { i, p ->
                                appendLine("${i + 1}. ${p.productName} (${p.totalQuantity} pcs) - ${formatMoney(p.totalRevenue)}")
                            }
                            appendLine("--------------------------------")
                            appendLine("METODE PEMBAYARAN:")
                            paymentBreakdown.forEach { pm ->
                                appendLine("- ${pm.method}: ${pm.count} tx (${formatMoney(pm.totalAmount)})")
                            }
                        }

                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, reportText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Laporan"))
                    },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MetroCobalt)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BAGIKAN", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Period Filter Selector
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                items(periods) { (period, label) ->
                    val isSelected = reportPeriod == period
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) MetroCobalt else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { viewModel.setReportPeriod(period) }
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Key Revenue Metric Metro Tile
                item {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MetroEmerald,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "TOTAL OMSET PENJUALAN (GROSS SALES)",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatMoney(summary.grossSales),
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${summary.totalTransactions} Transaksi • ${summary.totalItemsSold} Item Terjual • Rata-rata Order: ${formatMoney(averageTicket)}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Grid Metrics (3 Tiles)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricCard(
                            title = "ESTIMASI LABA KOTOR",
                            value = formatMoney(summary.grossProfit),
                            subtitle = "Omset - Modal HPP",
                            color = MetroTeal,
                            modifier = Modifier.weight(1f)
                        )

                        MetricCard(
                            title = "TOTAL DISKON",
                            value = formatMoney(summary.totalDiscount),
                            subtitle = "Promosi diberikan",
                            color = MetroAmber,
                            modifier = Modifier.weight(1f)
                        )

                        MetricCard(
                            title = "PAJAK & SERVICE",
                            value = formatMoney(summary.totalTax + summary.totalService),
                            subtitle = "PB1 & Service Charge",
                            color = MetroNavy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Top Products Ranking
                item {
                    Card(
                        shape = RoundedCornerShape(4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MetroCobalt, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "PRODUK TERLARIS (TOP SELLING)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                            if (topProducts.isEmpty()) {
                                Text("Belum ada data penjualan pada periode ini", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
                            } else {
                                topProducts.forEachIndexed { index, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (index < 3) MetroCobalt else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${index + 1}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (index < 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = item.productName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${item.totalQuantity} Terjual",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Text(
                                            text = formatMoney(item.totalRevenue),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Method Breakdown
                item {
                    Card(
                        shape = RoundedCornerShape(4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.PieChart, contentDescription = null, tint = MetroPurple, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "BREAKDOWN METODE PEMBAYARAN",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                            if (paymentBreakdown.isEmpty()) {
                                Text("Belum ada data pembayaran", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
                            } else {
                                paymentBreakdown.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = item.method,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${item.count} Transaksi",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = formatMoney(item.totalAmount),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MetroNavy
                                        )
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

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = color,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, fontFamily = FontFamily.Monospace)
            Text(subtitle, fontSize = 9.sp, color = Color.White.copy(alpha = 0.75f))
        }
    }
}
