package com.vivek.agriflow.calculator

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.GrowthStage
import com.vivek.agriflow.domain.enums.SoilType
import kotlinx.serialization.Serializable

@Serializable
data class FertilizerResult(
    val nitrogenKg: Double,
    val phosphorusKg: Double,
    val potassiumKg: Double,
    val totalCostEstimate: Double,
)

/**
 * N, P, K are kg per acre (conventional N–P₂O₅–K₂O bag basis). Costs use rough market rates:
 * ₹30/kg N, ₹40/kg P, ₹25/kg K.
 */
object FertilizerCalculator {

    private const val COST_N_PER_KG = 30.0
    private const val COST_P_PER_KG = 40.0
    private const val COST_K_PER_KG = 25.0

    private data class NpkPerAcre(val n: Double, val p: Double, val k: Double)

    fun calculate(
        cropType: CropType,
        fieldAreaAcres: Double,
        soilType: SoilType,
        growthStage: GrowthStage,
    ): FertilizerResult {
        val base = baseNpkPerAcre(cropType)
        val soilN = soilFactorN(soilType)
        val soilP = soilFactorP(soilType)
        val soilK = soilFactorK(soilType)
        val (stageN, stageP, stageK) = growthStageFactors(growthStage)

        val n = base.n * soilN * stageN * fieldAreaAcres
        val p = base.p * soilP * stageP * fieldAreaAcres
        val k = base.k * soilK * stageK * fieldAreaAcres

        val cost = n * COST_N_PER_KG + p * COST_P_PER_KG + k * COST_K_PER_KG

        return FertilizerResult(
            nitrogenKg = n,
            phosphorusKg = p,
            potassiumKg = k,
            totalCostEstimate = cost,
        )
    }

    private fun baseNpkPerAcre(crop: CropType): NpkPerAcre = when (crop) {
        CropType.RICE -> NpkPerAcre(54.0, 27.0, 27.0)
        CropType.WHEAT -> NpkPerAcre(48.0, 24.0, 24.0)
        CropType.MAIZE -> NpkPerAcre(60.0, 30.0, 30.0)
        CropType.SUGARCANE -> NpkPerAcre(100.0, 50.0, 75.0)
        CropType.COTTON -> NpkPerAcre(60.0, 30.0, 48.0)
        CropType.POTATO -> NpkPerAcre(65.0, 65.0, 95.0)
        CropType.TOMATO -> NpkPerAcre(55.0, 55.0, 55.0)
        CropType.ONION -> NpkPerAcre(40.0, 20.0, 40.0)
        CropType.CHICKPEA -> NpkPerAcre(20.0, 40.0, 20.0)
        CropType.SOYBEAN -> NpkPerAcre(15.0, 40.0, 30.0)
        else -> NpkPerAcre(50.0, 25.0, 25.0)
    }

    private fun soilFactorN(soil: SoilType): Double = when (soil) {
        SoilType.ALLUVIAL -> 0.90
        SoilType.BLACK_COTTON -> 1.00
        SoilType.RED -> 1.05
        SoilType.LATERITE -> 1.10
        SoilType.DESERT -> 1.15
        SoilType.MOUNTAIN -> 1.05
        SoilType.PEATY -> 0.85
        SoilType.SALINE -> 1.10
        SoilType.CLAY -> 0.95
        SoilType.SANDY -> 1.15
        SoilType.LOAMY -> 1.00
        SoilType.SILT -> 0.95
    }

    private fun soilFactorP(soil: SoilType): Double = when (soil) {
        SoilType.ALLUVIAL -> 1.00
        SoilType.BLACK_COTTON -> 1.00
        SoilType.RED -> 1.10
        SoilType.LATERITE -> 1.15
        SoilType.DESERT -> 1.20
        SoilType.MOUNTAIN -> 1.10
        SoilType.PEATY -> 1.05
        SoilType.SALINE -> 1.15
        SoilType.CLAY -> 0.95
        SoilType.SANDY -> 1.00
        SoilType.LOAMY -> 1.00
        SoilType.SILT -> 1.00
    }

    private fun soilFactorK(soil: SoilType): Double = when (soil) {
        SoilType.ALLUVIAL -> 1.00
        SoilType.BLACK_COTTON -> 1.10
        SoilType.RED -> 1.00
        SoilType.LATERITE -> 1.15
        SoilType.DESERT -> 1.20
        SoilType.MOUNTAIN -> 0.95
        SoilType.PEATY -> 0.90
        SoilType.SALINE -> 1.20
        SoilType.CLAY -> 0.95
        SoilType.SANDY -> 1.20
        SoilType.LOAMY -> 1.00
        SoilType.SILT -> 1.00
    }

    private fun growthStageFactors(stage: GrowthStage): Triple<Double, Double, Double> = when (stage) {
        GrowthStage.GERMINATION -> Triple(0.30, 0.30, 0.30)
        GrowthStage.SEEDLING -> Triple(0.50, 0.50, 0.50)
        GrowthStage.VEGETATIVE -> Triple(1.25, 1.00, 0.90)
        GrowthStage.FLOWERING -> Triple(0.95, 1.10, 1.10)
        GrowthStage.FRUITING -> Triple(0.85, 1.00, 1.30)
        GrowthStage.RIPENING -> Triple(0.50, 0.80, 1.00)
        GrowthStage.MATURITY -> Triple(0.40, 0.70, 0.90)
        GrowthStage.HARVEST_READY -> Triple(0.20, 0.50, 0.50)
    }
}
