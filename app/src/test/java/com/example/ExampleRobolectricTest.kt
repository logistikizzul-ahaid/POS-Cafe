package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CafeSettings
import com.example.data.model.Transaction
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionItemWithAddons
import com.example.data.model.TransactionWithDetails
import com.example.data.printer.EscPosPrinterHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("POS Cafe", appName)
    }

    @Test
    fun `test esc pos thermal plain text receipt generation`() {
        val settings = CafeSettings(
            cafeName = "Metro Cafe Test",
            address = "Jl. Sudirman No. 1",
            currency = "Rp"
        )

        val tx = Transaction(
            transactionNumber = "20260824-0001",
            cashier = "Budi",
            subtotal = 22000.0,
            grandTotal = 24200.0,
            taxPercent = 10.0,
            taxAmount = 2200.0,
            paymentMethod = "CASH",
            paymentAmount = 50000.0,
            changeAmount = 25800.0
        )

        val item = TransactionItem(
            transactionId = 1L,
            productId = 1L,
            productName = "Cappuccino",
            basePrice = 22000.0,
            quantity = 1,
            subtotal = 22000.0
        )

        val txWithDetails = TransactionWithDetails(
            transaction = tx,
            items = listOf(TransactionItemWithAddons(item, emptyList()))
        )

        val receipt = EscPosPrinterHelper.buildPlainTextReceipt(settings, txWithDetails)
        assertTrue(receipt.contains("Metro Cafe Test"))
        assertTrue(receipt.contains("Cappuccino"))
        assertTrue(receipt.contains("20260824-0001"))
        assertTrue(receipt.contains("CASH"))
    }
}
