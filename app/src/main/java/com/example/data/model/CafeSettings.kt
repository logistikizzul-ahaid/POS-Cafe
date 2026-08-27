package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cafe_settings")
data class CafeSettings(
    @PrimaryKey val id: Int = 1,
    val cafeName: String = "Kopi Senja Cafe",
    val address: String = "Jl. Sudirman No. 45, Jakarta",
    val phone: String = "0812-3456-7890",
    val logoPath: String? = null,
    val receiptHeader: String = "Nikmati Kopi Terbaik Anda",
    val receiptFooter: String = "Terima Kasih Atas Kunjungan Anda!\nSelamat Menikmati",
    val taxPercent: Double = 10.0,
    val servicePercent: Double = 0.0,
    val currency: String = "Rp",
    val printerName: String? = null,
    val printerMac: String? = null,
    val paperWidth: Int = 58, // 58mm or 80mm
    val adminPin: String = "1234",
    val cashierName: String = "Kasir Utama"
)
