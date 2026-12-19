package com.example.data

import java.text.NumberFormat
import java.util.Locale

enum class FootwearCategory(val label: String) {
    LADIES("Ladies"),
    GENTS("Gents"),
    KIDS("Kids");

    companion object {
        fun fromLabel(value: String): FootwearCategory =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: LADIES
    }
}

enum class FootwearType(val label: String) {
    CHAPPAL("Chappal"),
    SHOE("Shoe"),
    HAWAI("Hawai"),
    SANDALS("Sandals");

    companion object {
        fun fromLabel(value: String): FootwearType =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: CHAPPAL
    }
}

val FOOTWEAR_SIZES: List<Int> = listOf(5, 6, 7, 8, 9, 10, 11, 12)

data class FootwearProduct(
    val id: Long = 0L,
    val category: FootwearCategory,
    val type: FootwearType,
    val articleNo: String,
    val brandName: String,
    val colour: String,
    val rate: Double,
    val photoPath: String? = null,
    val sizeStocks: Map<Int, Int> = FOOTWEAR_SIZES.associateWith { 0 },
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val totalPairs: Int
        get() = FOOTWEAR_SIZES.sumOf { sizeStocks[it] ?: 0 }

    fun stockForSize(size: Int): Int = sizeStocks[size] ?: 0

    fun withUpdatedSize(size: Int, count: Int): FootwearProduct {
        val clamped = count.coerceAtLeast(0)
        val updated = sizeStocks.toMutableMap()
        updated[size] = clamped
        return copy(sizeStocks = updated)
    }

    fun sizeStockEntries(): List<Pair<Int, Int>> =
        FOOTWEAR_SIZES.mapNotNull { size ->
            val qty = stockForSize(size)
            if (qty > 0) size to qty else null
        }

    fun sizeStockSummary(): String =
        sizeStockEntries().joinToString(" | ") { (size, qty) -> "$size/$qty" }

    fun formattedRate(): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return if (rate % 1.0 == 0.0) {
            formatter.maximumFractionDigits = 0
            "₹${formatter.format(rate.toLong())}"
        } else {
            formatter.minimumFractionDigits = 2
            formatter.maximumFractionDigits = 2
            "₹${formatter.format(rate)}"
        }
    }
}
