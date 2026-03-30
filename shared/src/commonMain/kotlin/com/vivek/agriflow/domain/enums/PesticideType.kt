package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class PesticideType {
    INSECTICIDE,
    FUNGICIDE,
    HERBICIDE,
    NEMATICIDE,
    RODENTICIDE,
    BACTERICIDE,
    MITICIDE,
    MOLLUSCICIDE,
    BIO_PESTICIDE,
}
