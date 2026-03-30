package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.CropType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class FarmIncome(
    val id: String,
    val farmId: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val date: LocalDate,
    val cropType: CropType,
    val quantityKg: Double,
    val pricePerKgRs: Double,
    val totalAmountRs: Double,
    val buyer: String? = null,
)
