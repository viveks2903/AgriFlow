package com.vivek.agriflow.advisor

import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/**
 * "Today's Farm Plan": cross-checks data that normally lives on separate screens — the forecast,
 * the user's own reminders, the spray log, the crops they grow — and turns it into a short,
 * prioritised list of decisions with the reason behind each.
 *
 * All rules are transparent rules of thumb (no black box), so every advice can explain itself.
 * Everything here is pure and offline-capable; inputs come from the local cache when offline.
 */

enum class AdviceLevel { Critical, Warning, Info, Good }

enum class AdviceKind { Irrigation, Spray, Fertilizer, Harvest, Workers, Disease, Pests, General }

data class Advice(
    val level: AdviceLevel,
    val kind: AdviceKind,
    val title: String,
    val reason: String,
    val action: String? = null,
)

// ───────────────────────────── Heat stress ─────────────────────────────

enum class HeatRisk(val label: String) {
    Normal("Normal"),
    Caution("Caution"),
    ExtremeCaution("Extreme caution"),
    Danger("Danger"),
    ExtremeDanger("Extreme danger"),
}

data class HeatAdvice(
    val date: LocalDate,
    val heatIndexC: Double,
    val risk: HeatRisk,
    /** Recommended working windows, e.g. "6:00–11:00" and "16:00–18:30". */
    val workWindows: List<String>,
    /** Minutes of work between water/shade breaks. Null = normal routine. */
    val breakEveryMinutes: Int?,
    val note: String,
)

object HeatStress {
    /**
     * Apparent temperature using the NOAA (Rothfusz) heat-index regression.
     * Below ~27°C heat index equals air temperature for practical purposes.
     */
    fun heatIndexC(tempC: Double, humidityPct: Int): Double {
        if (tempC < 27.0) return tempC
        val t = tempC * 9 / 5 + 32
        val r = humidityPct.toDouble().coerceIn(0.0, 100.0)
        val hiF = -42.379 + 2.04901523 * t + 10.14333127 * r -
            0.22475541 * t * r - 0.00683783 * t * t - 0.05481717 * r * r +
            0.00122874 * t * t * r + 0.00085282 * t * r * r - 0.00000199 * t * t * r * r
        return (hiF - 32) * 5 / 9
    }

    fun riskFor(heatIndexC: Double): HeatRisk = when {
        heatIndexC >= 51.7 -> HeatRisk.ExtremeDanger // ≥125°F
        heatIndexC >= 39.4 -> HeatRisk.Danger // ≥103°F
        heatIndexC >= 32.2 -> HeatRisk.ExtremeCaution // ≥90°F
        heatIndexC >= 26.7 -> HeatRisk.Caution // ≥80°F
        else -> HeatRisk.Normal
    }

    fun adviceFor(date: LocalDate, maxTempC: Double, humidityPct: Int): HeatAdvice {
        val hi = heatIndexC(maxTempC, humidityPct)
        return when (val risk = riskFor(hi)) {
            HeatRisk.Normal -> HeatAdvice(date, hi, risk, listOf("Normal hours"), null, "No heat restrictions needed.")
            HeatRisk.Caution -> HeatAdvice(
                date, hi, risk, listOf("Normal hours"), 60,
                "Keep drinking water at the field; short shade break every hour.",
            )
            HeatRisk.ExtremeCaution -> HeatAdvice(
                date, hi, risk, listOf("6:00–12:00", "15:30–18:30"), 45,
                "Move heavy work (harvesting, carrying) to the morning. Water + ORS every 45 min.",
            )
            HeatRisk.Danger -> HeatAdvice(
                date, hi, risk, listOf("6:00–11:00", "16:00–18:30"), 30,
                "No field work 11:00–16:00. Watch for dizziness, cramps, confusion — signs of heat stroke.",
            )
            HeatRisk.ExtremeDanger -> HeatAdvice(
                date, hi, risk, listOf("5:30–9:30"), 20,
                "Only essential early-morning work. Keep a cool shaded place and ORS ready.",
            )
        }
    }
}

// ───────────────────────────── Disease & pest risk ─────────────────────────────

data class DiseaseRisk(
    val level: AdviceLevel,
    val name: String,
    val crops: List<CropType>,
    val reason: String,
    val prevention: String,
)

object DiseaseRiskModel {
    /**
     * Weather-driven risk windows. Each rule mirrors the conditions under which the
     * pathogen/pest is known to build up, so farmers can act preventively *before* symptoms.
     */
    fun assess(forecasts: List<WeatherForecast>, crops: Set<CropType>): List<DiseaseRisk> {
        if (forecasts.isEmpty()) return emptyList()
        val next = forecasts.take(5)
        val risks = mutableListOf<DiseaseRisk>()

        val wetHumidDays = next.count { it.humidity >= 85 && it.rainfallMm > 0.5 && it.maxTempCelsius in 18.0..32.0 }
        if (wetHumidDays >= 2) {
            risks += DiseaseRisk(
                level = if (wetHumidDays >= 3) AdviceLevel.Critical else AdviceLevel.Warning,
                name = "Fungal disease",
                crops = crops.toList(),
                reason = "$wetHumidDays of the next ${next.size} days are wet and humid (≥85% RH with rain).",
                prevention = "Improve drainage, avoid evening irrigation, scout lower leaves; apply a preventive fungicide only in a dry window.",
            )
        }

        if (CropType.RICE in crops) {
            val blastDays = next.count { it.minTempCelsius in 19.0..27.0 && it.humidity >= 90 }
            if (blastDays >= 2) {
                risks += DiseaseRisk(
                    AdviceLevel.Warning, "Rice blast", listOf(CropType.RICE),
                    "Cool nights (19–27°C) with ≥90% humidity on $blastDays days favour blast spores.",
                    "Avoid extra nitrogen top-dressing now; check leaves for diamond-shaped lesions.",
                )
            }
        }

        val blightCrops = crops.filter { it == CropType.POTATO || it == CropType.TOMATO }
        if (blightCrops.isNotEmpty()) {
            val blightDays = next.count { it.maxTempCelsius <= 25 && it.humidity >= 90 && it.rainfallMm > 0 }
            if (blightDays >= 2) {
                risks += DiseaseRisk(
                    AdviceLevel.Critical, "Late blight", blightCrops,
                    "Cool (≤25°C), very humid, rainy days ($blightDays ahead) — late blight can spread within days.",
                    "Spray a protective fungicide before the wet spell and remove infected plants promptly.",
                )
            }
        }

        val pestCrops = crops.filter { it in setOf(CropType.COTTON, CropType.CHILLI, CropType.TOMATO, CropType.BRINJAL, CropType.OKRA) }
        if (pestCrops.isNotEmpty()) {
            val hotDryDays = next.count { it.maxTempCelsius >= 35 && it.humidity <= 50 && it.rainfallMm < 0.5 }
            if (hotDryDays >= 3) {
                risks += DiseaseRisk(
                    AdviceLevel.Warning, "Sucking pests (whitefly, thrips, mites)", pestCrops,
                    "$hotDryDays hot, dry days ahead — populations multiply fast in this weather.",
                    "Put up yellow/blue sticky traps and check leaf undersides every 2 days.",
                )
            }
        }
        return risks
    }
}

// ───────────────────────────── Reminder vs. weather ─────────────────────────────

/** Parses a rain threshold from a reminder's condition text, e.g. "skip if rain > 3mm" → 3.0. */
fun parseRainThresholdMm(condition: String?): Double? {
    if (condition.isNullOrBlank()) return null
    val match = Regex("""rain\s*(?:>|>=|above|over)?\s*(\d+(?:\.\d+)?)\s*mm""", RegexOption.IGNORE_CASE).find(condition)
    return match?.groupValues?.get(1)?.toDoubleOrNull()
}

data class ScheduledTask(val alarm: FieldAlarm, val at: LocalDateTime)

object ReminderWeatherCheck {
    /** Rain that makes irrigation unnecessary, sprays wash off, or fertiliser leach away. */
    private const val IRRIGATION_SKIP_MM = 10.0
    private const val WASH_OFF_MM = 5.0

    fun check(
        tasks: List<ScheduledTask>,
        today: LocalDate,
        todayRainMm: Double,
        forecasts: List<WeatherForecast>,
        sprays: List<SprayStatus>,
    ): List<Advice> {
        val rainByDate = forecasts.associate { it.date to it.rainfallMm } + (today to todayRainMm)
        fun rainOn(d: LocalDate) = rainByDate[d] ?: 0.0
        fun dryDayAfter(d: LocalDate): LocalDate? =
            forecasts.map { it.date }.sorted().firstOrNull { it > d && rainOn(it) < 1.0 && rainOn(it.plus(1, DateTimeUnit.DAY)) < WASH_OFF_MM }

        val horizon = today.plus(5, DateTimeUnit.DAY)
        val out = mutableListOf<Advice>()
        tasks.filter { it.at.date in today..horizon }.forEach { task ->
            val day = task.at.date
            val nextDay = day.plus(1, DateTimeUnit.DAY)
            val rainWindow = rainOn(day) + rainOn(nextDay)
            val custom = parseRainThresholdMm(task.alarm.weatherCondition)
            val whenText = dayLabel(day, today)

            when (task.alarm.activity) {
                ActivityType.IRRIGATION -> {
                    val threshold = custom ?: IRRIGATION_SKIP_MM
                    if (rainWindow >= threshold) out += Advice(
                        AdviceLevel.Warning, AdviceKind.Irrigation,
                        "Skip irrigation $whenText: ${task.alarm.title}",
                        "${rainWindow.r1()} mm rain expected around then — the field will get water for free.",
                        "Postpone and save water, power/diesel and labour.",
                    )
                }
                ActivityType.PESTICIDE_SPRAY, ActivityType.FERTILIZING -> {
                    val threshold = custom ?: WASH_OFF_MM
                    if (rainWindow >= threshold) {
                        val isSpray = task.alarm.activity == ActivityType.PESTICIDE_SPRAY
                        val move = dryDayAfter(day)?.let { "Move it to ${dayLabel(it, today)} (dry)." }
                            ?: "Wait for a dry window of at least 24 h."
                        out += Advice(
                            AdviceLevel.Warning,
                            if (isSpray) AdviceKind.Spray else AdviceKind.Fertilizer,
                            "Reschedule ${if (isSpray) "spray" else "fertiliser"} $whenText: ${task.alarm.title}",
                            "${rainWindow.r1()} mm rain within 24 h would " +
                                (if (isSpray) "wash the chemical off the leaves." else "leach nutrients out of the root zone."),
                            move,
                        )
                    }
                }
                ActivityType.HARVEST -> {
                    // Pre-harvest interval guard: harvesting before PHI ends leaves illegal residue.
                    sprays.filter { day < it.safeHarvestDate && (it.record.fieldId == null || it.record.fieldId == task.alarm.fieldId) }.forEach { s ->
                        out += Advice(
                            AdviceLevel.Critical, AdviceKind.Harvest,
                            "Harvest $whenText is too early for ${s.record.fieldName}",
                            "${s.record.productName} was sprayed ${dayLabel(s.record.sprayedAt.date, today)}; its pre-harvest interval " +
                                "is ${s.record.preHarvestIntervalDays} days. Residue may exceed safe limits and buyers can reject the lot.",
                            "Earliest safe harvest: ${dayLabel(s.safeHarvestDate, today)}.",
                        )
                    }
                    if (rainOn(day) >= WASH_OFF_MM) out += Advice(
                        AdviceLevel.Info, AdviceKind.Harvest,
                        "Rain on harvest day ($whenText)",
                        "${rainOn(day).r1()} mm expected — wet produce dries slowly and fetches a lower price.",
                        "Arrange tarpaulin/drying space or shift by a day.",
                    )
                }
                else -> Unit
            }
        }
        return out
    }
}

// ───────────────────────────── Putting it together ─────────────────────────────

data class FarmPlan(
    val advice: List<Advice>,
    val heatToday: HeatAdvice?,
    val heatWeek: List<HeatAdvice>,
    val diseaseRisks: List<DiseaseRisk>,
    val sprayStatuses: List<SprayStatus>,
)

object FarmPlanner {
    fun build(
        now: LocalDateTime,
        tz: TimeZone,
        current: WeatherData?,
        forecasts: List<WeatherForecast>,
        tasks: List<ScheduledTask>,
        sprays: List<SprayRecord>,
        crops: Set<CropType>,
        canSprayNow: Boolean?,
        sprayReason: String?,
    ): FarmPlan {
        val today = now.date
        val statuses = sprays.map { it.statusAt(now, tz) }
        val activeSprays = statuses.filter { it.fieldRestricted || it.harvestBlocked }
        val advice = mutableListOf<Advice>()

        // 1. Worker safety: fields that people must not enter yet.
        statuses.filter { it.fieldRestricted }.forEach { s ->
            advice += Advice(
                AdviceLevel.Critical, AdviceKind.Workers,
                "Keep workers out of ${s.record.fieldName}",
                "${s.record.productName} was sprayed recently; re-entry is unsafe without protective gear.",
                "Safe to enter after ${s.reEntryAt.hour}:${s.reEntryAt.minute.toString().padStart(2, '0')} ${dayLabel(s.reEntryAt.date, today)}.",
            )
        }

        // 2. Reminders that clash with the weather or with the spray log.
        advice += ReminderWeatherCheck.check(tasks, today, current?.rainfallMm ?: 0.0, forecasts, activeSprays)

        // 3. Heat: today's afternoon heat index from current temp, plus the coming days.
        val heatToday = current?.let { HeatStress.adviceFor(today, it.temperatureCelsius, it.humidity) }
        val heatWeek = forecasts.take(5).map { HeatStress.adviceFor(it.date, it.maxTempCelsius, it.humidity) }
        heatToday?.takeIf { it.risk >= HeatRisk.ExtremeCaution }?.let { h ->
            advice += Advice(
                if (h.risk >= HeatRisk.Danger) AdviceLevel.Critical else AdviceLevel.Warning,
                AdviceKind.Workers,
                "Heat ${h.risk.label.lowercase()}: shift working hours",
                "Feels like ${h.heatIndexC.r1()}°C. ${h.note}",
                "Work ${h.workWindows.joinToString(" and ")}; break every ${h.breakEveryMinutes} min.",
            )
        }
        heatWeek.firstOrNull { it.risk >= HeatRisk.Danger }?.let { h ->
            advice += Advice(
                AdviceLevel.Info, AdviceKind.Workers,
                "Heatwave ahead on ${dayLabel(h.date, today)}",
                "Feels like up to ${h.heatIndexC.r1()}°C.",
                "Plan harvest/loading for early mornings and tell workers in advance.",
            )
        }

        // 4. Disease & pest windows.
        val risks = DiseaseRiskModel.assess(forecasts, crops)
        risks.forEach { r ->
            advice += Advice(r.level, if (r.name.contains("pest", true)) AdviceKind.Pests else AdviceKind.Disease,
                "${r.name} risk", r.reason, r.prevention)
        }

        // 5. Spray window, phrased as a decision.
        if (canSprayNow == true && risks.isNotEmpty()) {
            advice += Advice(
                AdviceLevel.Good, AdviceKind.Spray,
                "Good window for a preventive spray now",
                sprayReason ?: "Wind and rain are within safe limits.",
                "Spray before the humid spell sets in; log it to track harvest safety.",
            )
        }

        // 6. Irrigation hint on hot, dry days with no rain coming.
        val rain3 = forecasts.take(3).sumOf { it.rainfallMm }
        if (current != null && current.temperatureCelsius >= 34 && rain3 < 2.0) {
            advice += Advice(
                AdviceLevel.Info, AdviceKind.Irrigation,
                "Irrigate early morning or evening",
                "Hot and no meaningful rain in the next 3 days (${rain3.r1()} mm).",
                "Watering in midday heat loses much of it to evaporation.",
            )
        }

        if (advice.isEmpty()) {
            advice += Advice(
                AdviceLevel.Good, AdviceKind.General,
                "All clear for planned work",
                "No weather conflicts, heat risk or disease windows found for the next few days.",
            )
        }

        return FarmPlan(
            advice = advice.sortedBy { it.level.ordinal },
            heatToday = heatToday,
            heatWeek = heatWeek,
            diseaseRisks = risks,
            sprayStatuses = statuses.sortedByDescending { it.record.sprayedAt },
        )
    }
}

internal fun dayLabel(d: LocalDate, today: LocalDate): String = when (d) {
    today -> "today"
    today.plus(1, DateTimeUnit.DAY) -> "tomorrow"
    else -> "${d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${d.dayOfMonth}/${d.monthNumber}"
}

internal fun Double.r1(): String {
    val scaled = kotlin.math.round(this * 10).toLong()
    val sign = if (scaled < 0) "-" else ""
    val a = kotlin.math.abs(scaled)
    return if (a % 10 == 0L) "$sign${a / 10}" else "$sign${a / 10}.${a % 10}"
}
