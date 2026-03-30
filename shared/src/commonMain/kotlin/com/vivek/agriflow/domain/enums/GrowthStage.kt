package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class GrowthStage {
    GERMINATION,
    SEEDLING,
    VEGETATIVE,
    FLOWERING,
    FRUITING,
    RIPENING,
    MATURITY,
    HARVEST_READY,
}
