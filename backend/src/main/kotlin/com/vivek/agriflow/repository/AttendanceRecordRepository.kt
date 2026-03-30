package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.AttendanceRecordEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface AttendanceRecordRepository : JpaRepository<AttendanceRecordEntity, String> {
    fun findByEmployeeIdAndDateBetween(employeeId: String, start: LocalDate, end: LocalDate): List<AttendanceRecordEntity>
    fun findByEmployeeIdInAndDateBetween(employeeIds: List<String>, start: LocalDate, end: LocalDate): List<AttendanceRecordEntity>
    fun findByEmployeeIdAndDate(employeeId: String, date: LocalDate): AttendanceRecordEntity?
}
