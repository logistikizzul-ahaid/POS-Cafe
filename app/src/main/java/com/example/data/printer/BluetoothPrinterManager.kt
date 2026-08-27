package com.example.data.printer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isBonded: Boolean
)

sealed class PrintResult {
    data class Success(val message: String) : PrintResult()
    data class Error(val message: String) : PrintResult()
    data class Simulated(val textReceipt: String) : PrintResult()
}

class BluetoothPrinterManager(private val context: Context) {

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    }

    // Standard SPP UUID for Bluetooth Serial / Thermal Printers
    private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceInfo> {
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()

        return try {
            adapter.bondedDevices?.map { device ->
                BluetoothDeviceInfo(
                    name = device.name ?: "Unknown Device",
                    address = device.address,
                    isBonded = true
                )
            } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Send ESC/POS raw bytes to bluetooth printer
     */
    @SuppressLint("MissingPermission")
    suspend fun printBytes(macAddress: String?, data: ByteArray): PrintResult = withContext(Dispatchers.IO) {
        if (macAddress.isNullOrBlank()) {
            return@withContext PrintResult.Error("Alamat MAC printer belum diatur.")
        }

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            return@withContext PrintResult.Error("Bluetooth mati atau tidak didukung pada perangkat ini.")
        }

        var socket: BluetoothSocket? = null
        var outputStream: OutputStream? = null

        try {
            val device: BluetoothDevice = adapter.getRemoteDevice(macAddress)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            adapter.cancelDiscovery() // Cancel discovery for faster connection
            socket.connect()

            outputStream = socket.outputStream
            outputStream.write(data)
            outputStream.flush()

            // Small delay for print completion
            Thread.sleep(500)

            PrintResult.Success("Struk berhasil dicetak ke ${device.name ?: macAddress}")
        } catch (e: Exception) {
            PrintResult.Error("Gagal mencetak ke printer ($macAddress): ${e.localizedMessage ?: "Koneksi terputus"}")
        } finally {
            try {
                outputStream?.close()
                socket?.close()
            } catch (_: Exception) {}
        }
    }
}
