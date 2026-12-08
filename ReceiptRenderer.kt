package com.gazistore.smartprint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.Color
import android.graphics.Rect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object ReceiptRenderer {
    private const val WIDTH = 384

    private fun paint(size: Float, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = size
        typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private fun lineHeight(p: Paint): Int = (p.fontMetrics.descent - p.fontMetrics.ascent + 8).toInt()

    private fun drawCentered(canvas: Canvas, text: String, y: Int, p: Paint) {
        val x = (WIDTH - p.measureText(text)) / 2f
        canvas.drawText(text, max(4f, x), y.toFloat(), p)
    }

    private fun wrap(text: String, p: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (p.measureText(candidate) <= maxWidth || current.isEmpty()) current = candidate
            else {
                lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    fun token(
        shopName: String, operator: String, title: String, price: String,
        quantity: String, validity: String, pin: String, footer: String
    ): Bitmap {
        val pNormal = paint(23f)
        val pBold = paint(27f, true)
        val pBig = paint(42f, true)
        val lines = mutableListOf<Pair<String, Paint>>()
        lines.add(shopName to pBig)
        lines.add("TOKEN RECEIPT" to pNormal)
        lines.add("------------------------------" to pNormal)
        lines.add(operator to pBold)
        lines.add("$price  |  $quantity" to pBig)
        if (validity.isNotBlank()) lines.add("মেয়াদ: $validity" to pNormal)
        lines.add("------------------------------" to pNormal)
        lines.add("PIN / CODE" to pBold)
        lines.add(pin to pBig)
        lines.add("------------------------------" to pNormal)
        lines.add(footer to pNormal)
        var height = 24
        lines.forEach { height += lineHeight(it.second) + 8 }
        val bitmap = Bitmap.createBitmap(WIDTH, height + 20, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var y = 12
        lines.forEach { (text, p) ->
            y += lineHeight(p)
            drawCentered(canvas, text, y, p)
            y += 8
        }
        return bitmap
    }

    fun text(shopName: String, body: String): Bitmap {
        val p = paint(25f)
        val title = paint(29f, true)
        val wrapped = wrap(body, p, WIDTH - 28f)
        val height = 30 + lineHeight(title) + wrapped.size * (lineHeight(p) + 5) + 25
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var y = 20 + lineHeight(title)
        drawCentered(canvas, shopName, y, title)
        y += 12
        wrapped.forEach { line ->
            y += lineHeight(p)
            canvas.drawText(line, 14f, y.toFloat(), p)
            y += 5
        }
        return bitmap
    }

    fun bill(shopName: String, address: String, footer: String, lines: List<BillLine>, discount: Double): Bitmap {
        val small = paint(19f)
        val normal = paint(22f)
        val bold = paint(25f, true)
        val big = paint(30f, true)
        val validLines = lines.filter { it.name.isNotBlank() }
        val height = 380 + validLines.size * 48
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var y = 35
        drawCentered(canvas, shopName, y, big); y += 36
        if (address.isNotBlank()) {
            wrap(address, small, WIDTH - 24f).forEach {
                drawCentered(canvas, it, y, small); y += 25
            }
        }
        drawCentered(canvas, "ক্যাশ মেমো", y, bold); y += 34
        val date = SimpleDateFormat("dd-MM-yyyy  HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText(date, 12f, y.toFloat(), small); y += 28
        canvas.drawText("পণ্য", 12f, y.toFloat(), bold)
        canvas.drawText("পরি.", 190f, y.toFloat(), bold)
        canvas.drawText("দাম", 255f, y.toFloat(), bold)
        canvas.drawText("মোট", 320f, y.toFloat(), bold); y += 25
        canvas.drawLine(8f, y.toFloat(), WIDTH - 8f, y.toFloat(), Paint().apply { color = Color.BLACK; strokeWidth = 2f }); y += 24
        validLines.forEach { item ->
            canvas.drawText(item.name.take(12), 12f, y.toFloat(), normal)
            canvas.drawText(item.quantity, 190f, y.toFloat(), small)
            canvas.drawText(item.unitPrice, 255f, y.toFloat(), small)
            canvas.drawText(String.format(Locale.US, "%.0f", item.total()), 320f, y.toFloat(), small)
            y += 38
        }
        canvas.drawLine(8f, y.toFloat(), WIDTH - 8f, y.toFloat(), Paint().apply { color = Color.BLACK; strokeWidth = 2f }); y += 32
        val subtotal = validLines.sumOf { it.total() }
        canvas.drawText("মোট: ৳${"%.2f".format(Locale.US, subtotal)}", 115f, y.toFloat(), bold); y += 34
        canvas.drawText("ছাড়: ৳${"%.2f".format(Locale.US, discount)}", 115f, y.toFloat(), normal); y += 38
        canvas.drawText("সর্বমোট: ৳${"%.2f".format(Locale.US, (subtotal - discount).coerceAtLeast(0.0))}", 70f, y.toFloat(), big); y += 48
        drawCentered(canvas, footer, y, normal)
        return Bitmap.createBitmap(bitmap, 0, 0, WIDTH, (y + 35).coerceAtMost(height))
    }
}
