package com.vivek.agriflow.service

import com.vivek.agriflow.entity.AttendanceRecordEntity
import com.vivek.agriflow.entity.AttendanceStatus
import com.vivek.agriflow.entity.CropSeasonEntity
import com.vivek.agriflow.entity.EmployeeEntity
import com.vivek.agriflow.entity.FarmExpenseEntity
import com.vivek.agriflow.entity.FarmIncomeEntity
import com.vivek.agriflow.entity.FarmEntity
import com.vivek.agriflow.entity.FieldEntity
import com.vivek.agriflow.entity.UserEntity
import com.vivek.agriflow.repository.AttendanceRecordRepository
import com.vivek.agriflow.repository.CropSeasonRepository
import com.vivek.agriflow.repository.EmployeeRepository
import com.vivek.agriflow.repository.FarmExpenseRepository
import com.vivek.agriflow.repository.FarmIncomeRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FieldRepository
import com.vivek.agriflow.repository.UserRepository
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDFont
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.springframework.stereotype.Service
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max

@Service
class LoanReportService(
    private val farmRepo: FarmRepository,
    private val userRepo: UserRepository,
    private val fieldRepo: FieldRepository,
    private val cropSeasonRepo: CropSeasonRepository,
    private val expenseRepo: FarmExpenseRepository,
    private val incomeRepo: FarmIncomeRepository,
    private val employeeRepo: EmployeeRepository,
    private val attendanceRepo: AttendanceRecordRepository,
) {
    fun generateLoanReport(farmId: String, season: String?): LoanReportDocument {
        val farm = farmRepo.findById(farmId).orElseThrow { IllegalArgumentException("Farm not found") }
        val owner = farm.ownerId?.let { ownerId -> userRepo.findById(ownerId).orElse(null) }
        val fields = fieldRepo.findByFarmId(farmId)
        val cropSeasons = cropSeasonRepo.findByFarmId(farmId)
        val agricultureSeason = agricultureSeason(season)
        val expenses = expenseRepo.findByFarmIdAndDateBetween(farmId, agricultureSeason.startDate, agricultureSeason.endDate)
        val income = incomeRepo.findByFarmIdAndDateBetween(farmId, agricultureSeason.startDate, agricultureSeason.endDate)
        val employees = employeeRepo.findByFarmId(farmId)
        val attendanceRecords = if (employees.isEmpty()) {
            emptyList()
        } else {
            attendanceRepo.findByEmployeeIdInAndDateBetween(
                employees.map(EmployeeEntity::id),
                agricultureSeason.startDate,
                agricultureSeason.endDate,
            )
        }

        val bytes = createPdf(
            farm = farm,
            owner = owner,
            fields = fields,
            cropSeasons = cropSeasons,
            expenses = expenses,
            income = income,
            employees = employees,
            attendanceRecords = attendanceRecords,
            season = agricultureSeason,
        )

        val farmSlug = farm.name.ifBlank { "farm" }
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "farm" }
        return LoanReportDocument(
            fileName = "agriflow-loan-report-$farmSlug-${agricultureSeason.startYear}.pdf",
            bytes = bytes,
        )
    }

    private fun createPdf(
        farm: FarmEntity,
        owner: UserEntity?,
        fields: List<FieldEntity>,
        cropSeasons: List<CropSeasonEntity>,
        expenses: List<FarmExpenseEntity>,
        income: List<FarmIncomeEntity>,
        employees: List<EmployeeEntity>,
        attendanceRecords: List<AttendanceRecordEntity>,
        season: AgricultureSeason,
    ): ByteArray {
        PDDocument().use { document ->
            val writer = PdfReportWriter(document)
            val totalAreaAcres = farm.totalAcres?.takeIf { it > 0.0 }
                ?: fields.sumOf { it.areaAcres ?: 0.0 }.takeIf { it > 0.0 }
            val expenseByCategory = expenses.groupBy(FarmExpenseEntity::category)
                .mapValues { (_, values) -> values.sumOf(FarmExpenseEntity::amountRs) }
                .toList()
                .sortedByDescending { it.second }
            val totalExpenses = expenses.sumOf(FarmExpenseEntity::amountRs)
            val totalIncome = income.sumOf(FarmIncomeEntity::amountRs)
            val activeSeasonRows = cropSeasons
                .filter { intersectsSeason(it, season.startDate, season.endDate) }
                .sortedByDescending(CropSeasonEntity::sowingDate)
            val attendanceSummary = buildAttendanceSummary(employees, attendanceRecords)

            writer.title("AgriFlow Loan Readiness Report")
            writer.paragraph("Prepared from verified AgriFlow farm records to support crop-loan and Kisan Credit Card discussions.")
            writer.paragraph("Report date: ${LocalDate.now()}  |  Season window: ${season.label} (${season.startDate} to ${season.endDate})")
            writer.divider()

            writer.section("Farm Profile")
            writer.keyValue("Farm name", farm.name.ifBlank { "Not recorded" })
            writer.keyValue("Owner", owner?.name ?: "Not recorded")
            writer.keyValue("Owner phone", owner?.phone ?: "Not recorded")
            writer.keyValue(
                "Location",
                listOfNotNull(farm.district?.takeIf { it.isNotBlank() }, farm.state?.takeIf { it.isNotBlank() })
                    .joinToString(", ")
                    .ifBlank { "Not recorded" },
            )
            writer.keyValue("Total acreage", totalAreaAcres?.let { "${formatNumber(it)} acres" } ?: "Not recorded")
            writer.keyValue("Fields on record", fields.size.toString())

            writer.section("Financial Snapshot")
            writer.keyValue("Total income", rupee(totalIncome))
            writer.keyValue("Total expenses", rupee(totalExpenses))
            writer.keyValue("Net ${if (totalIncome - totalExpenses >= 0.0) "profit" else "loss"}", rupee(kotlin.math.abs(totalIncome - totalExpenses)))
            writer.keyValue("Cost per acre", totalAreaAcres?.let { rupee(totalExpenses / it) } ?: "Area not recorded")
            expenseByCategory.firstOrNull()?.let { (category, amount) ->
                writer.keyValue("Largest cost head", "${displayLabel(category)} (${rupee(amount)})")
            }

            writer.section("Expense Category Breakdown")
            if (expenseByCategory.isEmpty()) {
                writer.bullet("No expense records are available for this season.")
            } else {
                expenseByCategory.forEach { (category, amount) ->
                    val share = if (totalExpenses > 0.0) (amount / totalExpenses) * 100.0 else 0.0
                    writer.bullet("${displayLabel(category)}: ${rupee(amount)} (${formatPercent(share)} of total expenses)")
                }
            }

            writer.section("Income Records")
            if (income.isEmpty()) {
                writer.bullet("No income records are available for this season.")
            } else {
                income.sortedByDescending(FarmIncomeEntity::date)
                    .take(10)
                    .forEach { record ->
                        val cropLabel = record.cropType?.let(::displayLabel) ?: "Crop not recorded"
                        val quantity = record.quantityKg?.let { "${formatNumber(it)} kg" } ?: "Quantity not recorded"
                        val buyer = record.buyer ?: "Buyer not recorded"
                        writer.bullet("${record.date}: $cropLabel sold to $buyer for ${rupee(record.amountRs)} ($quantity)")
                    }
                if (income.size > 10) {
                    writer.bullet("Additional income rows are available in AgriFlow and can be provided on request.")
                }
            }

            writer.section("Labour & Attendance Snapshot")
            writer.keyValue("Employees on record", employees.size.toString())
            writer.keyValue("Attendance records captured", attendanceRecords.size.toString())
            writer.keyValue("Present days", attendanceSummary.presentDays.toString())
            writer.keyValue("Half days", attendanceSummary.halfDays.toString())
            writer.keyValue("Leave days", attendanceSummary.leaveDays.toString())
            writer.keyValue("Absent days", attendanceSummary.absentDays.toString())
            writer.keyValue("Estimated labour payout", rupee(attendanceSummary.estimatedWages))
            if (attendanceSummary.byEmployee.isEmpty()) {
                writer.bullet("No attendance records are available for this season.")
            } else {
                attendanceSummary.byEmployee.take(12).forEach { row ->
                    writer.bullet(
                        "${row.employeeName}: ${row.presentDays} present, ${row.halfDays} half-day, " +
                            "${row.leaveDays} leave, ${row.absentDays} absent, payout ${rupee(row.estimatedWages)}"
                    )
                }
                if (attendanceSummary.byEmployee.size > 12) {
                    writer.bullet("Additional labour rows are available in AgriFlow and can be provided on request.")
                }
            }

            writer.section("Crop Seasons")
            if (activeSeasonRows.isEmpty()) {
                writer.bullet("No crop seasons overlap with this season window.")
            } else {
                val fieldNames = fields.associateBy(FieldEntity::id, FieldEntity::name)
                activeSeasonRows.forEach { cropSeason ->
                    val fieldName = fieldNames[cropSeason.fieldId] ?: "Field not recorded"
                    val harvest = cropSeason.expectedHarvestDate?.toString() ?: "Harvest not recorded"
                    writer.bullet(
                        "$fieldName: ${displayLabel(cropSeason.cropType)} | " +
                            "Sowing ${cropSeason.sowingDate} | Harvest $harvest"
                    )
                }
            }

            writer.section("Readiness Note")
            writer.paragraph(
                "This document summarizes farmer-entered operational records from AgriFlow. " +
                    "Banks may request supporting invoices, land records, or KYC documents alongside this report."
            )

            writer.close()
            return ByteArrayOutputStream().use { output ->
                document.save(output)
                output.toByteArray()
            }
        }
    }

    private fun buildAttendanceSummary(
        employees: List<EmployeeEntity>,
        attendanceRecords: List<AttendanceRecordEntity>,
    ): AttendanceSummary {
        val recordsByEmployee = attendanceRecords.groupBy(AttendanceRecordEntity::employeeId)
        val byEmployee = employees.map { employee ->
            val records = recordsByEmployee[employee.id].orEmpty()
            val presentDays = records.count { it.status == AttendanceStatus.PRESENT }
            val halfDays = records.count { it.status == AttendanceStatus.HALF_DAY }
            val leaveDays = records.count { it.status == AttendanceStatus.LEAVE }
            val absentDays = records.count { it.status == AttendanceStatus.ABSENT }
            EmployeeAttendanceRow(
                employeeName = employee.name,
                presentDays = presentDays,
                halfDays = halfDays,
                leaveDays = leaveDays,
                absentDays = absentDays,
                estimatedWages = presentDays * employee.dailyWage + halfDays * employee.dailyWage / 2.0,
            )
        }.sortedByDescending(EmployeeAttendanceRow::estimatedWages)

        return AttendanceSummary(
            presentDays = byEmployee.sumOf(EmployeeAttendanceRow::presentDays),
            halfDays = byEmployee.sumOf(EmployeeAttendanceRow::halfDays),
            leaveDays = byEmployee.sumOf(EmployeeAttendanceRow::leaveDays),
            absentDays = byEmployee.sumOf(EmployeeAttendanceRow::absentDays),
            estimatedWages = byEmployee.sumOf(EmployeeAttendanceRow::estimatedWages),
            byEmployee = byEmployee,
        )
    }

    private fun agricultureSeason(season: String?): AgricultureSeason {
        val startYear = season
            ?.takeIf { it.matches(Regex("""\d{4}""")) }
            ?.toInt()
            ?: currentAgricultureSeasonStartYear()
        return AgricultureSeason(
            startYear = startYear,
            label = "$startYear-${(startYear + 1).toString().takeLast(2)}",
            startDate = LocalDate.of(startYear, 6, 1),
            endDate = LocalDate.of(startYear + 1, 5, 31),
        )
    }

    private fun currentAgricultureSeasonStartYear(today: LocalDate = LocalDate.now()): Int =
        if (today.monthValue >= 6) today.year else today.year - 1

    private fun intersectsSeason(
        cropSeason: CropSeasonEntity,
        seasonStart: LocalDate,
        seasonEnd: LocalDate,
    ): Boolean {
        val cropStart = cropSeason.sowingDate
        val cropEnd = cropSeason.expectedHarvestDate ?: seasonEnd
        return !cropEnd.isBefore(seasonStart) && !cropStart.isAfter(seasonEnd)
    }

    private fun rupee(value: Double): String = "Rs ${formatNumber(value)}"

    private fun formatNumber(value: Double): String =
        String.format(Locale.ENGLISH, "%,.1f", value)

    private fun formatPercent(value: Double): String =
        String.format(Locale.ENGLISH, "%.1f%%", value)

    private fun displayLabel(raw: String): String =
        raw.lowercase()
            .split('_')
            .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(Locale.ENGLISH) } }

    data class LoanReportDocument(
        val fileName: String,
        val bytes: ByteArray,
    )

    private data class AgricultureSeason(
        val startYear: Int,
        val label: String,
        val startDate: LocalDate,
        val endDate: LocalDate,
    )

    private data class AttendanceSummary(
        val presentDays: Int,
        val halfDays: Int,
        val leaveDays: Int,
        val absentDays: Int,
        val estimatedWages: Double,
        val byEmployee: List<EmployeeAttendanceRow>,
    )

    private data class EmployeeAttendanceRow(
        val employeeName: String,
        val presentDays: Int,
        val halfDays: Int,
        val leaveDays: Int,
        val absentDays: Int,
        val estimatedWages: Double,
    )
}

private class PdfReportWriter(
    private val document: PDDocument,
) {
    private val pageSize = PDRectangle.A4
    private val margin = 48f
    private val contentWidth = pageSize.width - (margin * 2)
    private val pageBottom = 52f
    private var page = PDPage(pageSize)
    private var stream: PDPageContentStream
    private var cursorY = pageSize.height - margin

    init {
        document.addPage(page)
        stream = PDPageContentStream(document, page)
    }

    fun title(text: String) {
        writeWrapped(text, PDType1Font.HELVETICA_BOLD, 18f, leading = 24f)
    }

    fun section(text: String) {
        cursorY -= 6f
        writeWrapped(text, PDType1Font.HELVETICA_BOLD, 14f, leading = 18f)
    }

    fun paragraph(text: String) {
        writeWrapped(text, PDType1Font.HELVETICA, 11f, leading = 15f)
    }

    fun keyValue(label: String, value: String) {
        writeWrapped("$label: $value", PDType1Font.HELVETICA, 11f, leading = 15f)
    }

    fun bullet(text: String) {
        writeWrapped("- $text", PDType1Font.HELVETICA, 10.5f, leading = 14f, indent = 8f)
    }

    fun divider() {
        ensureSpace(18f)
        stream.moveTo(margin, cursorY)
        stream.lineTo(pageSize.width - margin, cursorY)
        stream.stroke()
        cursorY -= 14f
    }

    fun close() {
        stream.close()
    }

    private fun writeWrapped(
        text: String,
        font: PDFont,
        fontSize: Float,
        leading: Float,
        indent: Float = 0f,
    ) {
        val paragraphs = text.split('\n')
        paragraphs.forEach { paragraph ->
            val words = paragraph.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) {
                cursorY -= leading
                return@forEach
            }
            var line = ""
            words.forEach { word ->
                val candidate = if (line.isBlank()) word else "$line $word"
                if (textWidth(candidate, font, fontSize) <= contentWidth - indent) {
                    line = candidate
                } else {
                    drawLine(line, font, fontSize, leading, indent)
                    line = word
                }
            }
            if (line.isNotBlank()) {
                drawLine(line, font, fontSize, leading, indent)
            }
        }
    }

    private fun drawLine(
        text: String,
        font: PDFont,
        fontSize: Float,
        leading: Float,
        indent: Float,
    ) {
        ensureSpace(max(leading, fontSize + 4f))
        stream.beginText()
        stream.setFont(font, fontSize)
        stream.newLineAtOffset(margin + indent, cursorY)
        stream.showText(text)
        stream.endText()
        cursorY -= leading
    }

    private fun textWidth(text: String, font: PDFont, fontSize: Float): Float =
        font.getStringWidth(text) / 1000f * fontSize

    private fun ensureSpace(requiredHeight: Float) {
        if (cursorY - requiredHeight > pageBottom) {
            return
        }
        stream.close()
        page = PDPage(pageSize)
        document.addPage(page)
        stream = PDPageContentStream(document, page)
        cursorY = pageSize.height - margin
    }
}
