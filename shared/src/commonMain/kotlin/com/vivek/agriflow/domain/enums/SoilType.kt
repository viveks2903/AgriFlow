package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class SoilType(val displayName: String) {
    ALLUVIAL("Alluvial"),
    BLACK_COTTON("Black Cotton Soil"),
    RED("Red Soil"),
    LATERITE("Laterite"),
    DESERT("Desert"),
    MOUNTAIN("Mountain"),
    PEATY("Peaty"),
    SALINE("Saline"),
    CLAY("Clay"),
    SANDY("Sandy"),
    LOAMY("Loamy"),
    SILT("Silt"),
}
