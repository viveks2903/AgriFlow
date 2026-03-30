package com.vivek.agriflow.calculator

import kotlinx.serialization.Serializable

@Serializable
data class PesticideCalcResult(
    val concentrationMlPerLiter: Double,
    val totalPesticideMl: Double,
    val totalWaterLiters: Double,
    val reEntryIntervalHours: Int,
    val preHarvestIntervalDays: Int,
    val safetyNotes: String,
)

object PesticideCalculator {

    private const val DEFAULT_SAFETY_NOTES =
        "Wear PPE (gloves, mask, goggles), avoid drift to non-target areas, " +
            "keep livestock and children away during application, and follow label directions."

    fun calculate(
        concentrationMlPerLiter: Double,
        fieldAreaAcres: Double,
        waterVolumePerAcre: Double = 200.0,
        reEntryIntervalHours: Int = 24,
        preHarvestIntervalDays: Int = 14,
    ): PesticideCalcResult {
        val totalWaterLiters = fieldAreaAcres * waterVolumePerAcre
        val totalPesticideMl = totalWaterLiters * concentrationMlPerLiter
        return PesticideCalcResult(
            concentrationMlPerLiter = concentrationMlPerLiter,
            totalPesticideMl = totalPesticideMl,
            totalWaterLiters = totalWaterLiters,
            reEntryIntervalHours = reEntryIntervalHours,
            preHarvestIntervalDays = preHarvestIntervalDays,
            safetyNotes = DEFAULT_SAFETY_NOTES,
        )
    }
}
