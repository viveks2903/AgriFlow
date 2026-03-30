package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.DiseaseDetectRequest
import com.vivek.agriflow.dto.DiseaseResultDto
import com.vivek.agriflow.service.DiseaseDetectionService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/disease")
class DiseaseController(private val service: DiseaseDetectionService) {

    @PostMapping("/detect")
    fun detect(@RequestBody request: DiseaseDetectRequest): ResponseEntity<DiseaseResultDto> =
        ResponseEntity.ok(service.detect(request.imageBase64, request.cropType, request.farmId))

    @GetMapping("/history")
    fun history(@RequestParam farmId: String): ResponseEntity<List<DiseaseResultDto>> =
        ResponseEntity.ok(service.getHistory(farmId))
}
