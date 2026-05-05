package com.vivek.agriflow.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class FieldResponse(
    val id: String,
    val farmId: String,
    val name: String,
    val areaAcres: Double? = null,
    val soilType: String? = null,
    val gpsPolygon: String? = null,
)
