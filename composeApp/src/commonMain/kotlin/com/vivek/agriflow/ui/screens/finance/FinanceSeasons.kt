package com.vivek.agriflow.ui.screens.finance

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class SeasonOption(
    val key: String,
    val label: String,
)

fun currentAgricultureSeasonKey(): String {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val year = if (today.monthNumber >= 6) today.year else today.year - 1
    return year.toString()
}

fun recentSeasonOptions(count: Int = 4): List<SeasonOption> {
    val currentYear = currentAgricultureSeasonKey().toInt()
    return (0 until count).map { offset ->
        val seasonYear = currentYear - offset
        SeasonOption(
            key = seasonYear.toString(),
            label = "$seasonYear-${(seasonYear + 1).toString().takeLast(2)}",
        )
    }
}
