package com.vivek.agriflow.calculator

import com.vivek.agriflow.domain.enums.AttendanceStatus
import com.vivek.agriflow.domain.models.AttendanceRecord
import com.vivek.agriflow.domain.models.SalaryCalculation

object SalaryCalculator {

    fun calculate(
        employeeId: String,
        month: String,
        dailyWage: Double,
        attendanceRecords: List<AttendanceRecord>,
    ): SalaryCalculation {
        val monthKey = month.trim()
        val ym = parseYearMonth(monthKey)
        val relevant = if (ym == null) {
            emptyList()
        } else {
            val (year, monthNum) = ym
            attendanceRecords.filter { record ->
                record.employeeId == employeeId &&
                    record.date.year == year &&
                    record.date.monthNumber == monthNum
            }
        }

        var present = 0
        var half = 0
        var leave = 0
        var absent = 0
        for (record in relevant) {
            when (record.status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.HALF_DAY -> half++
                AttendanceStatus.LEAVE -> leave++
                AttendanceStatus.ABSENT -> absent++
            }
        }

        val totalDays = ym?.let { (y, m) -> daysInMonth(y, m) }
            ?: relevant.map { it.date }.distinct().size.takeIf { it > 0 }
            ?: 30

        val totalAmount = present * dailyWage + half * dailyWage / 2.0

        return SalaryCalculation(
            employeeId = employeeId,
            month = monthKey,
            totalDays = totalDays,
            presentDays = present,
            halfDays = half,
            leaveDays = leave,
            absentDays = absent,
            totalAmount = totalAmount,
            dailyWage = dailyWage,
        )
    }

    private fun parseYearMonth(month: String): Pair<Int, Int>? {
        val parts = month.split("-")
        if (parts.size != 2) return null
        val year = parts[0].toIntOrNull() ?: return null
        val monthNum = parts[1].toIntOrNull() ?: return null
        if (monthNum !in 1..12) return null
        return year to monthNum
    }

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        2 -> if (isLeapYear(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    private fun isLeapYear(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
}
