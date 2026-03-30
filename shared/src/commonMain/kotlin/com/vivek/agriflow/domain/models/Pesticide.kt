package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.PesticideType
import kotlinx.serialization.Serializable

@Serializable
data class Pesticide(
    val id: String,
    val name: String,
    val activeIngredient: String,
    val type: PesticideType,
    val applicableCrops: List<CropType>,
    val concentrationMlPerLiter: Double,
    val preHarvestIntervalDays: Int,
    val reEntryIntervalHours: Int,
    val safetyNotes: String,
)
