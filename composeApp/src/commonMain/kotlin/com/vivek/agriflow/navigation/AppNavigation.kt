package com.vivek.agriflow.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vivek.agriflow.ui.screens.auth.PhoneInputScreen
import com.vivek.agriflow.ui.screens.auth.OtpVerificationScreen
import com.vivek.agriflow.ui.screens.dashboard.DashboardScreen
import com.vivek.agriflow.ui.screens.attendance.EmployeeListScreen
import com.vivek.agriflow.ui.screens.attendance.AttendanceMarkScreen
import com.vivek.agriflow.ui.screens.attendance.AttendanceSummaryScreen
import com.vivek.agriflow.ui.screens.weather.WeatherScreen
import com.vivek.agriflow.ui.screens.calculator.FertilizerCalcScreen
import com.vivek.agriflow.ui.screens.calculator.PesticideCalcScreen
import com.vivek.agriflow.ui.screens.calculator.SeedSpacingScreen
import com.vivek.agriflow.ui.screens.finance.ExpenseScreen
import com.vivek.agriflow.ui.screens.finance.ProfitLossScreen
import com.vivek.agriflow.ui.screens.disease.DiseaseDetectScreen
import com.vivek.agriflow.ui.screens.disease.DiagnosisHistoryScreen
import com.vivek.agriflow.ui.screens.alarm.AlarmListScreen
import com.vivek.agriflow.ui.screens.alarm.CreateAlarmScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = PhoneInputRoute) {
        composable<PhoneInputRoute> {
            PhoneInputScreen(onOtpSent = { navController.navigate(OtpVerificationRoute) })
        }
        composable<OtpVerificationRoute> {
            OtpVerificationScreen(onVerified = {
                navController.navigate(DashboardRoute) {
                    popUpTo(PhoneInputRoute) { inclusive = true }
                }
            })
        }
        composable<DashboardRoute> {
            DashboardScreen(
                onNavigateToEmployees = { navController.navigate(EmployeeListRoute) },
                onNavigateToAttendance = { navController.navigate(AttendanceMarkRoute) },
                onNavigateToAttendanceSummary = { navController.navigate(AttendanceSummaryRoute) },
                onNavigateToWeather = { navController.navigate(WeatherRoute) },
                onNavigateToFertilizerCalc = { navController.navigate(FertilizerCalcRoute) },
                onNavigateToExpenses = { navController.navigate(ExpenseRoute) },
                onNavigateToProfitLoss = { navController.navigate(ProfitLossRoute) },
                onNavigateToDisease = { navController.navigate(DiseaseDetectRoute) },
                onNavigateToAlarms = { navController.navigate(AlarmListRoute) },
            )
        }
        composable<EmployeeListRoute> {
            EmployeeListScreen(onBack = { navController.popBackStack() })
        }
        composable<AttendanceMarkRoute> {
            AttendanceMarkScreen(onBack = { navController.popBackStack() })
        }
        composable<AttendanceSummaryRoute> {
            AttendanceSummaryScreen(onBack = { navController.popBackStack() })
        }
        composable<WeatherRoute> {
            WeatherScreen(onBack = { navController.popBackStack() })
        }
        composable<FertilizerCalcRoute> {
            FertilizerCalcScreen(onBack = { navController.popBackStack() })
        }
        composable<PesticideCalcRoute> {
            PesticideCalcScreen(onBack = { navController.popBackStack() })
        }
        composable<SeedSpacingRoute> {
            SeedSpacingScreen(onBack = { navController.popBackStack() })
        }
        composable<ExpenseRoute> {
            ExpenseScreen(onBack = { navController.popBackStack() })
        }
        composable<ProfitLossRoute> {
            ProfitLossScreen(onBack = { navController.popBackStack() })
        }
        composable<DiseaseDetectRoute> {
            DiseaseDetectScreen(onBack = { navController.popBackStack() })
        }
        composable<DiagnosisHistoryRoute> {
            DiagnosisHistoryScreen(onBack = { navController.popBackStack() })
        }
        composable<AlarmListRoute> {
            AlarmListScreen(
                onBack = { navController.popBackStack() },
                onCreateAlarm = { navController.navigate(CreateAlarmRoute) },
            )
        }
        composable<CreateAlarmRoute> {
            CreateAlarmScreen(onBack = { navController.popBackStack() })
        }
    }
}
