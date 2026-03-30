package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.CropType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class CropSeason(
    val id: String,
    val farmId: String,
    val fieldId: String,
    val cropType: CropType,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val sowingDate: LocalDate,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val expectedHarvestDate: LocalDate?,
    val notes: String? = null,
)
