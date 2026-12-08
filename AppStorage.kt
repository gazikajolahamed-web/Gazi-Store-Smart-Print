package com.gazistore.smartprint

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AppStorage(context: Context) {
    private val prefs = context.getSharedPreferences("gazi_store_settings", Context.MODE_PRIVATE)

    fun shopName(): String = prefs.getString("shop_name", "GAZI STORE") ?: "GAZI STORE"
    fun shopAddress(): String = prefs.getString("shop_address", "") ?: ""
    fun receiptFooter(): String = prefs.getString("receipt_footer", "ধন্যবাদ, আবার আসবেন") ?: "ধন্যবাদ, আবার আসবেন"

    fun saveShop(name: String, address: String, footer: String) {
        prefs.edit()
            .putString("shop_name", name)
            .putString("shop_address", address)
            .putString("receipt_footer", footer)
            .apply()
    }

    fun savePrinterAddress(address: String) {
        prefs.edit().putString("printer_address", address).apply()
    }

    fun printerAddress(): String? = prefs.getString("printer_address", null)

    fun savePackages(items: List<TokenPackage>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("operator", item.operator)
                put("title", item.title)
                put("price", item.price)
                put("quantity", item.quantity)
                put("validity", item.validity)
                put("footer", item.footer)
            })
        }
        prefs.edit().putString("token_packages", array.toString()).apply()
    }

    fun loadPackages(): MutableList<TokenPackage> {
        val raw = prefs.getString("token_packages", "[]") ?: "[]"
        val result = mutableListOf<TokenPackage>()
        return try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                result.add(TokenPackage(
                    id = o.optLong("id", System.currentTimeMillis() + i),
                    operator = o.optString("operator"),
                    title = o.optString("title"),
                    price = o.optString("price"),
                    quantity = o.optString("quantity"),
                    validity = o.optString("validity"),
                    footer = o.optString("footer")
                ))
            }
            result
        } catch (_: Exception) {
            result
        }
    }
}
