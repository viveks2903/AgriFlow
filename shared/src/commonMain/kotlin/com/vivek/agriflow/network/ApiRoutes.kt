package com.vivek.agriflow.network

object ApiRoutes {
    const val BASE = "/api"

    object Auth {
        const val SEND_OTP = "$BASE/auth/send-otp"
        const val VERIFY_OTP = "$BASE/auth/verify-otp"
        const val REFRESH = "$BASE/auth/refresh"
        const val LOGOUT = "$BASE/auth/logout"
        const val ME = "$BASE/auth/me"
        const val PROFILE = "$BASE/auth/profile"
    }

    object Farms {
        fun employees(farmId: String) = "$BASE/farms/$farmId/employees"
        fun fields(farmId: String) = "$BASE/farms/$farmId/fields"
    }

    object Employees {
        fun byId(id: String) = "$BASE/employees/$id"
    }

    object Attendance {
        const val MARK = "$BASE/attendance/mark"
        const val BULK_MARK = "$BASE/attendance/bulk-mark"
        fun history(employeeId: String) = "$BASE/attendance/$employeeId"
        fun farmRecords(farmId: String) = "$BASE/attendance/farm/$farmId/records"
        fun summary(farmId: String) = "$BASE/attendance/summary/$farmId"
        fun export(farmId: String) = "$BASE/attendance/export/$farmId"
    }

    object Salary {
        fun calculate(employeeId: String) = "$BASE/salary/calculate/$employeeId"
    }

    object Weather {
        const val CURRENT = "$BASE/weather/current"
        const val FORECAST = "$BASE/weather/forecast"
        const val ALERTS = "$BASE/weather/alerts"
        const val ALERT_CONFIG = "$BASE/weather/alert-config"
        const val HISTORY = "$BASE/weather/history"
    }

    object Mandi {
        const val PRICES = "$BASE/mandi/prices"
    }

    object Calendar {
        fun field(fieldId: String) = "$BASE/calendar/fields/$fieldId"
        fun generate(fieldId: String) = "$BASE/calendar/fields/$fieldId/generate"
    }

    object Disease {
        const val DETECT = "$BASE/disease/detect"
        const val HISTORY = "$BASE/disease/history"
    }

    object Alarms {
        const val LIST = "$BASE/alarms"
        const val CREATE = "$BASE/alarms"
        fun byId(id: String) = "$BASE/alarms/$id"
        const val SUGGESTIONS = "$BASE/alarms/suggestions"
    }

    object Finance {
        const val EXPENSES = "$BASE/finance/expenses"
        const val INCOME = "$BASE/finance/income"
        const val SUMMARY = "$BASE/finance/summary"
        const val ANALYTICS = "$BASE/finance/analytics"
        const val LOAN_REPORT = "$BASE/finance/loan-report"
    }

    object Storage {
        const val UPLOAD_URL = "$BASE/storage/upload-url"
    }
}
