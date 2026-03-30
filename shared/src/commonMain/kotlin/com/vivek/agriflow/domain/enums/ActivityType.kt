package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class ActivityType {
    IRRIGATION,
    FERTILIZING,
    PESTICIDE_SPRAY,
    HARVEST,
    SOWING,
    WEEDING,
    PRUNING,
    SOIL_TESTING,
    OTHER,
}
