package com.vivek.agriflow.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.vivek.agriflow.dto.MandiPriceDto
import com.vivek.agriflow.dto.MandiPricesResponseDto
import com.vivek.agriflow.entity.FarmEntity
import com.vivek.agriflow.entity.MandiPriceEntity
import com.vivek.agriflow.repository.CropSeasonRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.MandiPriceRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import org.springframework.web.util.UriComponentsBuilder
import java.time.LocalDate
import kotlin.math.round
import kotlin.math.sin

@Service
class MandiPriceService(
    private val mandiPriceRepo: MandiPriceRepository,
    private val farmRepo: FarmRepository,
    private val cropSeasonRepo: CropSeasonRepository,
    private val restTemplate: RestTemplate,
    private val objectMapper: ObjectMapper,
    @param:Value("\${agriflow.mandi.data-gov-api-key:}")
    private val dataGovApiKey: String,
    @param:Value("\${agriflow.mandi.data-gov-resource-id:}")
    private val dataGovResourceId: String,
    @param:Value("\${agriflow.mandi.data-gov-base-url:https://api.data.gov.in/resource}")
    private val dataGovBaseUrl: String,
) {
    private val log = LoggerFactory.getLogger(MandiPriceService::class.java)

    fun getPricesForFarm(farmId: String): MandiPricesResponseDto {
        val farm = farmRepo.findById(farmId).orElseThrow { IllegalArgumentException("Farm not found") }
        val priceDate = LocalDate.now()
        val state = normalizedState(farm)
        val district = normalizedDistrict(farm, state)
        val cropTypes = relevantCropsFor(farm.id, state)

        ensurePriceHistory(state, district, cropTypes, priceDate)

        val history = loadHistory(state, district, cropTypes, priceDate.minusDays(7), priceDate)
        val todaySnapshots = history.filter { it.priceDate == priceDate }
        val priceCards = todaySnapshots
            .map { snapshot -> snapshot.toDto(history) }
            .sortedWith(
                compareByDescending<MandiPriceDto> { it.weeklyChangePercent ?: Double.NEGATIVE_INFINITY }
                    .thenByDescending { it.modalPriceRsPerKg },
            )

        return MandiPricesResponseDto(
            farmId = farm.id,
            locationLabel = "$district, $state",
            priceDate = priceDate,
            sourceLabel = sourceLabelFor(todaySnapshots),
            headlineAlert = buildHeadlineAlert(priceCards),
            prices = priceCards,
        )
    }

    @Scheduled(cron = "\${agriflow.mandi.refresh-cron:0 15 6 * * *}")
    fun refreshDailyPrices() {
        val today = LocalDate.now()
        farmRepo.findAll().forEach { farm ->
            runCatching {
                val state = normalizedState(farm)
                val district = normalizedDistrict(farm, state)
                val cropTypes = relevantCropsFor(farm.id, state)
                ensurePriceHistory(state, district, cropTypes, today)
            }.onFailure { error ->
                log.warn("Failed to refresh mandi prices for farm {}: {}", farm.id, error.message)
            }
        }
    }

    private fun ensurePriceHistory(
        state: String,
        district: String,
        cropTypes: List<String>,
        referenceDate: LocalDate,
    ) {
        for (offset in 0L..7L) {
            val date = referenceDate.minusDays(offset)
            val existingForDate = loadPricesForDate(state, district, cropTypes, date)
            val coveredCrops = existingForDate.mapTo(mutableSetOf()) { it.cropType }
            if (coveredCrops.containsAll(cropTypes)) {
                continue
            }

            val governmentSnapshot = if (date == referenceDate) {
                fetchGovernmentSnapshot(state, district, cropTypes, date)
            } else {
                emptyList()
            }
            val governmentCropTypes = governmentSnapshot.mapTo(mutableSetOf()) { it.cropType }
            val fallbackSnapshot = generateFallbackSnapshot(
                state = state,
                district = district,
                cropTypes = cropTypes.filterNot { it in governmentCropTypes },
                priceDate = date,
            )

            (governmentSnapshot + fallbackSnapshot).forEach(::upsert)
        }
    }

    private fun loadPricesForDate(
        state: String,
        district: String,
        cropTypes: List<String>,
        priceDate: LocalDate,
    ): List<MandiPriceEntity> =
        loadHistory(state, district, cropTypes, priceDate, priceDate)

    private fun loadHistory(
        state: String,
        district: String,
        cropTypes: List<String>,
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<MandiPriceEntity> {
        val districtHistory = mandiPriceRepo.findByStateIgnoreCaseAndDistrictIgnoreCaseAndCropTypeInAndPriceDateBetween(
            state = state,
            district = district,
            cropTypes = cropTypes,
            startDate = startDate,
            endDate = endDate,
        )
        return if (districtHistory.isNotEmpty()) {
            districtHistory
        } else {
            mandiPriceRepo.findByStateIgnoreCaseAndCropTypeInAndPriceDateBetween(
                state = state,
                cropTypes = cropTypes,
                startDate = startDate,
                endDate = endDate,
            )
        }
    }

    private fun fetchGovernmentSnapshot(
        state: String,
        district: String,
        cropTypes: List<String>,
        priceDate: LocalDate,
    ): List<MandiPriceEntity> {
        if (dataGovApiKey.isBlank() || dataGovResourceId.isBlank()) {
            return emptyList()
        }

        return cropTypes.flatMap { cropType ->
            runCatching {
                val url = UriComponentsBuilder.fromUriString("$dataGovBaseUrl/$dataGovResourceId")
                    .queryParam("api-key", dataGovApiKey)
                    .queryParam("format", "json")
                    .queryParam("limit", 10)
                    .queryParam("filters[state]", state)
                    .queryParam("filters[district]", district)
                    .queryParam("filters[commodity]", cropLabel(cropType))
                    .build(true)
                    .toUriString()

                val rawResponse = restTemplate.getForObject(url, String::class.java)
                    ?: return@runCatching emptyList()
                val root = objectMapper.readTree(rawResponse)
                root.path("records")
                    .mapNotNull { record ->
                        parseGovernmentRecord(
                            node = record,
                            fallbackState = state,
                            fallbackDistrict = district,
                            cropType = cropType,
                            priceDate = priceDate,
                        )
                    }
                    .take(2)
            }.getOrElse { error ->
                log.warn(
                    "Mandi API fetch failed for crop {} in {}, {}: {}",
                    cropType,
                    district,
                    state,
                    error.message,
                )
                emptyList()
            }
        }
    }

    private fun parseGovernmentRecord(
        node: JsonNode,
        fallbackState: String,
        fallbackDistrict: String,
        cropType: String,
        priceDate: LocalDate,
    ): MandiPriceEntity? {
        val modal = node.path("modal_price").asText("").toNumberOrNull() ?: return null
        val marketName = node.path("market").asText("").ifBlank { "$fallbackDistrict APMC" }
        val min = node.path("min_price").asText("").toNumberOrNull() ?: modal * 0.95
        val max = node.path("max_price").asText("").toNumberOrNull() ?: modal * 1.05
        val arrivals = node.path("arrivals").asText("").toNumberOrNull()
            ?: node.path("arrival_quantity").asText("").toNumberOrNull()

        return MandiPriceEntity(
            state = node.path("state").asText(fallbackState).ifBlank { fallbackState },
            district = node.path("district").asText(fallbackDistrict).ifBlank { fallbackDistrict },
            mandiName = marketName,
            cropType = cropType,
            variety = node.path("variety").asText("").ifBlank { null },
            priceDate = priceDate,
            minPriceRsPerQuintal = min,
            maxPriceRsPerQuintal = max,
            modalPriceRsPerQuintal = modal,
            arrivalQuantityTonnes = arrivals,
            source = SOURCE_GOVERNMENT,
        )
    }

    private fun generateFallbackSnapshot(
        state: String,
        district: String,
        cropTypes: List<String>,
        priceDate: LocalDate,
    ): List<MandiPriceEntity> {
        if (cropTypes.isEmpty()) {
            return emptyList()
        }

        val markets = nearbyMandis(state, district)
        return cropTypes.flatMap { cropType ->
            markets.mapIndexed { index, mandiName ->
                val modalPriceRsPerKg = syntheticPricePerKg(
                    state = state,
                    district = district,
                    mandiName = mandiName,
                    cropType = cropType,
                    priceDate = priceDate,
                    marketIndex = index,
                )
                val minPriceRsPerKg = (modalPriceRsPerKg * 0.94).roundToTwoDecimals()
                val maxPriceRsPerKg = (modalPriceRsPerKg * 1.07).roundToTwoDecimals()
                val arrivalTonnes = syntheticArrivalTonnes(
                    state = state,
                    district = district,
                    cropType = cropType,
                    priceDate = priceDate,
                )

                MandiPriceEntity(
                    state = state,
                    district = district,
                    mandiName = mandiName,
                    cropType = cropType,
                    variety = cropVariety(cropType, index),
                    priceDate = priceDate,
                    minPriceRsPerQuintal = (minPriceRsPerKg * 100.0).roundToTwoDecimals(),
                    maxPriceRsPerQuintal = (maxPriceRsPerKg * 100.0).roundToTwoDecimals(),
                    modalPriceRsPerQuintal = (modalPriceRsPerKg * 100.0).roundToTwoDecimals(),
                    arrivalQuantityTonnes = arrivalTonnes,
                    source = SOURCE_SIMULATED,
                )
            }
        }
    }

    private fun syntheticPricePerKg(
        state: String,
        district: String,
        mandiName: String,
        cropType: String,
        priceDate: LocalDate,
        marketIndex: Int,
    ): Double {
        val basePrice = basePricePerKg(cropType)
        val regionalFactor = 0.96 + normalizedHash("$state|$district") * 0.10
        val marketFactor = 1.0 + marketIndex * 0.04
        val seasonalFactor = 1.0 + sin((priceDate.toEpochDay() + positiveHash(cropType)) / 5.5) * 0.12
        val eventSeed = (positiveHash("$cropType|$district|${priceDate.toEpochDay()}") % 21).toInt()
        val eventFactor = when {
            eventSeed == 0 -> 1.24
            eventSeed in 1..2 -> 0.87
            else -> 1.0
        }
        val noiseFactor = 0.95 + normalizedHash("$mandiName|$cropType|$priceDate") * 0.14

        return (basePrice * regionalFactor * marketFactor * seasonalFactor * eventFactor * noiseFactor)
            .coerceAtLeast(2.0)
            .roundToTwoDecimals()
    }

    private fun syntheticArrivalTonnes(
        state: String,
        district: String,
        cropType: String,
        priceDate: LocalDate,
    ): Double {
        val baseArrival = 14.0 + normalizedHash("$state|$district|$cropType") * 56.0
        val dayFactor = 0.85 + normalizedHash("$cropType|${priceDate.toEpochDay()}") * 0.35
        return (baseArrival * dayFactor).roundToOneDecimal()
    }

    private fun upsert(record: MandiPriceEntity) {
        val existing = mandiPriceRepo.findByStateIgnoreCaseAndDistrictIgnoreCaseAndMandiNameIgnoreCaseAndCropTypeAndPriceDate(
            state = record.state,
            district = record.district,
            mandiName = record.mandiName,
            cropType = record.cropType,
            priceDate = record.priceDate,
        )

        val entity = if (existing == null) {
            record
        } else {
            record.copy(id = existing.id, createdAt = existing.createdAt)
        }

        mandiPriceRepo.save(entity)
    }

    private fun relevantCropsFor(farmId: String, state: String): List<String> {
        val cropsFromSeasons = cropSeasonRepo.findByFarmId(farmId)
            .sortedByDescending { it.sowingDate }
            .map { it.cropType }
            .distinct()
            .take(4)

        return if (cropsFromSeasons.isNotEmpty()) {
            cropsFromSeasons
        } else {
            defaultCropsForState(state)
        }
    }

    private fun normalizedState(farm: FarmEntity): String =
        farm.state?.takeIf { it.isNotBlank() } ?: "Maharashtra"

    private fun normalizedDistrict(farm: FarmEntity, state: String): String =
        farm.district?.takeIf { it.isNotBlank() } ?: state

    private fun defaultCropsForState(state: String): List<String> =
        when (state.trim().uppercase()) {
            "MAHARASHTRA" -> listOf("ONION", "TOMATO", "COTTON")
            "PUNJAB", "HARYANA" -> listOf("WHEAT", "POTATO", "MUSTARD")
            "KARNATAKA" -> listOf("TOMATO", "ONION", "MAIZE")
            "UTTAR PRADESH" -> listOf("WHEAT", "POTATO", "ONION")
            "MADHYA PRADESH" -> listOf("SOYBEAN", "WHEAT", "CHICKPEA")
            else -> listOf("WHEAT", "RICE", "TOMATO")
        }

    private fun nearbyMandis(state: String, district: String): List<String> {
        val stateHub = when (state.trim().uppercase()) {
            "MAHARASHTRA" -> "Pune APMC"
            "KARNATAKA" -> "Bengaluru APMC"
            "PUNJAB" -> "Ludhiana Grain Market"
            "HARYANA" -> "Karnal Grain Market"
            "UTTAR PRADESH" -> "Lucknow Mandi Parishad"
            "MADHYA PRADESH" -> "Indore Chhawani Mandi"
            else -> "$state Central Market"
        }

        return listOf(
            "$district APMC",
            "$district Wholesale Market",
            stateHub,
        ).distinct().take(2)
    }

    private fun MandiPriceEntity.toDto(history: List<MandiPriceEntity>): MandiPriceDto {
        val previousWeek = history
            .filter {
                it.cropType == cropType &&
                    it.mandiName.equals(mandiName, ignoreCase = true) &&
                    it.priceDate < priceDate
            }
            .maxByOrNull { it.priceDate }

        val weeklyChangePercent = previousWeek
            ?.takeIf { it.modalPriceRsPerQuintal > 0.0 }
            ?.let { previous ->
                (((modalPriceRsPerQuintal - previous.modalPriceRsPerQuintal) / previous.modalPriceRsPerQuintal) * 100.0)
                    .roundToOneDecimal()
            }

        val trend = when {
            weeklyChangePercent == null -> "STEADY"
            weeklyChangePercent >= 20.0 -> "SPIKE"
            weeklyChangePercent <= -15.0 -> "DROP"
            weeklyChangePercent >= 5.0 -> "UP"
            weeklyChangePercent <= -5.0 -> "DOWN"
            else -> "STEADY"
        }

        return MandiPriceDto(
            cropType = cropType,
            cropLabel = cropLabel(cropType),
            mandiName = mandiName,
            district = district,
            state = state,
            priceDate = priceDate,
            modalPriceRsPerKg = (modalPriceRsPerQuintal / 100.0).roundToTwoDecimals(),
            minPriceRsPerKg = ((minPriceRsPerQuintal ?: modalPriceRsPerQuintal) / 100.0).roundToTwoDecimals(),
            maxPriceRsPerKg = ((maxPriceRsPerQuintal ?: modalPriceRsPerQuintal) / 100.0).roundToTwoDecimals(),
            arrivalTonnes = arrivalQuantityTonnes?.roundToOneDecimal(),
            weeklyChangePercent = weeklyChangePercent,
            trend = trend,
            recommendedAction = recommendedAction(trend),
            alertMessage = alertMessage(trend, cropType, mandiName, modalPriceRsPerQuintal / 100.0, weeklyChangePercent),
        )
    }

    private fun buildHeadlineAlert(prices: List<MandiPriceDto>): String? =
        prices.maxByOrNull { it.weeklyChangePercent ?: Double.NEGATIVE_INFINITY }?.alertMessage
            ?: prices.maxByOrNull { it.modalPriceRsPerKg }?.let { topPrice ->
                "Highest tracked mandi today: ${topPrice.cropLabel} at ${formatRs(topPrice.modalPriceRsPerKg)}/kg in ${topPrice.mandiName}."
            }

    private fun sourceLabelFor(todaySnapshots: List<MandiPriceEntity>): String =
        when {
            todaySnapshots.isEmpty() -> "Indicative regional mandi prices"
            todaySnapshots.all { it.source == SOURCE_GOVERNMENT } -> "Government mandi feed"
            todaySnapshots.any { it.source == SOURCE_GOVERNMENT } -> "Government mandi feed with regional fallback"
            else -> "Indicative regional mandi prices"
        }

    private fun cropVariety(cropType: String, marketIndex: Int): String? =
        when (cropType) {
            "WHEAT" -> if (marketIndex == 0) "Sharbati" else "FAQ"
            "RICE" -> if (marketIndex == 0) "Sona Masuri" else "Common"
            "ONION" -> if (marketIndex == 0) "Nashik Red" else "Local"
            "TOMATO" -> if (marketIndex == 0) "Hybrid" else "Local"
            "POTATO" -> if (marketIndex == 0) "Jyoti" else "Local"
            "COTTON" -> "Medium Staple"
            else -> null
        }

    private fun cropLabel(cropType: String): String =
        when (cropType) {
            "RICE" -> "Rice"
            "WHEAT" -> "Wheat"
            "MAIZE" -> "Maize"
            "BAJRA" -> "Bajra"
            "JOWAR" -> "Jowar"
            "SUGARCANE" -> "Sugarcane"
            "COTTON" -> "Cotton"
            "GROUNDNUT" -> "Groundnut"
            "MUSTARD" -> "Mustard"
            "SOYBEAN" -> "Soybean"
            "CHILLI" -> "Chilli"
            "GARLIC" -> "Garlic"
            "ONION" -> "Onion"
            "POTATO" -> "Potato"
            "TOMATO" -> "Tomato"
            "BRINJAL" -> "Brinjal"
            "OKRA" -> "Okra"
            "CAULIFLOWER" -> "Cauliflower"
            "CABBAGE" -> "Cabbage"
            "PEA" -> "Pea"
            "LENTIL" -> "Lentil"
            "CHICKPEA" -> "Chickpea"
            "PIGEON_PEA" -> "Pigeon Pea"
            "GREEN_GRAM" -> "Green Gram"
            "BLACK_GRAM" -> "Black Gram"
            "MANGO" -> "Mango"
            "BANANA" -> "Banana"
            else -> cropType.replace('_', ' ').lowercase().replaceFirstChar { it.titlecase() }
        }

    private fun basePricePerKg(cropType: String): Double =
        when (cropType) {
            "WHEAT" -> 27.0
            "RICE" -> 31.0
            "MAIZE" -> 22.0
            "BAJRA" -> 24.0
            "SUGARCANE" -> 4.2
            "COTTON" -> 67.0
            "SOYBEAN" -> 46.0
            "MUSTARD" -> 58.0
            "GROUNDNUT" -> 65.0
            "ONION" -> 25.0
            "POTATO" -> 20.0
            "TOMATO" -> 28.0
            "CHILLI" -> 92.0
            "CHICKPEA" -> 64.0
            "PIGEON_PEA" -> 88.0
            "GREEN_GRAM" -> 94.0
            "BLACK_GRAM" -> 86.0
            else -> 30.0
        }

    private fun recommendedAction(trend: String): String =
        when (trend) {
            "SPIKE" -> "Strong selling day if the produce is market-ready."
            "UP" -> "Prices are improving. Compare 1-2 nearby mandis before selling."
            "DROP" -> "Prices are softer than last week. Hold if storage is available."
            "DOWN" -> "Markets are weak today. Recheck tomorrow morning."
            else -> "Steady market. Sell based on logistics and crop readiness."
        }

    private fun alertMessage(
        trend: String,
        cropType: String,
        mandiName: String,
        modalPriceRsPerKg: Double,
        weeklyChangePercent: Double?,
    ): String? =
        when {
            trend == "SPIKE" && weeklyChangePercent != null ->
                "${cropLabel(cropType)} is at ${formatRs(modalPriceRsPerKg)}/kg in $mandiName today - ${weeklyChangePercent.roundToOneDecimal()}% above last week."
            else -> null
        }

    private fun String.toNumberOrNull(): Double? =
        trim()
            .replace(",", "")
            .takeIf { it.isNotBlank() }
            ?.toDoubleOrNull()

    private fun Double.roundToOneDecimal(): Double =
        round(this * 10.0) / 10.0

    private fun Double.roundToTwoDecimals(): Double =
        round(this * 100.0) / 100.0

    private fun formatRs(value: Double): String =
        "Rs ${value.roundToTwoDecimals()}"

    private fun normalizedHash(key: String): Double =
        positiveHash(key).toDouble() / Int.MAX_VALUE.toDouble()

    private fun positiveHash(key: String): Long =
        key.hashCode().toLong().and(0x7fffffffL)

    companion object {
        private const val SOURCE_GOVERNMENT = "DATA_GOV"
        private const val SOURCE_SIMULATED = "SIMULATED"
    }
}
