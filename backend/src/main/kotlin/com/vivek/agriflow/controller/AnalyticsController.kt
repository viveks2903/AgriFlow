package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.FinanceAnalyticsDto
import com.vivek.agriflow.service.AnalyticsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/finance/analytics")
class AnalyticsController(
    private val analyticsService: AnalyticsService,
) {
    @GetMapping
    fun getFinanceAnalytics(
        @RequestParam farmId: String,
        @RequestParam(required = false) season: String?,
    ): ResponseEntity<FinanceAnalyticsDto> =
        ResponseEntity.ok(analyticsService.getFinanceAnalytics(farmId, season))
}
