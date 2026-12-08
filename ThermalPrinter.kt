package com.gazistore.smartprint

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.graphics.Bitmap
import java.io.OutputStream
import java.util.UUID
import kotlin.concurrent.thread

class ThermalPrinter {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    fun pairedDevices(adapter: BluetoothAdapter): List<BluetoothDevice> = adapter.bondedDevices?.toList() ?: emptyList()

    fun printBitmap(device: BluetoothDevice, bitmap: Bitmap, callback: (Boolean, String) -> Unit) {
        thread(name = "thermal-print") {
            var socket: BluetoothSocket? = null
            try {
                socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.connect()
                val out = socket.outputStream
                out.write(byteArrayOf(0x1B, 0x40))
                writeRaster(out, bitmap)
                out.write(byteArrayOf(0x0A, 0x0A, 0x0A))
                out.flush()
                callback(true, "প্রিন্ট সম্পন্ন হয়েছে")
            } catch (e: Exception) {
                callback(false, "প্রিন্ট করা যায়নি: ${e.localizedMessage ?: "Bluetooth সংযোগ পরীক্ষা করুন"}")
            } finally {
                try { socket?.close() } catch (_: Exception) {}
            }
        }
    }

    private fun writeRaster(out: OutputStream, source: Bitmap) {
        val bmp = if (source.width == 384) source else Bitmap.createScaledBitmap(source, 384, source.height * 384 / source.width, true)
        val widthBytes = (bmp.width + 7) / 8
        var y = 0
        while (y < bmp.height) {
            val bandHeight = minOf(128, bmp.height - y)
            val header = byteArrayOf(
                0x1D, 0x76, 0x30, 0x00,
                (widthBytes and 0xFF).toByte(), ((widthBytes shr 8) and 0xFF).toByte(),
                (bandHeight and 0xFF).toByte(), ((bandHeight shr 8) and 0xFF).toByte()
            )
            out.write(header)
            val row = ByteArray(widthBytes)
            for (rowIndex in 0 until bandHeight) {
                row.fill(0)
                for (x in 0 until bmp.width) {
                    val pixel = bmp.getPixel(x, y + rowIndex)
                    val gray = (android.graphics.Color.red(pixel) * 299 +
                            android.graphics.Color.green(pixel) * 587 +
                            android.graphics.Color.blue(pixel) * 114) / 1000
                    if (gray < 160) {
                        val index = x / 8
                        row[index] = (row[index].toInt() or (0x80 shr (x % 8))).toByte()
                    }
                }
                out.write(row)
            }
            y += bandHeight
        }
    }
}
