package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.AttendanceService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
class AttendanceController(private val service: AttendanceService) {

    @PostMapping("/attendance/mark")
    fun markAttendance(
        @RequestBody request: MarkAttendanceRequest,
        auth: Authentication,
    ): ResponseEntity<AttendanceRecordDto> =
        ResponseEntity.ok(service.markAttendance(request, auth.principal as String))

    @PostMapping("/attendance/bulk-mark")
    fun bulkMark(
        @RequestBody request: BulkMarkAttendanceRequest,
        auth: Authentication,
    ): ResponseEntity<List<AttendanceRecordDto>> =
        ResponseEntity.ok(service.bulkMarkAttendance(request, auth.principal as String))

    @GetMapping("/attendance/farm/{farmId}/records")
    fun farmRecords(
        @PathVariable farmId: String,
        @RequestParam month: String,
    ): ResponseEntity<List<AttendanceRecordDto>> =
        ResponseEntity.ok(service.getFarmAttendanceRecords(farmId, month))

    @GetMapping("/attendance/{employeeId}")
    fun history(
        @PathVariable employeeId: String,
        @RequestParam(required = false) month: String?,
    ): ResponseEntity<List<AttendanceRecordDto>> =
        ResponseEntity.ok(service.getAttendanceHistory(employeeId, month))

    @GetMapping("/attendance/summary/{farmId}")
    fun summary(
        @PathVariable farmId: String,
        @RequestParam month: String,
    ): ResponseEntity<AttendanceSummaryDto> =
        ResponseEntity.ok(service.getAttendanceSummary(farmId, month))

    @GetMapping("/salary/calculate/{employeeId}")
    fun salary(
        @PathVariable employeeId: String,
        @RequestParam month: String,
    ): ResponseEntity<SalaryDto> =
        ResponseEntity.ok(service.calculateSalary(employeeId, month))
}
