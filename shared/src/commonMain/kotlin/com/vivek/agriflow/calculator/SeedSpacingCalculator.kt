package com.vivek.agriflow.calculator

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.PlantingMethod
import kotlinx.serialization.Serializable
import kotlin.math.ceil

@Serializable
data class SeedSpacingResult(
    val rowSpacingCm: Double,
    val plantSpacingCm: Double,
    val totalSeedsRequired: Int,
    val seedWeightKg: Double,
    val estimatedCostRs: Double,
)

/**
 * 1 acre = 4047 m². Spacing and seed counts are indicative extension-style estimates.
 */
object SeedSpacingCalculator {

    private const val SQUARE_METERS_PER_ACRE = 4047.0

    private data class SpacingProfile(
        val rowSpacingCm: Double,
        val plantSpacingCm: Double,
        val seedsPerKg: Double,
        val priceRsPerKg: Double,
    )

    fun calculate(
        cropType: CropType,
        fieldAreaAcres: Double,
        plantingMethod: PlantingMethod,
    ): SeedSpacingResult {
        val profile = spacingProfile(cropType)
        val areaSqm = fieldAreaAcres * SQUARE_METERS_PER_ACRE
        val rowM = profile.rowSpacingCm / 100.0
        val plantM = profile.plantSpacingCm / 100.0
        val areaPerPlant = rowM * plantM
        val basePlants = if (areaPerPlant > 0.0) (areaSqm / areaPerPlant) else 0.0
        val methodFactor = plantingMethodFactor(plantingMethod)
        val totalSeeds = ceil(basePlants * methodFactor).toInt().coerceAtLeast(0)
        val seedWeightKg = if (profile.seedsPerKg > 0.0) totalSeeds / profile.seedsPerKg else 0.0
        val estimatedCostRs = seedWeightKg * profile.priceRsPerKg

        return SeedSpacingResult(
            rowSpacingCm = profile.rowSpacingCm,
            plantSpacingCm = profile.plantSpacingCm,
            totalSeedsRequired = totalSeeds,
            seedWeightKg = seedWeightKg,
            estimatedCostRs = estimatedCostRs,
        )
    }

    private fun spacingProfile(crop: CropType): SpacingProfile = when (crop) {
        CropType.RICE -> SpacingProfile(20.0, 15.0, 40_000.0, 42.0)
        CropType.WHEAT -> SpacingProfile(22.5, 7.5, 40_000.0, 38.0)
        CropType.MAIZE -> SpacingProfile(75.0, 25.0, 2_500.0, 180.0)
        CropType.SUGARCANE -> SpacingProfile(90.0, 30.0, 3_000.0, 28.0)
        CropType.COTTON -> SpacingProfile(90.0, 45.0, 5_000.0, 850.0)
        CropType.POTATO -> SpacingProfile(60.0, 25.0, 80.0, 22.0)
        CropType.TOMATO -> SpacingProfile(120.0, 45.0, 300_000.0, 4_200.0)
        CropType.ONION -> SpacingProfile(15.0, 10.0, 100_000.0, 420.0)
        CropType.CHICKPEA -> SpacingProfile(30.0, 10.0, 5_000.0, 95.0)
        CropType.SOYBEAN -> SpacingProfile(45.0, 7.5, 6_000.0, 72.0)
        else -> SpacingProfile(45.0, 15.0, 25_000.0, 120.0)
    }

    private fun plantingMethodFactor(method: PlantingMethod): Double = when (method) {
        PlantingMethod.ROWS -> 1.0
        PlantingMethod.GRID -> 1.0
        PlantingMethod.BROADCAST -> 1.2
        PlantingMethod.TRANSPLANT -> 1.05
        PlantingMethod.DIBBLING -> 1.1
    }
}
