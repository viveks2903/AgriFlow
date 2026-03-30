package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.AttendanceRecord
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.domain.models.SalaryCalculation
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.AttendanceSummaryResponse
import com.vivek.agriflow.network.dto.BulkMarkAttendanceRequest
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import com.vivek.agriflow.repository.AttendanceRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class AttendanceRepositoryImpl(
    private val client: HttpClient,
) : AttendanceRepository {

    override suspend fun getEmployees(farmId: String): Result<List<Employee>> = runCatching {
        client.get(ApiRoutes.Farms.employees(farmId)).body()
    }

    override suspend fun addEmployee(farmId: String, employee: Employee): Result<Employee> =
        runCatching {
            client.post(ApiRoutes.Farms.employees(farmId)) { setBody(employee) }.body()
        }

    override suspend fun updateEmployee(employee: Employee): Result<Employee> = runCatching {
        client.put(ApiRoutes.Employees.byId(employee.id)) { setBody(employee) }.body()
    }

    override suspend fun deactivateEmployee(id: String): Result<Unit> = runCatching {
        client.delete(ApiRoutes.Employees.byId(id))
    }

    override suspend fun markAttendance(request: MarkAttendanceRequest): Result<AttendanceRecord> =
        runCatching {
            client.post(ApiRoutes.Attendance.MARK) { setBody(request) }.body()
        }

    override suspend fun bulkMarkAttendance(request: BulkMarkAttendanceRequest): Result<List<AttendanceRecord>> =
        runCatching {
            client.post(ApiRoutes.Attendance.BULK_MARK) { setBody(request) }.body()
        }

    override suspend fun getAttendanceHistory(employeeId: String, month: String?): Result<List<AttendanceRecord>> =
        runCatching {
            client.get(ApiRoutes.Attendance.history(employeeId)) {
                month?.let { parameter("month", it) }
            }.body()
        }

    override suspend fun getAttendanceSummary(farmId: String, month: String): Result<AttendanceSummaryResponse> =
        runCatching {
            client.get(ApiRoutes.Attendance.summary(farmId)) {
                parameter("month", month)
            }.body()
        }

    override suspend fun calculateSalary(employeeId: String, month: String): Result<SalaryCalculation> =
        runCatching {
            client.get(ApiRoutes.Salary.calculate(employeeId)) {
                parameter("month", month)
            }.body()
        }
}
