package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.AttendanceService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
class EmployeeController(private val service: AttendanceService) {

    @GetMapping("/farms/{farmId}/employees")
    fun getEmployees(@PathVariable farmId: String): ResponseEntity<List<EmployeeDto>> =
        ResponseEntity.ok(service.getEmployees(farmId))

    @PostMapping("/farms/{farmId}/employees")
    fun addEmployee(
        @PathVariable farmId: String,
        @RequestBody request: CreateEmployeeRequest,
    ): ResponseEntity<EmployeeDto> =
        ResponseEntity.ok(service.addEmployee(farmId, request))

    @PutMapping("/employees/{id}")
    fun updateEmployee(
        @PathVariable id: String,
        @RequestBody request: UpdateEmployeeRequest,
    ): ResponseEntity<EmployeeDto> =
        ResponseEntity.ok(service.updateEmployee(id, request))

    @DeleteMapping("/employees/{id}")
    fun deactivateEmployee(@PathVariable id: String): ResponseEntity<Void> {
        service.deactivateEmployee(id)
        return ResponseEntity.noContent().build()
    }
}
