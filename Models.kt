package com.gazistore.smartprint

data class TokenPackage(
    val id: Long,
    val operator: String,
    val title: String,
    val price: String,
    val quantity: String,
    val validity: String,
    val footer: String
)

data class BillLine(
    var name: String = "",
    var quantity: String = "1",
    var unitPrice: String = "0"
) {
    fun total(): Double {
        val q = quantity.toDoubleOrNull() ?: 0.0
        val p = unitPrice.toDoubleOrNull() ?: 0.0
        return q * p
    }
}
