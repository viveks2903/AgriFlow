package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.SoilType
import kotlinx.serialization.Serializable

@Serializable
data class Field(
    val id: String,
    val farmId: String,
    val name: String,
    val areaAcres: Double,
    val soilType: SoilType,
    val gpsPolygon: String? = null,
)
