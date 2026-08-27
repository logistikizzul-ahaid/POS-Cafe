package com.example.ui.pos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.QrCode2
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CafeSettings
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroCobalt
import com.example.ui.theme.MetroCrimson
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroNavy
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.MetroTeal
import java.text.NumberFormat
import java.util.Locale

data class PaymentMethodOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentDialog(
    grandTotal: Double,
    subtotal: Double,
    discountAmount: Double,
    taxAmount: Double,
    serviceAmount: Double,
    settings: CafeSettings,
    onDismiss: () -> Unit,
    onConfirmPayment: (method: String, amount: Double) -> Unit
) {
    var selectedMethod by remember { mutableStateOf("CASH") }
    var cashInputString by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
    fun formatMoney(amount: Double): String = "${settings.currency} ${formatter.format(amount)}"

    val paymentMethods = listOf(
        PaymentMethodOption("CASH", "TUNAI", Icons.Default.Money, MetroEmerald),
        PaymentMethodOption("QRIS", "QRIS", Icons.Default.QrCode2, MetroCobalt),
        PaymentMethodOption("DEBIT", "DEBIT", Icons.Default.CreditCard, MetroTeal),
        PaymentMethodOption("CREDIT", "KREDIT", Icons.Default.CreditCard, MetroPurple),
        PaymentMethodOption("TRANSFER", "TRANSFER", Icons.Default.AccountBalance, MetroNavy),
        PaymentMethodOption("E-WALLET", "E-WALLET", Icons.Default.AccountBalanceWallet, MetroAmber)
    )

    // Calculate cash amount & change
    val cashAmount = cashInputString.toDoubleOrNull() ?: 0.0
    val isCash = selectedMethod == "CASH"
    val changeAmount = if (isCash) (cashAmount - grandTotal).coerceAtLeast(0.0) else 0.0
    val isPaymentValid = if (isCash) cashAmount >= grandTotal else true

    // Quick cash presets for convenience
    val quickPresets = listOf(
        grandTotal,
        50000.0,
        100000.0,
        200000.0,
        500000.0
    ).filter { it >= grandTotal }.distinct().take(4)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header & Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PEMBAYARAN",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pilih metode dan konfirmasi nominal",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Grand Total Banner (Metro Style)
                Surface(
                    color = MetroNavy,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "TOTAL TAGIHAN",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(grandTotal),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Payment Methods Tiles
                Text(
                    text = "METODE PEMBAYARAN",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    paymentMethods.forEach { method ->
                        val isSelected = selectedMethod == method.id
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) method.color else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    selectedMethod = method.id
                                    errorMessage = null
                                    if (method.id == "CASH" && cashInputString.isEmpty()) {
                                        cashInputString = grandTotal.toInt().toString()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = method.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = method.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Specific Method Content
                if (isCash) {
                    // Quick Cash Presets
                    Text(
                        text = "PILIHAN CEPAT TUNAI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (cashAmount == grandTotal) MetroEmerald else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { cashInputString = grandTotal.toLong().toString() }
                        ) {
                            Text(
                                text = "Uang Pas",
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (cashAmount == grandTotal) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        quickPresets.filter { it > grandTotal }.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (cashAmount == preset) MetroEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { cashInputString = preset.toLong().toString() }
                            ) {
                                Text(
                                    text = formatter.format(preset),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cashAmount == preset) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cash Input Field
                    OutlinedTextField(
                        value = cashInputString,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) {
                                cashInputString = input
                                errorMessage = null
                            }
                        },
                        label = { Text("Nominal Diterima (${settings.currency})") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Text(
                                text = settings.currency,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 12.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Change Display
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isPaymentValid) MetroEmerald.copy(alpha = 0.12f) else MetroCrimson.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "KEMBALIAN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isPaymentValid) MetroEmerald else MetroCrimson
                            )
                            Text(
                                text = if (cashAmount > 0) formatMoney(changeAmount) else formatMoney(0.0),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = if (isPaymentValid) MetroEmerald else MetroCrimson,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    if (!isPaymentValid && cashAmount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Nominal pembayaran kurang ${formatMoney(grandTotal - cashAmount)}",
                            color = MetroCrimson,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (selectedMethod == "QRIS") {
                    // Simulated QRIS Box
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "QRIS Code",
                                tint = MetroCobalt,
                                modifier = Modifier.size(140.dp)
                            )
                            Text(
                                text = "QRIS STANDAR PEMBAYARAN NASIONAL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MetroNavy
                            )
                            Text(
                                text = settings.cafeName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "NMID: ID102030405060",
                                fontSize = 10.sp,
                                color = Color.Gray,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                } else {
                    // Non-cash electronic details
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Metode Terpilih: $selectedMethod",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Nominal akan diproses sebesar ${formatMoney(grandTotal)}. Pastikan transaksi EDC / transfer telah berhasil.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            if (isCash) {
                                if (cashAmount < grandTotal) {
                                    errorMessage = "Nominal pembayaran kurang dari total tagihan!"
                                    return@Button
                                }
                                onConfirmPayment("CASH", cashAmount)
                            } else {
                                onConfirmPayment(selectedMethod, grandTotal)
                            }
                        },
                        enabled = isPaymentValid,
                        modifier = Modifier.weight(2f),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SELESAIKAN BAYAR",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
