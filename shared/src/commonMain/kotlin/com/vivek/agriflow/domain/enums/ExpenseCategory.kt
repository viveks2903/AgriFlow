package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class ExpenseCategory {
    SEEDS,
    FERTILIZER,
    PESTICIDE,
    LABOR,
    WATER,
    EQUIPMENT,
    TRANSPORT,
    RENT,
    FUEL,
    MAINTENANCE,
    OTHER,
}
