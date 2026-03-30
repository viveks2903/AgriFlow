package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.FinanceService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/finance")
class FinanceController(private val financeService: FinanceService) {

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
}
