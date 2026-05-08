package com.vivek.agriflow.service

import com.vivek.agriflow.dto.CropCalendarDto
import com.vivek.agriflow.dto.CropCalendarMilestoneDto
import com.vivek.agriflow.entity.CropSeasonEntity
import com.vivek.agriflow.entity.FarmEntity
import com.vivek.agriflow.entity.FieldAlarmEntity
import com.vivek.agriflow.entity.FieldEntity
import com.vivek.agriflow.repository.CropSeasonRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FieldAlarmRepository
import com.vivek.agriflow.repository.FieldRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToInt

@Service
class CropCalendarService(
    private val farmRepo: FarmRepository,
    private val fieldRepo: FieldRepository,
    private val cropSeasonRepo: CropSeasonRepository,
    private val alarmRepo: FieldAlarmRepository,
) {
    fun getFieldCalendar(farmId: String, fieldId: String): CropCalendarDto =
        buildCalendar(farmId = farmId, fieldId = fieldId, syncAiAlarms = false)

    @Transactional
    fun generateFieldCalendar(farmId: String, fieldId: String): CropCalendarDto =
        buildCalendar(farmId = farmId, fieldId = fieldId, syncAiAlarms = true)

    private fun buildCalendar(
        farmId: String,
        fieldId: String,
        syncAiAlarms: Boolean,
    ): CropCalendarDto {
        val farm = farmRepo.findById(farmId).orElseThrow { IllegalArgumentException("Farm not found") }
        val field = fieldRepo.findById(fieldId).orElseThrow { IllegalArgumentException("Field not found") }
        require(field.farmId == farmId) { "Field does not belong to farm" }

        val season = resolveActiveSeason(fieldId)
        val profile = cropProfileFor(season.cropType)
        val previousSeasons = cropSeasonRepo.findByFarmIdAndCropType(farmId, season.cropType)
            .filter { it.id != season.id }
        val basedOnYear = previousSeasons.maxOfOrNull { it.sowingDate.year } ?: season.sowingDate.year
        val seasonLengthDays = resolveSeasonLength(profile, season, previousSeasons)
        val harvestDate = season.sowingDate.plusDays(seasonLengthDays.toLong())
        val locationLabel = buildLocationLabel(farm)
        val sourceSummary = buildSourceSummary(
            profile = profile,
            farm = farm,
            field = field,
            previousSeasons = previousSeasons,
        )

        val milestones = profile.milestones.map { template ->
            val adjustedDay = adjustDayOffset(
                baseDay = template.dayOffset,
                activityType = template.activityType,
                field = field,
                farm = farm,
                seasonLengthDays = seasonLengthDays,
                defaultSeasonLength = profile.defaultSeasonLengthDays,
            ).coerceAtLeast(0)
            val scheduledDate = season.sowingDate.plusDays(adjustedDay.toLong())
            val windowStart = scheduledDate.minusDays(template.windowDays.toLong())
            val windowEnd = scheduledDate.plusDays(template.windowDays.toLong())
            CropCalendarMilestoneDto(
                title = template.title,
                activityType = template.activityType,
                scheduledDate = scheduledDate,
                dayOffset = adjustedDay,
                windowStartDate = windowStart,
                windowEndDate = windowEnd,
                status = milestoneStatus(scheduledDate),
                rationale = buildRationale(
                    template = template,
                    field = field,
                    farm = farm,
                    basedOnYear = previousSeasons.maxOfOrNull { it.sowingDate.year },
                ),
            )
        }.sortedBy { it.scheduledDate }

        val syncedAiAlarmCount = if (syncAiAlarms) {
            syncAiAlarms(
                farm = farm,
                field = field,
                season = season,
                harvestDate = harvestDate,
                basedOnYear = basedOnYear,
                milestones = milestones,
            )
        } else {
            alarmRepo.findByFieldIdAndIsAiSuggestedTrueOrderByScheduledAtAsc(fieldId)
                .count { it.scheduledAt.toLocalDate() in season.sowingDate..harvestDate }
        }

        return CropCalendarDto(
            farmId = farmId,
            fieldId = fieldId,
            fieldName = field.name,
            cropType = season.cropType,
            cropLabel = profile.label,
            soilType = field.soilType,
            locationLabel = locationLabel,
            seasonId = season.id,
            seasonLengthDays = seasonLengthDays,
            sowingDate = season.sowingDate,
            expectedHarvestDate = harvestDate,
            basedOnYear = previousSeasons.maxOfOrNull { it.sowingDate.year },
            sourceSummary = sourceSummary,
            syncedAiAlarmCount = syncedAiAlarmCount,
            milestones = milestones,
        )
    }

    private fun resolveActiveSeason(fieldId: String): CropSeasonEntity {
        val seasons = cropSeasonRepo.findByFieldId(fieldId)
            .sortedByDescending { it.sowingDate }
        if (seasons.isEmpty()) {
            throw IllegalArgumentException("No crop season found for this field")
        }
        val today = LocalDate.now()
        return seasons.firstOrNull { season ->
            season.expectedHarvestDate == null || !season.expectedHarvestDate!!.isBefore(today)
        } ?: seasons.first()
    }

    private fun resolveSeasonLength(
        profile: CropProfile,
        season: CropSeasonEntity,
        previousSeasons: List<CropSeasonEntity>,
    ): Int {
        val currentSeasonLength = season.expectedHarvestDate
            ?.let { ChronoUnit.DAYS.between(season.sowingDate, it).toInt() }
            ?.takeIf { it > 0 }
        if (currentSeasonLength != null) {
            return currentSeasonLength
        }

        val historicalLengths = previousSeasons.mapNotNull { prior ->
            prior.expectedHarvestDate
                ?.let { ChronoUnit.DAYS.between(prior.sowingDate, it).toInt() }
                ?.takeIf { it > 0 }
        }
        if (historicalLengths.isNotEmpty()) {
            return historicalLengths.average().roundToInt()
        }
        return profile.defaultSeasonLengthDays
    }

    private fun adjustDayOffset(
        baseDay: Int,
        activityType: String,
        field: FieldEntity,
        farm: FarmEntity,
        seasonLengthDays: Int,
        defaultSeasonLength: Int,
    ): Int {
        var adjusted = if (defaultSeasonLength == 0) {
            baseDay
        } else {
            ((baseDay.toDouble() / defaultSeasonLength.toDouble()) * seasonLengthDays.toDouble()).roundToInt()
        }

        adjusted += soilAdjustment(activityType, field.soilType)
        adjusted += regionAdjustment(activityType, farm.state, farm.locationLat, farm.locationLng)

        return adjusted
    }

    private fun soilAdjustment(activityType: String, soilType: String?): Int =
        when (soilType?.uppercase()) {
            "SANDY", "DESERT", "RED" -> when (activityType) {
                "IRRIGATION" -> -3
                "FERTILIZING" -> -1
                else -> 0
            }

            "BLACK_COTTON", "CLAY", "PEATY" -> when (activityType) {
                "IRRIGATION" -> 2
                "HARVEST" -> 1
                else -> 0
            }

            "ALLUVIAL", "SILT", "LOAMY" -> when (activityType) {
                "IRRIGATION" -> -1
                else -> 0
            }

            else -> 0
        }

    private fun regionAdjustment(
        activityType: String,
        state: String?,
        lat: Double?,
        lng: Double?,
    ): Int {
        if (activityType != "IRRIGATION") return 0
        var adjustment = 0
        val normalizedState = state?.trim()?.uppercase()
        if (normalizedState in dryStates) adjustment -= 2
        if (normalizedState in humidStates) adjustment += 1
        if (lat != null && lat >= 27.0) adjustment += 1
        if (lng != null && lng <= 74.0) adjustment -= 1
        return adjustment
    }

    private fun milestoneStatus(scheduledDate: LocalDate): String {
        val today = LocalDate.now()
        return when {
            scheduledDate.isBefore(today) -> "OVERDUE"
            scheduledDate.isEqual(today) -> "TODAY"
            !scheduledDate.isAfter(today.plusDays(5)) -> "DUE_SOON"
            else -> "UPCOMING"
        }
    }

    private fun buildLocationLabel(farm: FarmEntity): String =
        listOfNotNull(farm.district?.takeIf { it.isNotBlank() }, farm.state?.takeIf { it.isNotBlank() })
            .joinToString(", ")
            .ifBlank { "Farm region" }

    private fun buildSourceSummary(
        profile: CropProfile,
        farm: FarmEntity,
        field: FieldEntity,
        previousSeasons: List<CropSeasonEntity>,
    ): String {
        val historySummary = previousSeasons.maxOfOrNull { it.sowingDate.year }
            ?.let { "using $it as the latest comparable season" }
            ?: "using standard agronomy defaults"
        val soilSummary = field.soilType?.lowercase()?.replace('_', ' ') ?: "local soil assumptions"
        val regionSummary = farm.state?.takeIf { it.isNotBlank() } ?: "your region"
        return "${profile.label} milestones tuned for $soilSummary in $regionSummary, $historySummary."
    }

    private fun buildRationale(
        template: MilestoneTemplate,
        field: FieldEntity,
        farm: FarmEntity,
        basedOnYear: Int?,
    ): String {
        val soilNote = field.soilType?.lowercase()?.replace('_', ' ')?.let { "$it soil" } ?: "field soil"
        val regionNote = farm.state?.takeIf { it.isNotBlank() } ?: "regional climate"
        val historyNote = basedOnYear?.let { "Aligned with the $it season pattern." }
            ?: "Using crop defaults because no prior season history was found."
        return "${template.guidance} Adjusted for $soilNote and $regionNote. $historyNote"
    }

    private fun syncAiAlarms(
        farm: FarmEntity,
        field: FieldEntity,
        season: CropSeasonEntity,
        harvestDate: LocalDate,
        basedOnYear: Int?,
        milestones: List<CropCalendarMilestoneDto>,
    ): Int {
        val today = LocalDate.now()
        val seasonStart = season.sowingDate.atStartOfDay()
        val seasonEnd = harvestDate.plusDays(7).atTime(LocalTime.MAX)
        val existing = alarmRepo.findByFieldIdAndIsAiSuggestedTrueOrderByScheduledAtAsc(field.id)
            .filter { alarm -> alarm.scheduledAt in seasonStart..seasonEnd }
            .associateBy { aiAlarmKey(it.activityType, it.scheduledAt.toLocalDate()) }
            .toMutableMap()

        val targetMilestones = milestones.filter { !it.scheduledDate.isBefore(today) }
        val retainedKeys = mutableSetOf<String>()
        targetMilestones.forEach { milestone ->
            val scheduledAt = milestone.scheduledDate.atTime(defaultAlarmTime)
            val key = aiAlarmKey(milestone.activityType, milestone.scheduledDate)
            retainedKeys += key
            val current = existing[key]
            if (current != null) {
                current.title = milestone.title
                current.activityType = milestone.activityType
                current.scheduledAt = scheduledAt
                current.recurrenceDays = null
                current.weatherCondition = weatherGuardFor(milestone.activityType, farm.state)
                current.isAiSuggested = true
                current.basedOnYear = basedOnYear
                current.notes = milestone.rationale
                alarmRepo.save(current)
            } else {
                alarmRepo.save(
                    FieldAlarmEntity(
                        id = UUID.randomUUID().toString(),
                        farmId = farm.id,
                        fieldId = field.id,
                        title = milestone.title,
                        activityType = milestone.activityType,
                        scheduledAt = scheduledAt,
                        weatherCondition = weatherGuardFor(milestone.activityType, farm.state),
                        isAiSuggested = true,
                        basedOnYear = basedOnYear,
                        notes = milestone.rationale,
                    )
                )
            }
        }

        val stale = existing.filterKeys { it !in retainedKeys }.values
        if (stale.isNotEmpty()) {
            alarmRepo.deleteAll(stale)
        }
        return retainedKeys.size
    }

    private fun weatherGuardFor(activityType: String, state: String?): String? =
        when (activityType) {
            "IRRIGATION" -> if (state?.uppercase() in humidStates) "Skip if rain is forecast in the next 24 hours" else null
            "FERTILIZING" -> "Avoid application if heavy rain is expected"
            "HARVEST" -> "Prefer a dry harvest window"
            else -> null
        }

    private fun aiAlarmKey(activityType: String, scheduledDate: LocalDate): String =
        "$activityType|$scheduledDate"

    private fun cropProfileFor(cropType: String): CropProfile =
        cropProfiles[cropType.uppercase()] ?: genericProfile(cropType)

    private fun genericProfile(cropType: String): CropProfile =
        CropProfile(
            label = cropType.replace('_', ' ').lowercase().split(' ').joinToString(" ") { word ->
                word.replaceFirstChar { char -> char.uppercase() }
            },
            defaultSeasonLengthDays = 120,
            milestones = listOf(
                MilestoneTemplate(
                    title = "Inspect crop stand",
                    activityType = "SOWING",
                    dayOffset = 0,
                    guidance = "Confirm uniform germination and stand establishment.",
                ),
                MilestoneTemplate(
                    title = "First irrigation window",
                    activityType = "IRRIGATION",
                    dayOffset = 18,
                    guidance = "Support root establishment before the crop shows moisture stress.",
                ),
                MilestoneTemplate(
                    title = "Nutrient top dressing",
                    activityType = "FERTILIZING",
                    dayOffset = 32,
                    guidance = "Apply the next nutrient split during active vegetative growth.",
                ),
                MilestoneTemplate(
                    title = "Weeding round",
                    activityType = "WEEDING",
                    dayOffset = 28,
                    guidance = "Remove weed competition before the canopy closes.",
                ),
                MilestoneTemplate(
                    title = "Harvest planning window",
                    activityType = "HARVEST",
                    dayOffset = 120,
                    windowDays = 5,
                    guidance = "Prepare labor and transport for harvest maturity.",
                ),
            ),
        )

    private data class CropProfile(
        val label: String,
        val defaultSeasonLengthDays: Int,
        val milestones: List<MilestoneTemplate>,
    )

    private data class MilestoneTemplate(
        val title: String,
        val activityType: String,
        val dayOffset: Int,
        val windowDays: Int = 2,
        val guidance: String,
    )

    companion object {
        private val defaultAlarmTime: LocalTime = LocalTime.of(6, 30)

        private val dryStates = setOf(
            "RAJASTHAN",
            "GUJARAT",
            "HARYANA",
            "PUNJAB",
            "MADHYA PRADESH",
            "UTTAR PRADESH",
        )

        private val humidStates = setOf(
            "KERALA",
            "WEST BENGAL",
            "ASSAM",
            "ODISHA",
            "TAMIL NADU",
            "ANDHRA PRADESH",
        )

        private val cropProfiles = mapOf(
            "WHEAT" to CropProfile(
                label = "Wheat",
                defaultSeasonLengthDays = 120,
                milestones = listOf(
                    MilestoneTemplate("Establishment check", "SOWING", 0, guidance = "Confirm seed emergence and re-sow gaps early."),
                    MilestoneTemplate("Crown root initiation irrigation", "IRRIGATION", 21, guidance = "The first irrigation is critical for tillering in wheat."),
                    MilestoneTemplate("First nitrogen top dressing", "FERTILIZING", 25, guidance = "Support tiller formation with a timely nitrogen split."),
                    MilestoneTemplate("Second irrigation", "IRRIGATION", 45, guidance = "Maintain moisture through active vegetative growth."),
                    MilestoneTemplate("Weeding window", "WEEDING", 30, guidance = "Clean the field before weeds suppress tillering."),
                    MilestoneTemplate("Boot stage irrigation", "IRRIGATION", 65, guidance = "Protect reproductive development with a timely irrigation."),
                    MilestoneTemplate("Grain filling nutrition check", "FERTILIZING", 52, guidance = "Correct visible nutrient deficiency before grain fill."),
                    MilestoneTemplate("Milking stage irrigation", "IRRIGATION", 85, guidance = "Preserve grain weight during the milking stage."),
                    MilestoneTemplate("Harvest window", "HARVEST", 120, 5, guidance = "Harvest when grain is hard and the crop has dried down."),
                ),
            ),
            "RICE" to CropProfile(
                label = "Rice",
                defaultSeasonLengthDays = 135,
                milestones = listOf(
                    MilestoneTemplate("Stand establishment", "SOWING", 0, guidance = "Confirm uniform stand establishment after sowing or transplanting."),
                    MilestoneTemplate("Water level correction", "IRRIGATION", 7, guidance = "Keep standing water shallow while the crop establishes."),
                    MilestoneTemplate("First top dressing", "FERTILIZING", 20, guidance = "Feed active tillering with the next nitrogen split."),
                    MilestoneTemplate("Weeding or cono weeder pass", "WEEDING", 18, guidance = "Reduce early weed pressure before tillers spread."),
                    MilestoneTemplate("Tillering irrigation review", "IRRIGATION", 28, guidance = "Maintain water through peak tillering."),
                    MilestoneTemplate("Panicle initiation nutrition", "FERTILIZING", 45, guidance = "Support panicle initiation with the next fertilizer split."),
                    MilestoneTemplate("Panicle initiation water review", "IRRIGATION", 50, guidance = "Avoid moisture stress during panicle initiation."),
                    MilestoneTemplate("Flowering water review", "IRRIGATION", 72, guidance = "Stable moisture is critical around flowering."),
                    MilestoneTemplate("Harvest window", "HARVEST", 135, 6, guidance = "Harvest when grains have matured and field conditions are dry enough."),
                ),
            ),
            "MAIZE" to CropProfile(
                label = "Maize",
                defaultSeasonLengthDays = 110,
                milestones = listOf(
                    MilestoneTemplate("Emergence check", "SOWING", 0, guidance = "Confirm a uniform plant population."),
                    MilestoneTemplate("First irrigation", "IRRIGATION", 18, guidance = "Support vegetative growth before visible stress appears."),
                    MilestoneTemplate("Basal correction", "FERTILIZING", 20, guidance = "Apply the next nutrient split at early vegetative stage."),
                    MilestoneTemplate("Weeding window", "WEEDING", 25, guidance = "Control weeds before rapid canopy growth."),
                    MilestoneTemplate("Knee-high irrigation", "IRRIGATION", 35, guidance = "Moisture is critical at the knee-high stage."),
                    MilestoneTemplate("Knee-high top dressing", "FERTILIZING", 36, guidance = "Nitrogen at knee-high stage supports cob development."),
                    MilestoneTemplate("Pre-tasseling irrigation", "IRRIGATION", 55, guidance = "Avoid stress before tasseling and silking."),
                    MilestoneTemplate("Harvest window", "HARVEST", 110, 5, guidance = "Harvest once grain reaches the target moisture and husks dry."),
                ),
            ),
            "TOMATO" to CropProfile(
                label = "Tomato",
                defaultSeasonLengthDays = 145,
                milestones = listOf(
                    MilestoneTemplate("Transplant settling check", "SOWING", 0, guidance = "Confirm transplant establishment and gap fill quickly."),
                    MilestoneTemplate("Drip or irrigation review", "IRRIGATION", 6, guidance = "Young tomato plants need steady moisture after establishment."),
                    MilestoneTemplate("First nutrition split", "FERTILIZING", 14, guidance = "Support vegetative growth before flowering starts."),
                    MilestoneTemplate("Weeding window", "WEEDING", 20, guidance = "Keep beds clean before the canopy expands."),
                    MilestoneTemplate("Flowering irrigation review", "IRRIGATION", 28, guidance = "Avoid flower drop during early flowering."),
                    MilestoneTemplate("Fruit set nutrition", "FERTILIZING", 35, guidance = "Feed fruit set and early fruit bulking."),
                    MilestoneTemplate("Fruit development irrigation", "IRRIGATION", 48, guidance = "Keep moisture stable to reduce cracking and blossom-end rot."),
                    MilestoneTemplate("First harvest window", "HARVEST", 90, 7, guidance = "Start picking mature fruit and plan repeated harvest rounds."),
                ),
            ),
            "COTTON" to CropProfile(
                label = "Cotton",
                defaultSeasonLengthDays = 170,
                milestones = listOf(
                    MilestoneTemplate("Plant stand check", "SOWING", 0, guidance = "Correct gaps early to protect plant population."),
                    MilestoneTemplate("Square formation irrigation", "IRRIGATION", 35, guidance = "Moisture stress at squaring reduces fruiting sites."),
                    MilestoneTemplate("Vegetative nutrition split", "FERTILIZING", 30, guidance = "Support vegetative growth before square formation."),
                    MilestoneTemplate("Inter-culture and weeding", "WEEDING", 28, guidance = "Remove competition before canopy closure."),
                    MilestoneTemplate("Flowering irrigation", "IRRIGATION", 60, guidance = "Flowering is sensitive to moisture stress."),
                    MilestoneTemplate("Flowering nutrition support", "FERTILIZING", 62, guidance = "Support flowering and boll setting."),
                    MilestoneTemplate("Boll development irrigation", "IRRIGATION", 90, guidance = "Maintain moisture through boll formation."),
                    MilestoneTemplate("Harvest window", "HARVEST", 170, 8, guidance = "Plan picking rounds as bolls open and weather stays dry."),
                ),
            ),
            "SOYBEAN" to CropProfile(
                label = "Soybean",
                defaultSeasonLengthDays = 105,
                milestones = listOf(
                    MilestoneTemplate("Emergence check", "SOWING", 0, guidance = "Confirm stand and early nodulation conditions."),
                    MilestoneTemplate("Vegetative irrigation review", "IRRIGATION", 20, guidance = "Irrigate only when moisture drops; soybean dislikes waterlogging."),
                    MilestoneTemplate("Flowering nutrition review", "FERTILIZING", 28, guidance = "Correct nutrient deficiency before flowering intensifies."),
                    MilestoneTemplate("Weeding window", "WEEDING", 22, guidance = "Control weeds before canopy closure."),
                    MilestoneTemplate("Pod formation irrigation", "IRRIGATION", 45, guidance = "Moisture is important during pod formation and seed fill."),
                    MilestoneTemplate("Seed fill irrigation", "IRRIGATION", 65, guidance = "Protect seed size during grain fill."),
                    MilestoneTemplate("Harvest window", "HARVEST", 105, 5, guidance = "Harvest once pods dry and seed moisture is suitable."),
                ),
            ),
            "MUSTARD" to CropProfile(
                label = "Mustard",
                defaultSeasonLengthDays = 120,
                milestones = listOf(
                    MilestoneTemplate("Emergence check", "SOWING", 0, guidance = "Check uniform germination and re-sow gaps quickly."),
                    MilestoneTemplate("Rosette stage irrigation", "IRRIGATION", 25, guidance = "The rosette stage is the first critical irrigation point."),
                    MilestoneTemplate("Early nutrition split", "FERTILIZING", 22, guidance = "Support early canopy growth before flowering."),
                    MilestoneTemplate("Weeding window", "WEEDING", 24, guidance = "Clean the field before the canopy closes."),
                    MilestoneTemplate("Flowering irrigation", "IRRIGATION", 50, guidance = "Maintain moisture at flowering for better pod set."),
                    MilestoneTemplate("Pod filling irrigation", "IRRIGATION", 72, guidance = "Avoid moisture stress through pod filling."),
                    MilestoneTemplate("Harvest window", "HARVEST", 120, 5, guidance = "Harvest when siliqua mature and plants dry down."),
                ),
            ),
            "SUGARCANE" to CropProfile(
                label = "Sugarcane",
                defaultSeasonLengthDays = 300,
                milestones = listOf(
                    MilestoneTemplate("Germination check", "SOWING", 0, guidance = "Check sett germination and fill poor patches early."),
                    MilestoneTemplate("Tillering irrigation review", "IRRIGATION", 30, guidance = "Maintain moisture during the tillering phase."),
                    MilestoneTemplate("Early nutrition split", "FERTILIZING", 35, guidance = "Support tiller production with the next fertilizer split."),
                    MilestoneTemplate("Weeding and earthing up", "WEEDING", 50, guidance = "Control weeds before the crop shades them out."),
                    MilestoneTemplate("Grand growth irrigation", "IRRIGATION", 90, guidance = "The grand growth phase needs consistent moisture."),
                    MilestoneTemplate("Grand growth nutrition", "FERTILIZING", 95, guidance = "Support cane elongation during the high-demand phase."),
                    MilestoneTemplate("Late irrigation review", "IRRIGATION", 160, guidance = "Keep moisture steady during cane bulking."),
                    MilestoneTemplate("Harvest window", "HARVEST", 300, 10, guidance = "Prepare labor and transport before full maturity."),
                ),
            ),
        )
    }
}
