package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.AttendanceRecord
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.domain.models.SalaryCalculation
import com.vivek.agriflow.network.dto.AttendanceSummaryResponse
import com.vivek.agriflow.network.dto.BulkMarkAttendanceRequest
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import kotlinx.coroutines.flow.Flow

interface AttendanceRepository {
    fun observeEmployees(farmId: String): Flow<List<Employee>>
    fun observeAttendanceSummary(farmId: String, month: String): Flow<AttendanceSummaryResponse>
    fun observeAttendanceHistory(employeeId: String, month: String?): Flow<List<AttendanceRecord>>

    suspend fun refreshEmployees(farmId: String): Result<Unit>
    suspend fun refreshAttendanceMonth(farmId: String, month: String): Result<Unit>

    suspend fun getEmployees(farmId: String): Result<List<Employee>>
    suspend fun addEmployee(farmId: String, employee: Employee): Result<Employee>
    suspend fun updateEmployee(employee: Employee): Result<Employee>
    suspend fun deactivateEmployee(id: String): Result<Unit>
    suspend fun markAttendance(request: MarkAttendanceRequest): Result<AttendanceRecord>
    suspend fun bulkMarkAttendance(request: BulkMarkAttendanceRequest): Result<List<AttendanceRecord>>
    suspend fun getAttendanceHistory(employeeId: String, month: String?): Result<List<AttendanceRecord>>
    suspend fun getAttendanceSummary(farmId: String, month: String): Result<AttendanceSummaryResponse>
    suspend fun calculateSalary(employeeId: String, month: String): Result<SalaryCalculation>
}
