package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.enums.CropType
import kotlinx.serialization.Serializable

@Serializable
data class MandiPriceItemResponse(
    val cropType: CropType,
    val cropLabel: String,
    val mandiName: String,
    val district: String,
    val state: String,
    val priceDate: String,
    val modalPriceRsPerKg: Double,
    val minPriceRsPerKg: Double,
    val maxPriceRsPerKg: Double,
    val arrivalTonnes: Double? = null,
    val weeklyChangePercent: Double? = null,
    val trend: String,
    val recommendedAction: String? = null,
    val alertMessage: String? = null,
)

@Serializable
data class MandiPricesResponse(
    val farmId: String,
    val locationLabel: String,
    val priceDate: String,
    val sourceLabel: String,
    val headlineAlert: String? = null,
    val prices: List<MandiPriceItemResponse> = emptyList(),
)
