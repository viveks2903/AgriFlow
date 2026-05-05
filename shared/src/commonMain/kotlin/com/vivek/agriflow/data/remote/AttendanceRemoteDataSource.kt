package com.vivek.agriflow.data.remote

import com.vivek.agriflow.domain.models.AttendanceRecord
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.domain.models.SalaryCalculation
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.AttendanceSummaryResponse
import com.vivek.agriflow.network.dto.BulkMarkAttendanceRequest
import com.vivek.agriflow.network.dto.CreateEmployeeRequest
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import com.vivek.agriflow.network.dto.UpdateEmployeeRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class AttendanceRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getEmployees(farmId: String): List<Employee> =
        client.get(ApiRoutes.Farms.employees(farmId)).body()

    suspend fun addEmployee(farmId: String, request: CreateEmployeeRequest): Employee =
        client.post(ApiRoutes.Farms.employees(farmId)) {
            setBody(request)
        }.body()

    suspend fun updateEmployee(id: String, request: UpdateEmployeeRequest): Employee =
        client.put(ApiRoutes.Employees.byId(id)) {
            setBody(request)
        }.body()

    suspend fun deactivateEmployee(id: String) {
        client.delete(ApiRoutes.Employees.byId(id))
    }

    suspend fun markAttendance(request: MarkAttendanceRequest): AttendanceRecord =
        client.post(ApiRoutes.Attendance.MARK) { setBody(request) }.body()

    suspend fun bulkMarkAttendance(request: BulkMarkAttendanceRequest): List<AttendanceRecord> =
        client.post(ApiRoutes.Attendance.BULK_MARK) { setBody(request) }.body()

    suspend fun getAttendanceHistory(employeeId: String, month: String?): List<AttendanceRecord> =
        client.get(ApiRoutes.Attendance.history(employeeId)) {
            month?.let { parameter("month", it) }
        }.body()

    suspend fun getFarmAttendanceRecords(farmId: String, month: String): List<AttendanceRecord> =
        client.get(ApiRoutes.Attendance.farmRecords(farmId)) {
            parameter("month", month)
        }.body()

    suspend fun getAttendanceSummary(farmId: String, month: String): AttendanceSummaryResponse =
        client.get(ApiRoutes.Attendance.summary(farmId)) {
            parameter("month", month)
        }.body()

    suspend fun calculateSalary(employeeId: String, month: String): SalaryCalculation =
        client.get(ApiRoutes.Salary.calculate(employeeId)) {
            parameter("month", month)
        }.body()
}
