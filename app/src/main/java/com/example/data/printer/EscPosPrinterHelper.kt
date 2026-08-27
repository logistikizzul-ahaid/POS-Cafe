package com.example.data.printer

import com.example.data.model.CafeSettings
import com.example.data.model.TransactionWithDetails
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EscPosPrinterHelper {

    // ESC/POS Commands
    private val CMD_INIT = byteArrayOf(0x1B, 0x40) // Initialize printer
    private val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val CMD_ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02)
    private val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val CMD_DOUBLE_SIZE = byteArrayOf(0x1D, 0x21, 0x11)
    private val CMD_NORMAL_SIZE = byteArrayOf(0x1D, 0x21, 0x00)
    private val CMD_FEED_LINE = byteArrayOf(0x0A)
    private val CMD_FEED_3_LINES = byteArrayOf(0x1B, 0x64, 0x03)
    private val CMD_CUT_PAPER = byteArrayOf(0x1D, 0x56, 0x42, 0x00)

    private const val DEFAULT_LINE_WIDTH_58MM = 32

    private fun formatCurrency(amount: Double, currency: String): String {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "$currency ${formatter.format(amount)}"
    }

    private fun formatShortCurrency(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return formatter.format(amount)
    }

    /**
     * Builds standard ESC/POS byte sequence for 58mm Thermal Printer
     */
    fun buildEscPosBytes(
        settings: CafeSettings,
        txWithDetails: TransactionWithDetails,
        isReprint: Boolean = false
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val width = if (settings.paperWidth == 80) 42 else DEFAULT_LINE_WIDTH_58MM
        val divider = "-".repeat(width)
        val doubleDivider = "=".repeat(width)
        val tx = txWithDetails.transaction

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date(tx.transactionDate))

        // 1. Initialize
        out.write(CMD_INIT)

        // 2. Header (Center align)
        out.write(CMD_ALIGN_CENTER)
        out.write(CMD_BOLD_ON)
        out.write(CMD_DOUBLE_SIZE)
        out.write("${settings.cafeName}\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_NORMAL_SIZE)
        out.write(CMD_BOLD_OFF)

        if (settings.address.isNotBlank()) {
            out.write("${settings.address}\n".toByteArray(Charsets.UTF_8))
        }
        if (settings.phone.isNotBlank()) {
            out.write("Telp: ${settings.phone}\n".toByteArray(Charsets.UTF_8))
        }
        if (settings.receiptHeader.isNotBlank()) {
            out.write("${settings.receiptHeader}\n".toByteArray(Charsets.UTF_8))
        }

        if (isReprint) {
            out.write(CMD_BOLD_ON)
            out.write("*** CETAK ULANG (REPRINT) ***\n".toByteArray(Charsets.UTF_8))
            out.write(CMD_BOLD_OFF)
        }
        if (tx.status == "VOID") {
            out.write(CMD_BOLD_ON)
            out.write("*** TRANSAKSI VOID / BATAL ***\n".toByteArray(Charsets.UTF_8))
            out.write(CMD_BOLD_OFF)
        } else if (tx.status == "REFUNDED") {
            out.write(CMD_BOLD_ON)
            out.write("*** TRANSAKSI REFUNDED ***\n".toByteArray(Charsets.UTF_8))
            out.write(CMD_BOLD_OFF)
        }

        // 3. Metadata
        out.write(CMD_ALIGN_LEFT)
        out.write("$divider\n".toByteArray(Charsets.UTF_8))
        out.write(formatTwoColumn("TRX: ${tx.transactionNumber}", "", width).toByteArray(Charsets.UTF_8))
        out.write(formatTwoColumn("Kasir: ${tx.cashier}", dateStr, width).toByteArray(Charsets.UTF_8))
        out.write("$divider\n".toByteArray(Charsets.UTF_8))

        // 4. Items
        for (itemWithAddon in txWithDetails.items) {
            val item = itemWithAddon.item
            val itemTitle = if (!item.variantName.isNullOrBlank()) {
                "${item.productName} (${item.variantName})"
            } else {
                item.productName
            }
            out.write("$itemTitle\n".toByteArray(Charsets.UTF_8))

            val qtyLine = "  ${item.quantity} x ${formatShortCurrency(item.basePrice + item.variantPrice)}"
            val subtotalStr = formatShortCurrency(item.subtotal)
            out.write(formatTwoColumn(qtyLine, subtotalStr, width).toByteArray(Charsets.UTF_8))

            // Addons
            for (addon in itemWithAddon.addons) {
                val addonLine = "  + ${addon.addonName} (${addon.quantity}x)"
                val addonSubtotal = formatShortCurrency(addon.subtotal)
                out.write(formatTwoColumn(addonLine, addonSubtotal, width).toByteArray(Charsets.UTF_8))
            }

            if (!item.note.isNullOrBlank()) {
                out.write("  * Catatan: ${item.note}\n".toByteArray(Charsets.UTF_8))
            }
        }

        // 5. Financial Summary
        out.write("$divider\n".toByteArray(Charsets.UTF_8))
        out.write(formatTwoColumn("SUBTOTAL", formatCurrency(tx.subtotal, settings.currency), width).toByteArray(Charsets.UTF_8))

        if (tx.discountAmount > 0) {
            val discLabel = if (tx.discountPercent > 0) "DISKON (${tx.discountPercent.toInt()}%)" else "DISKON"
            out.write(formatTwoColumn(discLabel, "-${formatCurrency(tx.discountAmount, settings.currency)}", width).toByteArray(Charsets.UTF_8))
        }

        if (tx.serviceAmount > 0) {
            out.write(formatTwoColumn("SERVICE (${tx.servicePercent.toInt()}%)", formatCurrency(tx.serviceAmount, settings.currency), width).toByteArray(Charsets.UTF_8))
        }

        if (tx.taxAmount > 0) {
            out.write(formatTwoColumn("PAJAK (${tx.taxPercent.toInt()}%)", formatCurrency(tx.taxAmount, settings.currency), width).toByteArray(Charsets.UTF_8))
        }

        out.write("$doubleDivider\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_BOLD_ON)
        out.write(CMD_DOUBLE_SIZE)
        out.write(CMD_ALIGN_LEFT)
        out.write(formatTwoColumn("TOTAL", formatCurrency(tx.grandTotal, settings.currency), width / 2).toByteArray(Charsets.UTF_8))
        out.write(CMD_NORMAL_SIZE)
        out.write(CMD_BOLD_OFF)
        out.write("$divider\n".toByteArray(Charsets.UTF_8))

        // 6. Payment info
        out.write(formatTwoColumn("METODE", tx.paymentMethod, width).toByteArray(Charsets.UTF_8))
        out.write(formatTwoColumn("BAYAR", formatCurrency(tx.paymentAmount, settings.currency), width).toByteArray(Charsets.UTF_8))
        if (tx.paymentMethod == "CASH" || tx.changeAmount > 0) {
            out.write(formatTwoColumn("KEMBALI", formatCurrency(tx.changeAmount, settings.currency), width).toByteArray(Charsets.UTF_8))
        }

        // 7. Footer
        out.write("$divider\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_ALIGN_CENTER)
        if (settings.receiptFooter.isNotBlank()) {
            out.write("${settings.receiptFooter}\n".toByteArray(Charsets.UTF_8))
        }
        out.write(CMD_FEED_3_LINES)
        out.write(CMD_CUT_PAPER)

        return out.toByteArray()
    }

    /**
     * Builds clean plain-text string representation of 58mm thermal receipt
     */
    fun buildPlainTextReceipt(
        settings: CafeSettings,
        txWithDetails: TransactionWithDetails,
        isReprint: Boolean = false
    ): String {
        val width = if (settings.paperWidth == 80) 42 else DEFAULT_LINE_WIDTH_58MM
        val divider = "-".repeat(width)
        val doubleDivider = "=".repeat(width)
        val tx = txWithDetails.transaction
        val sb = StringBuilder()

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date(tx.transactionDate))

        fun center(text: String): String {
            val trimmed = text.trim()
            if (trimmed.length >= width) return trimmed
            val padding = (width - trimmed.length) / 2
            return " ".repeat(padding) + trimmed
        }

        sb.append(center(settings.cafeName)).append("\n")
        if (settings.address.isNotBlank()) sb.append(center(settings.address)).append("\n")
        if (settings.phone.isNotBlank()) sb.append(center("Telp: " + settings.phone)).append("\n")
        if (settings.receiptHeader.isNotBlank()) sb.append(center(settings.receiptHeader)).append("\n")

        if (isReprint) sb.append(center("*** CETAK ULANG ***")).append("\n")
        if (tx.status == "VOID") sb.append(center("*** TRANSAKSI VOID ***")).append("\n")
        else if (tx.status == "REFUNDED") sb.append(center("*** TRANSAKSI REFUNDED ***")).append("\n")

        sb.append(divider).append("\n")
        sb.append(formatTwoColumn("TRX: ${tx.transactionNumber}", "", width))
        sb.append(formatTwoColumn("Kasir: ${tx.cashier}", dateStr, width))
        sb.append(divider).append("\n")

        for (itemWithAddon in txWithDetails.items) {
            val item = itemWithAddon.item
            val itemTitle = if (!item.variantName.isNullOrBlank()) {
                "${item.productName} (${item.variantName})"
            } else {
                item.productName
            }
            sb.append(itemTitle).append("\n")

            val qtyLine = "  ${item.quantity} x ${formatShortCurrency(item.basePrice + item.variantPrice)}"
            val subtotalStr = formatShortCurrency(item.subtotal)
            sb.append(formatTwoColumn(qtyLine, subtotalStr, width))

            for (addon in itemWithAddon.addons) {
                val addonLine = "  + ${addon.addonName} (${addon.quantity}x)"
                val addonSubtotal = formatShortCurrency(addon.subtotal)
                sb.append(formatTwoColumn(addonLine, addonSubtotal, width))
            }

            if (!item.note.isNullOrBlank()) {
                sb.append("  * Catatan: ").append(item.note).append("\n")
            }
        }

        sb.append(divider).append("\n")
        sb.append(formatTwoColumn("SUBTOTAL", formatCurrency(tx.subtotal, settings.currency), width))

        if (tx.discountAmount > 0) {
            val discLabel = if (tx.discountPercent > 0) "DISKON (${tx.discountPercent.toInt()}%)" else "DISKON"
            sb.append(formatTwoColumn(discLabel, "-${formatCurrency(tx.discountAmount, settings.currency)}", width))
        }

        if (tx.serviceAmount > 0) {
            sb.append(formatTwoColumn("SERVICE (${tx.servicePercent.toInt()}%)", formatCurrency(tx.serviceAmount, settings.currency), width))
        }

        if (tx.taxAmount > 0) {
            sb.append(formatTwoColumn("PAJAK (${tx.taxPercent.toInt()}%)", formatCurrency(tx.taxAmount, settings.currency), width))
        }

        sb.append(doubleDivider).append("\n")
        sb.append(formatTwoColumn("TOTAL", formatCurrency(tx.grandTotal, settings.currency), width))
        sb.append(divider).append("\n")

        sb.append(formatTwoColumn("METODE", tx.paymentMethod, width))
        sb.append(formatTwoColumn("BAYAR", formatCurrency(tx.paymentAmount, settings.currency), width))
        if (tx.paymentMethod == "CASH" || tx.changeAmount > 0) {
            sb.append(formatTwoColumn("KEMBALI", formatCurrency(tx.changeAmount, settings.currency), width))
        }

        sb.append(divider).append("\n")
        if (settings.receiptFooter.isNotBlank()) {
            settings.receiptFooter.lines().forEach { line ->
                sb.append(center(line)).append("\n")
            }
        }

        return sb.toString()
    }

    /**
     * Test print byte sequence
     */
    fun buildTestPrintBytes(settings: CafeSettings): ByteArray {
        val out = ByteArrayOutputStream()
        val width = if (settings.paperWidth == 80) 42 else DEFAULT_LINE_WIDTH_58MM
        val divider = "-".repeat(width)

        out.write(CMD_INIT)
        out.write(CMD_ALIGN_CENTER)
        out.write(CMD_BOLD_ON)
        out.write(CMD_DOUBLE_SIZE)
        out.write("${settings.cafeName}\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_NORMAL_SIZE)
        out.write(CMD_BOLD_OFF)
        out.write("TEST PRINT BERHASIL\n".toByteArray(Charsets.UTF_8))
        out.write("Printer Thermal ${settings.paperWidth}mm ESC/POS\n".toByteArray(Charsets.UTF_8))
        out.write("$divider\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_ALIGN_LEFT)
        out.write(formatTwoColumn("Status Koneksi", "TERHUBUNG", width).toByteArray(Charsets.UTF_8))
        out.write(formatTwoColumn("Lebar Kertas", "${settings.paperWidth} mm", width).toByteArray(Charsets.UTF_8))
        out.write(formatTwoColumn("Waktu Tes", SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()), width).toByteArray(Charsets.UTF_8))
        out.write("$divider\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_ALIGN_CENTER)
        out.write("Siap Digunakan Untuk Kasir POS\n".toByteArray(Charsets.UTF_8))
        out.write(CMD_FEED_3_LINES)
        out.write(CMD_CUT_PAPER)

        return out.toByteArray()
    }

    private fun formatTwoColumn(left: String, right: String, totalWidth: Int): String {
        val space = totalWidth - left.length - right.length
        return if (space > 0) {
            left + " ".repeat(space) + right + "\n"
        } else {
            // If it exceeds, wrap or truncate left
            val available = totalWidth - right.length - 1
            if (available > 0) {
                left.take(available) + " " + right + "\n"
            } else {
                "$left\n$right\n"
            }
        }
    }
}
