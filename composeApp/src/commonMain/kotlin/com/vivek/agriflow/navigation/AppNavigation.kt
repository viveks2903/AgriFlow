package com.vivek.agriflow.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.vivek.agriflow.ui.screens.auth.AuthViewModel
import com.vivek.agriflow.ui.screens.auth.PhonePasswordScreen
import com.vivek.agriflow.ui.screens.dashboard.DashboardDestination
import com.vivek.agriflow.ui.screens.dashboard.DashboardScreen
import com.vivek.agriflow.ui.screens.attendance.EmployeeListScreen
import com.vivek.agriflow.ui.screens.attendance.AttendanceMarkScreen
import com.vivek.agriflow.ui.screens.attendance.AttendanceSummaryScreen
import com.vivek.agriflow.ui.screens.calendar.CropCalendarScreen
import com.vivek.agriflow.ui.screens.weather.WeatherScreen
import com.vivek.agriflow.ui.screens.mandi.MandiPricesScreen
import com.vivek.agriflow.ui.screens.calculator.FertilizerCalcScreen
import com.vivek.agriflow.ui.screens.calculator.PesticideCalcScreen
import com.vivek.agriflow.ui.screens.calculator.SeedSpacingScreen
import com.vivek.agriflow.ui.screens.finance.AnalyticsScreen
import com.vivek.agriflow.ui.screens.finance.ExpenseScreen
import com.vivek.agriflow.ui.screens.finance.LoanReportScreen
import com.vivek.agriflow.ui.screens.finance.ProfitLossScreen
import com.vivek.agriflow.ui.screens.disease.DiseaseDetectScreen
import com.vivek.agriflow.ui.screens.disease.DiagnosisHistoryScreen
import com.vivek.agriflow.ui.screens.alarm.AlarmListScreen
import com.vivek.agriflow.ui.screens.alarm.CreateAlarmScreen
import com.vivek.agriflow.ui.screens.advisor.FarmPlanScreen
import com.vivek.agriflow.ui.screens.advisor.SellOrHoldScreen
import com.vivek.agriflow.ui.screens.advisor.SprayLogScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = AuthGraphRoute) {
        navigation<AuthGraphRoute>(startDestination = PhonePasswordRoute) {
            composable<PhonePasswordRoute> { backStackEntry ->
                val parentEntry = remember(backStackEntry) {
                    navController.getBackStackEntry(AuthGraphRoute)
                }
                val authViewModel: AuthViewModel = koinViewModel(viewModelStoreOwner = parentEntry)
                PhonePasswordScreen(
                    onSignedIn = {
                        navController.navigate(DashboardRoute) {
                            popUpTo(AuthGraphRoute) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel,
                )
            }
        }
        composable<DashboardRoute> {
            DashboardScreen(
                onNavigate = { destination -> navController.navigate(destination.toRoute()) },
                onLoggedOut = {
                    navController.navigate(AuthGraphRoute) {
                        popUpTo(DashboardRoute) { inclusive = true }
                    }
                },
            )
        }
        composable<FarmPlanRoute> {
            FarmPlanScreen(
                onBack = { navController.popBackStack() },
                onOpenSprayLog = { navController.navigate(SprayLogRoute) },
            )
        }
        composable<SprayLogRoute> {
            SprayLogScreen(onBack = { navController.popBackStack() })
        }
        composable<SellOrHoldRoute> {
            SellOrHoldScreen(onBack = { navController.popBackStack() })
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
        composable<CropCalendarRoute> {
            CropCalendarScreen(onBack = { navController.popBackStack() })
        }
        composable<MandiPricesRoute> {
            MandiPricesScreen(onBack = { navController.popBackStack() })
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
            ProfitLossScreen(
                onBack = { navController.popBackStack() },
                onOpenAnalytics = { navController.navigate(AnalyticsRoute) },
                onOpenLoanReport = { navController.navigate(LoanReportRoute) },
            )
        }
        composable<AnalyticsRoute> {
            AnalyticsScreen(onBack = { navController.popBackStack() })
        }
        composable<LoanReportRoute> {
            LoanReportScreen(onBack = { navController.popBackStack() })
        }
        composable<DiseaseDetectRoute> {
            DiseaseDetectScreen(
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(DiagnosisHistoryRoute) },
            )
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

private fun DashboardDestination.toRoute(): Any = when (this) {
    DashboardDestination.Employees -> EmployeeListRoute
    DashboardDestination.Attendance -> AttendanceMarkRoute
    DashboardDestination.AttendanceSummary -> AttendanceSummaryRoute
    DashboardDestination.FarmPlan -> FarmPlanRoute
    DashboardDestination.SprayLog -> SprayLogRoute
    DashboardDestination.SellOrHold -> SellOrHoldRoute
    DashboardDestination.Weather -> WeatherRoute
    DashboardDestination.CropCalendar -> CropCalendarRoute
    DashboardDestination.DiseaseDetect -> DiseaseDetectRoute
    DashboardDestination.DiagnosisHistory -> DiagnosisHistoryRoute
    DashboardDestination.Mandi -> MandiPricesRoute
    DashboardDestination.Expenses -> ExpenseRoute
    DashboardDestination.ProfitLoss -> ProfitLossRoute
    DashboardDestination.Analytics -> AnalyticsRoute
    DashboardDestination.LoanReport -> LoanReportRoute
    DashboardDestination.FertilizerCalc -> FertilizerCalcRoute
    DashboardDestination.PesticideCalc -> PesticideCalcRoute
    DashboardDestination.SeedSpacing -> SeedSpacingRoute
    DashboardDestination.Alarms -> AlarmListRoute
    DashboardDestination.CreateAlarm -> CreateAlarmRoute
}
