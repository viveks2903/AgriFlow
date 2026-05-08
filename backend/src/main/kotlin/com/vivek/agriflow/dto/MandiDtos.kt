package com.vivek.agriflow.dto

import java.time.LocalDate

data class MandiPriceDto(
    val cropType: String,
    val cropLabel: String,
    val mandiName: String,
    val district: String,
    val state: String,
    val priceDate: LocalDate,
    val modalPriceRsPerKg: Double,
    val minPriceRsPerKg: Double,
    val maxPriceRsPerKg: Double,
    val arrivalTonnes: Double?,
    val weeklyChangePercent: Double?,
    val trend: String,
    val recommendedAction: String?,
    val alertMessage: String?,
)

data class MandiPricesResponseDto(
    val farmId: String,
    val locationLabel: String,
    val priceDate: LocalDate,
    val sourceLabel: String,
    val headlineAlert: String? = null,
    val prices: List<MandiPriceDto> = emptyList(),
)
