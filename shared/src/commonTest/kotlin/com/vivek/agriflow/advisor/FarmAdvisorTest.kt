package com.vivek.agriflow.advisor

import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.domain.models.WeatherForecast
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FarmAdvisorTest {
    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 6, 10)
    private val now = LocalDateTime(2026, 6, 10, 9, 0)

    private fun day(offset: Int, rain: Double = 0.0, max: Double = 30.0, min: Double = 22.0, rh: Int = 60) =
        WeatherForecast(LocalDate.fromEpochDays(today.toEpochDays() + offset), min, max, rain, rh, "clear")

    private fun alarm(activity: ActivityType, at: LocalDateTime, fieldId: String = "f1", condition: String? = null) =
        FieldAlarm("a-$activity", "farm", fieldId, "Task", activity, at, weatherCondition = condition)

    @Test
    fun heatIndexMatchesNoaaReference() {
        // NOAA table: 35°C (95°F) at 50% RH ≈ 41°C (105°F).
        val hi = HeatStress.heatIndexC(35.0, 50)
        assertTrue(hi in 40.0..42.5, "was $hi")
        assertEquals(HeatRisk.Danger, HeatStress.riskFor(hi))
        assertEquals(25.0, HeatStress.heatIndexC(25.0, 90))
    }

    @Test
    fun parsesRainThresholdFromReminderCondition() {
        assertEquals(3.0, parseRainThresholdMm("skip if rain > 3mm"))
        assertEquals(12.5, parseRainThresholdMm("Rain above 12.5 mm"))
        assertNull(parseRainThresholdMm("only on sunny days"))
    }

    @Test
    fun irrigationIsSkippedWhenRainIsComing() {
        val task = ScheduledTask(alarm(ActivityType.IRRIGATION, LocalDateTime(2026, 6, 11, 6, 0)), LocalDateTime(2026, 6, 11, 6, 0))
        val advice = ReminderWeatherCheck.check(listOf(task), today, 0.0, listOf(day(1, rain = 14.0), day(2)), emptyList())
        assertEquals(AdviceKind.Irrigation, advice.single().kind)
    }

    @Test
    fun customConditionOverridesDefaultThreshold() {
        val at = LocalDateTime(2026, 6, 11, 6, 0)
        val task = ScheduledTask(alarm(ActivityType.IRRIGATION, at, condition = "skip if rain > 3mm"), at)
        val advice = ReminderWeatherCheck.check(listOf(task), today, 0.0, listOf(day(1, rain = 4.0)), emptyList())
        assertEquals(1, advice.size)
    }

    @Test
    fun sprayIsMovedToNextDryDay() {
        val at = LocalDateTime(2026, 6, 11, 7, 0)
        val task = ScheduledTask(alarm(ActivityType.PESTICIDE_SPRAY, at), at)
        val advice = ReminderWeatherCheck.check(
            listOf(task), today, 0.0,
            listOf(day(1, rain = 8.0), day(2, rain = 3.0), day(3), day(4)), emptyList(),
        ).single()
        assertTrue(advice.action!!.contains("13/6"), advice.action)
    }

    @Test
    fun harvestBeforePreHarvestIntervalIsCritical() {
        val spray = SprayRecord("s1", "f1", "North plot", "Chlorpyrifos", LocalDateTime(2026, 6, 8, 7, 0), 24, 15)
        val harvestAt = LocalDateTime(2026, 6, 14, 7, 0)
        val tasks = listOf(ScheduledTask(alarm(ActivityType.HARVEST, harvestAt), harvestAt))
        val plan = FarmPlanner.build(now, tz, null, listOf(day(4)), tasks, listOf(spray), emptySet(), null, null)
        val harvest = plan.advice.first { it.kind == AdviceKind.Harvest }
        assertEquals(AdviceLevel.Critical, harvest.level)
        assertTrue(harvest.action!!.contains("23/6"), harvest.action)
    }

    @Test
    fun sprayOnAnotherFieldDoesNotBlockHarvest() {
        val spray = SprayRecord("s1", "f2", "South plot", "X", LocalDateTime(2026, 6, 8, 7, 0), 24, 15)
        val at = LocalDateTime(2026, 6, 14, 7, 0)
        val plan = FarmPlanner.build(now, tz, null, emptyList(), listOf(ScheduledTask(alarm(ActivityType.HARVEST, at), at)),
            listOf(spray), emptySet(), null, null)
        assertTrue(plan.advice.none { it.kind == AdviceKind.Harvest })
    }

    @Test
    fun reEntryIntervalRestrictsWorkers() {
        val spray = SprayRecord("s1", null, "North plot", "X", LocalDateTime(2026, 6, 10, 6, 0), 12, 7)
        val status = spray.statusAt(now, tz)
        assertTrue(status.fieldRestricted)
        assertEquals(LocalDateTime(2026, 6, 10, 18, 0), status.reEntryAt)
        assertTrue(!spray.statusAt(LocalDateTime(2026, 6, 10, 19, 0), tz).fieldRestricted)
    }

    @Test
    fun lateBlightFlaggedOnlyForSusceptibleCrops() {
        val wet = listOf(day(1, rain = 4.0, max = 22.0, rh = 93), day(2, rain = 6.0, max = 21.0, rh = 95), day(3))
        assertTrue(DiseaseRiskModel.assess(wet, setOf(CropType.POTATO)).any { it.name == "Late blight" })
        assertTrue(DiseaseRiskModel.assess(wet, setOf(CropType.WHEAT)).none { it.name == "Late blight" })
    }

    @Test
    fun sellNowWhenPricesFalling() {
        val result = SellOrHoldAdvisor.analyse(HoldInputs(quantityKg = 2000.0, priceTodayRsPerKg = 20.0, weeklyChangePercent = -6.0))
        assertEquals(HoldVerdict.SellNow, result.verdict)
    }

    @Test
    fun holdWhenStrongRiseOutweighsCosts() {
        val result = SellOrHoldAdvisor.analyse(HoldInputs(quantityKg = 2000.0, priceTodayRsPerKg = 20.0, weeklyChangePercent = 12.0))
        assertTrue(result.verdict != HoldVerdict.SellNow)
        val best = result.best!!
        assertTrue(best.gainVsTodayRs > 0)
        assertTrue(best.breakEvenPriceRsPerKg > 20.0)
    }

    @Test
    fun perishableCropIsNotHeldForWeeks() {
        val tomato = CropStorage.profileFor(CropType.TOMATO)
        val result = SellOrHoldAdvisor.analyse(
            HoldInputs(2000.0, 18.5, 12.0, weightLossPercentPerMonth = tomato.lossPercentPerMonth, maxWeeks = tomato.maxWeeks),
        )
        assertTrue(result.options.all { it.weeks <= 1 })
        assertTrue(result.verdict != HoldVerdict.Hold)
    }

    @Test
    fun indianGroupingInAdviceText() {
        assertEquals("₹7,191", inr(7191.4))
        assertEquals("₹12,34,567", inr(1234567.0))
    }

    @Test
    fun projectionIsCapped() {
        assertEquals(0.25, SellOrHoldAdvisor.projectedChange(40.0, 8))
    }
}
