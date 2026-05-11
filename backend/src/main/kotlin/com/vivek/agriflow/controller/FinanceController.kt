package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.FinanceService
import com.vivek.agriflow.service.LoanReportService
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/finance")
class FinanceController(
    private val financeService: FinanceService,
    private val loanReportService: LoanReportService,
) {

    @GetMapping("/expenses")
    fun getExpenses(
        @RequestParam farmId: String,
        @RequestParam(required = false) month: String?,
    ): ResponseEntity<List<ExpenseDto>> =
        ResponseEntity.ok(financeService.getExpenses(farmId, month))

    @PostMapping("/expenses")
    fun addExpense(
        @RequestParam farmId: String,
        @RequestBody request: CreateExpenseRequest,
    ): ResponseEntity<ExpenseDto> =
        ResponseEntity.ok(financeService.addExpense(farmId, request))

    @DeleteMapping("/expenses/{id}")
    fun deleteExpense(@PathVariable id: String): ResponseEntity<Void> {
        financeService.deleteExpense(id)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/income")
    fun getIncome(
        @RequestParam farmId: String,
        @RequestParam(required = false) month: String?,
    ): ResponseEntity<List<IncomeDto>> =
        ResponseEntity.ok(financeService.getIncome(farmId, month))

    @PostMapping("/income")
    fun addIncome(
        @RequestParam farmId: String,
        @RequestBody request: CreateIncomeRequest,
    ): ResponseEntity<IncomeDto> =
        ResponseEntity.ok(financeService.addIncome(farmId, request))

    @DeleteMapping("/income/{id}")
    fun deleteIncome(@PathVariable id: String): ResponseEntity<Void> {
        financeService.deleteIncome(id)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/summary")
    fun summary(
        @RequestParam farmId: String,
        @RequestParam(required = false) month: String?,
    ): ResponseEntity<FinanceSummaryDto> =
        ResponseEntity.ok(financeService.getSummary(farmId, month))

    @GetMapping("/loan-report", produces = [MediaType.APPLICATION_PDF_VALUE])
    fun loanReport(
        @RequestParam farmId: String,
        @RequestParam(required = false) season: String?,
    ): ResponseEntity<ByteArray> {
        val report = loanReportService.generateLoanReport(farmId, season)
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .contentLength(report.bytes.size.toLong())
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(report.fileName).build().toString(),
            )
            .body(report.bytes)
    }
}
