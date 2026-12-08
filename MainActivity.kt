package com.gazistore.smartprint

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var storage: AppStorage
    private val printer = ThermalPrinter()
    private var selectedDevice: BluetoothDevice? = null
    private var packages = mutableListOf<TokenPackage>()
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private val rows = mutableListOf<BillRow>()
    private var currentTab = "home"

    private data class BillRow(val name: EditText, val qty: EditText, val price: EditText)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = AppStorage(this)
        packages = storage.loadPackages()
        showHome()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun base(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(20))
            setBackgroundColor(0xFFF6F8F7.toInt())
        }
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        val heading = TextView(this).apply {
            text = title
            textSize = 24f
            setTextColor(0xFF087A3C.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(14))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(heading)
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF555555.toInt())
            setPadding(0, dp(6), 0, dp(6))
        }
        root.addView(status)
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("হোম" to "home", "Text Print" to "text", "Billing" to "billing", "Token" to "token", "সেটিংস" to "settings").forEach { (label, tab) ->
            val b = Button(this).apply {
                text = label
                textSize = 11f
                setOnClickListener { when (tab) {
                    "home" -> showHome()
                    "text" -> showText()
                    "billing" -> showBilling()
                    "token" -> showToken()
                    "settings" -> showSettings()
                } }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        root.addView(nav)
        addDivider()
    }

    private fun addDivider() {
        val v = View(this).apply { setBackgroundColor(0xFFDDDDDD.toInt()) }
        root.addView(v, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun label(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(0xFF202020.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(12), 0, dp(5))
        })
    }

    private fun field(hint: String, value: String = "", multiline: Boolean = false): EditText {
        val e = EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 16f
            setPadding(dp(10), dp(8), dp(10), dp(8))
            if (multiline) {
                minLines = 4
                gravity = Gravity.TOP
            }
        }
        root.addView(e, LinearLayout.LayoutParams(-1, if (multiline) dp(120) else dp(52)).apply { bottomMargin = dp(6) })
        return e
    }

    private fun button(text: String, action: () -> Unit) {
        root.addView(Button(this).apply {
            this.text = text
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(5); bottomMargin = dp(5) })
    }

    private fun showHome() {
        currentTab = "home"
        base("GAZI STORE SMART PRINT")
        label("আপনার প্রিন্টিং অ্যাপ")
        button("Text Print — যেকোনো লেখা") { showText() }
        button("Receipt Print — ক্যাশ মেমো") { showBilling() }
        button("Quick Billing — দ্রুত বিল") { showBilling() }
        button("Token Print — মিনিট / MB PIN") { showToken() }
        button("Printer Settings") { showSettings() }
        label("ব্যবহার নির্দেশনা")
        root.addView(TextView(this).apply {
            text = "প্রথমে Settings থেকে Bluetooth প্রিন্টার নির্বাচন করুন। প্রিন্টারের সঙ্গে ফোন Pair করা থাকতে হবে।"
            textSize = 14f
            setTextColor(0xFF555555.toInt())
        })
    }

    private fun showText() {
        currentTab = "text"
        base("TEXT PRINT")
        label("যেকোনো লেখা লিখুন বা Paste করুন")
        val text = field("এখানে বাংলা / English লেখা লিখুন...", multiline = true)
        button("প্রিন্ট করুন") {
            if (text.text.isBlank()) message("প্রিন্ট করার লেখা লিখুন")
            else printBitmap(ReceiptRenderer.text(storage.shopName(), text.text.toString()))
        }
    }

    private fun showBilling() {
        currentTab = "billing"
        rows.clear()
        base("QUICK BILLING / RECEIPT")
        label("কাস্টমারের নাম")
        val customer = field("কাস্টমারের নাম (ঐচ্ছিক)")
        label("পণ্যের তালিকা — নাম, পরিমাণ, একক দাম")
        val table = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(table)
        label("ডিসকাউন্ট (টাকা)")
        val discount = field("0", "0")
        val total = TextView(this).apply { textSize = 20f; setTextColor(0xFF087A3C.toInt()); typeface = android.graphics.Typeface.DEFAULT_BOLD }
        root.addView(total)
        fun calculate(): Double = rows.sumOf {
            val q = it.qty.text.toString().toDoubleOrNull() ?: 0.0
            val p = it.price.text.toString().toDoubleOrNull() ?: 0.0
            q * p
        }
        fun updateTotal() {
            val subtotal = calculate()
            val disc = discount.text.toString().toDoubleOrNull() ?: 0.0
            total.text = "সর্বমোট: ৳${String.format(Locale.US, "%.2f", (subtotal - disc).coerceAtLeast(0.0))}"
        }
        val watcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { updateTotal() }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }
        fun addRow() {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val name = EditText(this).apply { hint = "পণ্য"; textSize = 13f; setSingleLine() }
            val qty = EditText(this).apply { hint = "পরি."; setText("1"); textSize = 13f; setSingleLine(); inputType = 2 }
            val price = EditText(this).apply { hint = "দাম"; setText("0"); textSize = 13f; inputType = 2; setSingleLine() }
            line.addView(name, LinearLayout.LayoutParams(0, dp(52), 1.5f))
            line.addView(qty, LinearLayout.LayoutParams(0, dp(52), 0.7f))
            line.addView(price, LinearLayout.LayoutParams(0, dp(52), 0.9f))
            table.addView(line)
            rows.add(BillRow(name, qty, price))
            name.addTextChangedListener(watcher)
            qty.addTextChangedListener(watcher)
            price.addTextChangedListener(watcher)
            updateTotal()
        }
        repeat(3) { addRow() }
        button("+ পণ্য যোগ করুন") { addRow() }
        discount.addTextChangedListener(watcher)
        updateTotal()
        button("রিসিপ্ট প্রিন্ট করুন") {
            val billLines = rows.map { BillLine(it.name.text.toString(), it.qty.text.toString(), it.price.text.toString()) }
            if (billLines.none { it.name.isNotBlank() }) message("কমপক্ষে একটি পণ্যের নাম লিখুন")
            else {
                val disc = discount.text.toString().toDoubleOrNull() ?: 0.0
                val bmp = ReceiptRenderer.bill(storage.shopName(), storage.shopAddress(), storage.receiptFooter(), billLines, disc)
                printBitmap(bmp)
            }
        }
    }

    private fun showToken() {
        currentTab = "token"
        base("TOKEN / MINUTE CARD")
        label("নতুন প্যাকেজ সংরক্ষণ")
        val operator = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("গ্রামীণফোন", "বাংলালিংক", "রবি", "এয়ারটেল"))
        }
        root.addView(operator, LinearLayout.LayoutParams(-1, dp(50)))
        val title = field("প্যাকেজের নাম / ধরন (যেমন ২০ মিনিট)")
        val price = field("মূল্য (যেমন ২০)", "20")
        val quantity = field("পরিমাণ (যেমন ২০ মিনিট / ১ জিবি)")
        val validity = field("মেয়াদ (যেমন ৭ দিন)")
        val footer = field("নির্দেশনা / নিচের লেখা", "এই কোডটি দিয়ে রিচার্জ করুন")
        button("প্যাকেজ সেভ করুন") {
            if (title.text.isBlank() || price.text.isBlank() || quantity.text.isBlank()) {
                message("প্যাকেজের নাম, মূল্য ও পরিমাণ লিখুন")
            } else {
                packages.add(TokenPackage(System.currentTimeMillis(), operator.selectedItem.toString(),
                    title.text.toString(), price.text.toString(), quantity.text.toString(),
                    validity.text.toString(), footer.text.toString()))
                storage.savePackages(packages)
                message("প্যাকেজ সংরক্ষণ হয়েছে")
                showToken()
            }
        }
        label("সংরক্ষিত প্যাকেজ — নির্বাচন করে PIN দিন")
        if (packages.isEmpty()) {
            root.addView(TextView(this).apply { text = "এখনো কোনো প্যাকেজ সেভ করা হয়নি।"; textSize = 14f })
        } else {
            packages.toList().forEach { item ->
                button("${item.operator} | ৳${item.price} | ${item.quantity}") {
                    showTokenPin(item)
                }
            }
        }
    }

    private fun showTokenPin(item: TokenPackage) {
        base("TOKEN PRINT")
        label("${item.operator} — ${item.title}")
        root.addView(TextView(this).apply {
            text = "মূল্য: ৳${item.price}     পরিমাণ: ${item.quantity}\nমেয়াদ: ${item.validity}"
            textSize = 16f
        })
        label("শুধু PIN / CODE পেস্ট করুন")
        val pin = field("PIN / CODE")
        button("TOKEN প্রিন্ট করুন") {
            if (pin.text.isBlank()) message("PIN কোড লিখুন")
            else printBitmap(ReceiptRenderer.token(storage.shopName(), item.operator, item.title,
                "৳${item.price}", item.quantity, item.validity, pin.text.toString(), item.footer))
        }
        button("প্যাকেজ তালিকায় ফিরুন") { showToken() }
    }

    private fun showSettings() {
        currentTab = "settings"
        base("SETTINGS / PRINTER")
        label("দোকানের নাম")
        val shop = field("দোকানের নাম", storage.shopName())
        label("দোকানের ঠিকানা")
        val address = field("ঠিকানা", storage.shopAddress())
        label("রিসিপ্টের নিচের বাণী")
        val footer = field("বাণী", storage.receiptFooter())
        button("দোকানের তথ্য সেভ করুন") {
            storage.saveShop(shop.text.toString(), address.text.toString(), footer.text.toString())
            message("সেটিংস সেভ হয়েছে")
        }
        label("Bluetooth প্রিন্টার")
        button("Pair করা প্রিন্টার খুঁজুন") { loadPairedPrinters() }
        val saved = storage.printerAddress()
        if (saved != null) {
            root.addView(TextView(this).apply {
                text = "সেভ করা প্রিন্টার: $saved"
                textSize = 13f
            })
        }
        button("Test Print") {
            printBitmap(ReceiptRenderer.text(storage.shopName(), "প্রিন্টার পরীক্ষা সফল হলে এই লেখা দেখা যাবে।\nবাংলা প্রিন্ট পরীক্ষা"))
        }
    }

    private fun loadPairedPrinters() {
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter
        if (adapter == null) { message("এই ফোনে Bluetooth নেই"); return }
        if (Build.VERSION.SDK_INT >= 31 && ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 200)
            return
        }
        try {
            val devices = printer.pairedDevices(adapter)
            if (devices.isEmpty()) { message("আগে ফোনের Bluetooth Settings থেকে প্রিন্টার Pair করুন"); return }
            val names = devices.map { "${it.name ?: "Unknown"} — ${it.address}" }
            AlertDialogBuilder.show(this, "Paired Printers", names) { index ->
                selectedDevice = devices[index]
                storage.savePrinterAddress(devices[index].address)
                message("প্রিন্টার নির্বাচন হয়েছে")
            }
        } catch (e: SecurityException) {
            message("Bluetooth অনুমতি দিন")
        }
    }

    private fun printBitmap(bitmap: Bitmap) {
        val device = getSelectedDevice()
        if (device == null) {
            message("Settings থেকে আগে Pair করা প্রিন্টার নির্বাচন করুন")
            return
        }
        status.text = "প্রিন্ট হচ্ছে..."
        printer.printBitmap(device, bitmap) { ok, msg ->
            runOnUiThread { status.text = msg; Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }
        }
    }

    private fun getSelectedDevice(): BluetoothDevice? {
        if (selectedDevice != null) return selectedDevice
        val address = storage.printerAddress() ?: return null
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter ?: return null
        if (Build.VERSION.SDK_INT >= 31 && ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 200)
            return null
        }
        return try { adapter.getRemoteDevice(address).also { selectedDevice = it } } catch (_: Exception) { null }
    }

    private fun message(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 200 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadPairedPrinters()
        } else if (requestCode == 200) {
            message("Bluetooth অনুমতি ছাড়া প্রিন্টার ব্যবহার করা যাবে না")
        }
    }
}

private object AlertDialogBuilder {
    fun show(activity: Activity, title: String, items: List<String>, onSelect: (Int) -> Unit) {
        android.app.AlertDialog.Builder(activity)
            .setTitle(title)
            .setItems(items.toTypedArray()) { _, which -> onSelect(which) }
            .setNegativeButton("বন্ধ", null)
            .show()
    }
}
