package com.vivek.agriflow.service

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.entity.AttendanceRecordEntity
import com.vivek.agriflow.entity.AttendanceStatus
import com.vivek.agriflow.entity.EmployeeEntity
import com.vivek.agriflow.repository.AttendanceRecordRepository
import com.vivek.agriflow.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.UUID

@Service
class AttendanceService(
    private val employeeRepo: EmployeeRepository,
    private val attendanceRepo: AttendanceRecordRepository,
) {
    fun getEmployees(farmId: String): List<EmployeeDto> =
        employeeRepo.findByFarmIdAndIsActiveTrue(farmId).map { it.toDto() }

    fun getAllEmployees(farmId: String): List<EmployeeDto> =
        employeeRepo.findByFarmId(farmId).map { it.toDto() }

    @Transactional
    fun addEmployee(farmId: String, request: CreateEmployeeRequest): EmployeeDto {
        val entity = EmployeeEntity(
            id = UUID.randomUUID().toString(),
            farmId = farmId,
            name = request.name,
            phone = request.phone,
            role = request.role,
            dailyWage = request.dailyWage,
            joinDate = request.joinDate,
        )
        return employeeRepo.save(entity).toDto()
    }

    @Transactional
    fun updateEmployee(id: String, request: UpdateEmployeeRequest): EmployeeDto {
        val entity = employeeRepo.findById(id).orElseThrow { IllegalArgumentException("Employee not found") }
        request.name?.let { entity.name = it }
        request.phone?.let { entity.phone = it }
        request.role?.let { entity.role = it }
        request.dailyWage?.let { entity.dailyWage = it }
        request.isActive?.let { entity.isActive = it }
        return employeeRepo.save(entity).toDto()
    }

    @Transactional
    fun deactivateEmployee(id: String) {
        val entity = employeeRepo.findById(id).orElseThrow { IllegalArgumentException("Employee not found") }
        entity.isActive = false
        employeeRepo.save(entity)
    }

    @Transactional
    fun markAttendance(request: MarkAttendanceRequest, markedBy: String): AttendanceRecordDto {
        val existing = attendanceRepo.findByEmployeeIdAndDate(request.employeeId, request.date)
        if (existing != null) {
            return attendanceRepo.save(
                existing.copy(
                    status = request.status,
                    markedBy = markedBy,
                    notes = request.notes,
                    syncedAt = LocalDateTime.now(),
                )
            ).toDto()
        }
        val entity = AttendanceRecordEntity(
            id = UUID.randomUUID().toString(),
            employeeId = request.employeeId,
            date = request.date,
            status = request.status,
            markedBy = markedBy,
            notes = request.notes,
            syncedAt = LocalDateTime.now(),
        )
        return attendanceRepo.save(entity).toDto()
    }

    @Transactional
    fun bulkMarkAttendance(request: BulkMarkAttendanceRequest, markedBy: String): List<AttendanceRecordDto> =
        request.records.map { rec ->
            markAttendance(
                MarkAttendanceRequest(rec.employeeId, request.date, rec.status, rec.notes),
                markedBy,
            )
        }

    fun getAttendanceHistory(employeeId: String, month: String?): List<AttendanceRecordDto> {
        val (start, end) = monthRange(month)
        return attendanceRepo.findByEmployeeIdAndDateBetween(employeeId, start, end).map { it.toDto() }
    }

    fun getFarmAttendanceRecords(farmId: String, month: String): List<AttendanceRecordDto> {
        val employeeIds = employeeRepo.findByFarmId(farmId).map { it.id }
        if (employeeIds.isEmpty()) {
            return emptyList()
        }
        val (start, end) = monthRange(month)
        return attendanceRepo.findByEmployeeIdInAndDateBetween(employeeIds, start, end)
            .map { it.toDto() }
    }

    fun getAttendanceSummary(farmId: String, month: String): AttendanceSummaryDto {
        val employees = employeeRepo.findByFarmIdAndIsActiveTrue(farmId)
        val (start, end) = monthRange(month)
        val employeeIds = employees.map { it.id }
        val records = attendanceRepo.findByEmployeeIdInAndDateBetween(employeeIds, start, end)
        val byEmployee = records.groupBy { it.employeeId }

        val summaries = employees.map { emp ->
            val empRecords = byEmployee[emp.id] ?: emptyList()
            val present = empRecords.count { it.status == AttendanceStatus.PRESENT }
            val absent = empRecords.count { it.status == AttendanceStatus.ABSENT }
            val half = empRecords.count { it.status == AttendanceStatus.HALF_DAY }
            val leave = empRecords.count { it.status == AttendanceStatus.LEAVE }
            EmployeeAttendanceSummary(
                employeeId = emp.id,
                employeeName = emp.name,
                presentDays = present,
                absentDays = absent,
                halfDays = half,
                leaveDays = leave,
                totalAmount = present * emp.dailyWage + half * emp.dailyWage / 2.0,
            )
        }

        return AttendanceSummaryDto(farmId = farmId, month = month, employees = summaries)
    }

    fun calculateSalary(employeeId: String, month: String): SalaryDto {
        val emp = employeeRepo.findById(employeeId).orElseThrow { IllegalArgumentException("Employee not found") }
        val (start, end) = monthRange(month)
        val records = attendanceRepo.findByEmployeeIdAndDateBetween(employeeId, start, end)
        val present = records.count { it.status == AttendanceStatus.PRESENT }
        val absent = records.count { it.status == AttendanceStatus.ABSENT }
        val half = records.count { it.status == AttendanceStatus.HALF_DAY }
        val leave = records.count { it.status == AttendanceStatus.LEAVE }
        val ym = YearMonth.parse(month)
        val totalDays = ym.lengthOfMonth()
        val totalAmount = present * emp.dailyWage + half * emp.dailyWage / 2.0

        return SalaryDto(
            employeeId = emp.id, employeeName = emp.name, month = month,
            totalDays = totalDays, presentDays = present, halfDays = half,
            leaveDays = leave, absentDays = absent,
            dailyWage = emp.dailyWage, totalAmount = totalAmount,
        )
    }

    private fun monthRange(month: String?): Pair<LocalDate, LocalDate> {
        val ym = if (month != null) YearMonth.parse(month) else YearMonth.now()
        return ym.atDay(1) to ym.atEndOfMonth()
    }
}
