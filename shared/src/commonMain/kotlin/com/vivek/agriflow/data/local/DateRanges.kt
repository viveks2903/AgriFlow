package com.vivek.agriflow.data.local

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

data class IsoDateRange(
    val start: String,
    val end: String,
)

fun monthRange(month: String?): IsoDateRange {
    val normalized = month?.takeIf { it.matches(Regex("""\d{4}-\d{2}""")) } ?: currentMonthKey()
    val start = LocalDate.parse("${normalized}-01")
    val nextMonth = if (start.monthNumber == 12) {
        LocalDate(start.year + 1, 1, 1)
    } else {
        LocalDate(start.year, start.monthNumber + 1, 1)
    }
    val end = nextMonth.minus(1, DateTimeUnit.DAY)
    return IsoDateRange(start = start.toString(), end = end.toString())
}

fun trailingDaysRange(days: Int): IsoDateRange {
    val today = todayDate()
    val start = today.minus(days.toLong(), DateTimeUnit.DAY)
    return IsoDateRange(start = start.toString(), end = today.toString())
}

fun currentMonthKey(): String {
    val today = todayDate()
    return "${today.year}-${today.monthNumber.toString().padStart(2, '0')}"
}

private fun todayDate(): LocalDate =
    Clock.System.now().toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date
