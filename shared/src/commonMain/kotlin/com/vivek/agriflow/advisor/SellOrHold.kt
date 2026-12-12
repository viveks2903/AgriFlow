package com.vivek.agriflow.advisor

import kotlin.math.max
import kotlin.math.min

/**
 * Sell now or hold? Compares selling today against holding stock for 1–N weeks, after
 * storage rent, weight/quality loss and the interest cost of waiting for the money.
 *
 * Price projection is deliberately conservative: the latest weekly mandi change is assumed to
 * fade by half every week (markets mean-revert), and is capped at ±25% overall. The screen shows
 * the break-even price so the farmer can judge with their own market knowledge too.
 */
data class HoldInputs(
    val quantityKg: Double,
    val priceTodayRsPerKg: Double,
    val weeklyChangePercent: Double,
    val storageRsPerQuintalPerMonth: Double = 25.0,
    val weightLossPercentPerMonth: Double = 1.0,
    val interestPercentPerYear: Double = 9.0,
    val maxWeeks: Int = 8,
)

data class HoldOption(
    val weeks: Int,
    val projectedPriceRsPerKg: Double,
    val sellableKg: Double,
    val grossRs: Double,
    val holdingCostRs: Double,
    val netRs: Double,
    /** Net gain vs. selling today, already adjusted for the cost of waiting. */
    val gainVsTodayRs: Double,
    /** Price per kg needed at that week just to match selling today. */
    val breakEvenPriceRsPerKg: Double,
)

enum class HoldVerdict { SellNow, HoldBriefly, Hold }

data class HoldAnalysis(
    val sellTodayRs: Double,
    val options: List<HoldOption>,
    val best: HoldOption?,
    val verdict: HoldVerdict,
    val summary: String,
)

object SellOrHoldAdvisor {
    private const val DECAY = 0.5
    private const val CAP = 0.25
    /** Ignore gains below 2% of today's value: not worth the price risk. */
    private const val MIN_GAIN_SHARE = 0.02

    fun projectedChange(weeklyChangePercent: Double, weeks: Int): Double {
        var total = 0.0
        var step = weeklyChangePercent / 100.0
        repeat(weeks) {
            total += step
            step *= DECAY
        }
        return max(-CAP, min(CAP, total))
    }

    fun analyse(input: HoldInputs): HoldAnalysis {
        val sellToday = input.quantityKg * input.priceTodayRsPerKg
        val options = (1..input.maxWeeks).map { w ->
            val months = w / 4.345
            val price = input.priceTodayRsPerKg * (1 + projectedChange(input.weeklyChangePercent, w))
            val sellable = input.quantityKg * (1 - input.weightLossPercentPerMonth / 100.0 * months).coerceAtLeast(0.0)
            val storage = input.quantityKg / 100.0 * input.storageRsPerQuintalPerMonth * months
            // Money received later is worth less: charge interest on today's sale value.
            val interest = sellToday * input.interestPercentPerYear / 100.0 * (w / 52.0)
            val gross = sellable * price
            val holdingCost = storage + interest
            val net = gross - storage
            HoldOption(
                weeks = w,
                projectedPriceRsPerKg = price,
                sellableKg = sellable,
                grossRs = gross,
                holdingCostRs = holdingCost,
                netRs = net,
                gainVsTodayRs = gross - holdingCost - sellToday,
                breakEvenPriceRsPerKg = if (sellable > 0) (sellToday + holdingCost) / sellable else Double.POSITIVE_INFINITY,
            )
        }
        val best = options.maxByOrNull { it.gainVsTodayRs }?.takeIf { it.gainVsTodayRs > sellToday * MIN_GAIN_SHARE }
        val verdict = when {
            best == null -> HoldVerdict.SellNow
            best.weeks <= 2 -> HoldVerdict.HoldBriefly
            else -> HoldVerdict.Hold
        }
        val summary = when (verdict) {
            HoldVerdict.SellNow -> if (input.weeklyChangePercent < 0)
                "Prices are falling and holding costs add up — selling now protects your income."
            else "Expected rise is too small to cover storage, losses and interest. Selling now is safer."
            else -> "Holding ~${best!!.weeks} week(s) may earn about ${inr(best.gainVsTodayRs)} more after all costs — " +
                "only if the price reaches at least ₹${best.breakEvenPriceRsPerKg.r1()}/kg."
        }
        return HoldAnalysis(sellToday, options, best, verdict, summary)
    }
}
