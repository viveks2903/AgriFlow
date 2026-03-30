package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.ExpenseCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class FarmExpense(
    val id: String,
    val farmId: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val date: LocalDate,
    val category: ExpenseCategory,
    val description: String,
    val amountRs: Double,
    val cropSeasonId: String? = null,
)
