package com.vivek.agriflow.di

import com.vivek.agriflow.ui.screens.alarm.AlarmListViewModel
import com.vivek.agriflow.ui.screens.alarm.CreateAlarmViewModel
import com.vivek.agriflow.ui.screens.attendance.AttendanceMarkViewModel
import com.vivek.agriflow.ui.screens.attendance.AttendanceSummaryViewModel
import com.vivek.agriflow.ui.screens.attendance.EmployeeListViewModel
import com.vivek.agriflow.ui.screens.auth.AuthViewModel
import com.vivek.agriflow.ui.screens.calendar.CropCalendarViewModel
import com.vivek.agriflow.ui.screens.dashboard.DashboardViewModel
import com.vivek.agriflow.ui.screens.disease.DiseaseDetectViewModel
import com.vivek.agriflow.ui.screens.disease.DiagnosisHistoryViewModel
import com.vivek.agriflow.ui.screens.finance.AnalyticsViewModel
import com.vivek.agriflow.ui.screens.finance.ExpenseViewModel
import com.vivek.agriflow.ui.screens.finance.LoanReportViewModel
import com.vivek.agriflow.ui.screens.finance.ProfitLossViewModel
import com.vivek.agriflow.ui.screens.mandi.MandiPricesViewModel
import com.vivek.agriflow.ui.screens.weather.WeatherViewModel
import com.vivek.agriflow.ui.screens.advisor.FarmPlanViewModel
import com.vivek.agriflow.ui.screens.advisor.SellOrHoldViewModel
import com.vivek.agriflow.ui.screens.advisor.SprayLogViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    viewModelOf(::AuthViewModel)
    viewModelOf(::DashboardViewModel)
    viewModelOf(::EmployeeListViewModel)
    viewModelOf(::AttendanceMarkViewModel)
    viewModelOf(::AttendanceSummaryViewModel)
    viewModelOf(::WeatherViewModel)
    viewModelOf(::CropCalendarViewModel)
    viewModelOf(::MandiPricesViewModel)
    viewModelOf(::AnalyticsViewModel)
    viewModelOf(::ExpenseViewModel)
    viewModelOf(::LoanReportViewModel)
    viewModelOf(::ProfitLossViewModel)
    viewModelOf(::DiseaseDetectViewModel)
    viewModelOf(::DiagnosisHistoryViewModel)
    viewModelOf(::AlarmListViewModel)
    viewModelOf(::CreateAlarmViewModel)
    viewModelOf(::FarmPlanViewModel)
    viewModelOf(::SprayLogViewModel)
    viewModelOf(::SellOrHoldViewModel)
}
