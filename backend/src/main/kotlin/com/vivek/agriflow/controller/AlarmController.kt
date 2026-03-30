package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.AlarmDto
import com.vivek.agriflow.dto.CreateAlarmRequest
import com.vivek.agriflow.service.AlarmService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/alarms")
class AlarmController(private val service: AlarmService) {

    @GetMapping
    fun list(@RequestParam farmId: String): ResponseEntity<List<AlarmDto>> =
        ResponseEntity.ok(service.getAlarms(farmId))

    @PostMapping
    fun create(@RequestBody request: CreateAlarmRequest): ResponseEntity<AlarmDto> =
        ResponseEntity.ok(service.createAlarm(request))

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: String,
        @RequestBody request: CreateAlarmRequest,
    ): ResponseEntity<AlarmDto> =
        ResponseEntity.ok(service.updateAlarm(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: String): ResponseEntity<Void> {
        service.deleteAlarm(id)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/suggestions")
    fun suggestions(
        @RequestParam farmId: String,
        @RequestParam fieldId: String,
    ): ResponseEntity<List<AlarmDto>> =
        ResponseEntity.ok(service.getAiSuggestions(farmId, fieldId))
}
