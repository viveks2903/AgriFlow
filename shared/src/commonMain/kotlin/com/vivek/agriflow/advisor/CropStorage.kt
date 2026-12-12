package com.vivek.agriflow.advisor

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.CropType.*

/**
 * How long a crop can realistically be held in ordinary farm storage (no cold store), and the
 * typical weight/quality loss per month. Rough agronomic defaults; the farmer can override the
 * loss rate on screen.
 */
data class StorageProfile(val maxWeeks: Int, val lossPercentPerMonth: Double, val note: String)

object CropStorage {
    private val perishable = setOf(
        TOMATO, BRINJAL, OKRA, CAULIFLOWER, CABBAGE, PEA, BANANA, PAPAYA, GUAVA, GRAPE, MANGO, WATERMELON, CORIANDER,
    )
    private val semiPerishable = setOf(ONION, POTATO, GARLIC, GINGER, ORANGE, POMEGRANATE, APPLE, CHILLI)

    fun profileFor(crop: CropType): StorageProfile = when (crop) {
        in perishable -> StorageProfile(1, 20.0, "${crop.displayName} spoils fast; without cold storage, sell within days.")
        in semiPerishable -> StorageProfile(8, 4.0, "${crop.displayName} stores for weeks if kept dry and ventilated.")
        else -> StorageProfile(8, 1.0, "${crop.displayName} stores well when kept dry and pest-free.")
    }
}

/** ₹ with Indian digit grouping for advice text (12,34,567). */
internal fun inr(amount: Double): String {
    val n = kotlin.math.round(amount).toLong()
    val digits = kotlin.math.abs(n).toString()
    val grouped = if (digits.length <= 3) digits
    else digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + digits.takeLast(3)
    return (if (n < 0) "-₹" else "₹") + grouped
}
