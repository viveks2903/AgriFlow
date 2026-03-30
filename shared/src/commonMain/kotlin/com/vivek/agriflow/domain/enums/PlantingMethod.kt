package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class PlantingMethod {
    ROWS,
    GRID,
    BROADCAST,
    TRANSPLANT,
    DIBBLING,
}
