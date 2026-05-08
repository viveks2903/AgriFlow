package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.CropCalendarDto
import com.vivek.agriflow.service.CropCalendarService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/calendar")
class CropCalendarController(
    private val cropCalendarService: CropCalendarService,
) {
    @GetMapping("/fields/{fieldId}")
    fun getFieldCalendar(
        @RequestParam farmId: String,
        @PathVariable fieldId: String,
    ): ResponseEntity<CropCalendarDto> =
        ResponseEntity.ok(cropCalendarService.getFieldCalendar(farmId, fieldId))

    @PostMapping("/fields/{fieldId}/generate")
    fun generateFieldCalendar(
        @RequestParam farmId: String,
        @PathVariable fieldId: String,
    ): ResponseEntity<CropCalendarDto> =
        ResponseEntity.ok(cropCalendarService.generateFieldCalendar(farmId, fieldId))
}
