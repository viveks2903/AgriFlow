package com.vivek.agriflow.domain.models

import kotlinx.serialization.Serializable

@Serializable
data class Farm(
    val id: String,
    val name: String,
    val ownerId: String,
    val locationLat: Double,
    val locationLng: Double,
    val totalAcres: Double,
    val state: String,
    val district: String,
)
