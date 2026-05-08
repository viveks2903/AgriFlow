package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.MandiPricesResponseDto
import com.vivek.agriflow.service.MandiPriceService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/mandi")
class MandiController(
    private val mandiPriceService: MandiPriceService,
) {
    @GetMapping("/prices")
    fun getPrices(@RequestParam farmId: String): ResponseEntity<MandiPricesResponseDto> =
        ResponseEntity.ok(mandiPriceService.getPricesForFarm(farmId))
}
