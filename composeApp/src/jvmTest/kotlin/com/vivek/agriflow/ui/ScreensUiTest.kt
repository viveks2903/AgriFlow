package com.vivek.agriflow.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.network.NetworkMonitor
import com.vivek.agriflow.testing.FakeAlarmRepository
import com.vivek.agriflow.testing.FakeAuthRepository
import com.vivek.agriflow.testing.FakeFarmRepository
import com.vivek.agriflow.testing.FakeFinanceRepository
import com.vivek.agriflow.testing.FakeMandiRepository
import com.vivek.agriflow.testing.FakeWeatherRepository
import com.vivek.agriflow.testing.farmer
import com.vivek.agriflow.testing.testSprayStore
import com.vivek.agriflow.ui.screens.advisor.FarmPlanScreen
import com.vivek.agriflow.ui.screens.advisor.FarmPlanViewModel
import com.vivek.agriflow.ui.screens.advisor.SellOrHoldScreen
import com.vivek.agriflow.ui.screens.advisor.SellOrHoldViewModel
import com.vivek.agriflow.ui.screens.advisor.SprayLogScreen
import com.vivek.agriflow.ui.screens.advisor.SprayLogViewModel
import com.vivek.agriflow.ui.screens.auth.AuthViewModel
import com.vivek.agriflow.ui.screens.auth.PhonePasswordScreen
import com.vivek.agriflow.ui.screens.dashboard.DashboardDestination
import com.vivek.agriflow.ui.screens.dashboard.DashboardScreen
import com.vivek.agriflow.ui.screens.dashboard.DashboardViewModel
import com.vivek.agriflow.ui.screens.weather.WeatherScreen
import com.vivek.agriflow.ui.screens.weather.WeatherViewModel
import com.vivek.agriflow.ui.theme.AgriFlowTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ScreensUiTest {
    private val cleanups = mutableListOf<() -> Unit>()

    private fun sprayStore(): SprayLogStore = testSprayStore().let { (store, cleanup) -> cleanups += cleanup; store }

    @AfterTest
    fun tearDown() = cleanups.forEach { it() }

    private fun ComposeUiTest.waitForText(text: String, timeoutMs: Long = 10_000) =
        waitUntil(timeoutMillis = timeoutMs) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.assertShown(text: String) {
        waitForText(text)
        assertTrue(onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty(), "Missing: $text")
    }

    private fun ComposeUiTest.screenshot(name: String) {
        waitForIdle()
        val dir = File("build/screenshots").apply { mkdirs() }
        // Dialogs open a second root; save each so the dialog itself is visible.
        onAllNodes(isRoot()).fetchSemanticsNodes().indices.forEach { i ->
            val suffix = if (i == 0) "" else "_dialog$i"
            ImageIO.write(onAllNodes(isRoot())[i].captureToImage().toAwtImage(), "png", File(dir, "$name$suffix.png"))
        }
    }

    private fun phone(dark: Boolean = false, block: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 412, height = 915) { block() }

    private fun ComposeUiTest.show(dark: Boolean = false, content: @Composable () -> Unit) =
        setContent { AgriFlowTheme(darkTheme = dark) { content() } }

    private fun dashboardVm(store: SprayLogStore, auth: FakeAuthRepository = FakeAuthRepository(), mandiFail: Boolean = false) =
        DashboardViewModel(
            auth, FakeWeatherRepository(), FakeFinanceRepository(), FakeAlarmRepository(),
            FakeMandiRepository(fail = mandiFail), NetworkMonitor(), store,
        )

    // ───────────────────────── Dashboard ─────────────────────────

    @Test
    fun dashboardShowsLiveDataAndPlan() = phone {
        val destinations = mutableListOf<DashboardDestination>()
        show { DashboardScreen(onNavigate = { destinations += it }, onLoggedOut = {}, viewModel = dashboardVm(sprayStore())) }

        assertShown(", Ramesh")             // greeting uses first name
        assertShown("38°C")                  // current weather
        assertShown("Good time to spray")    // spray window verdict
        assertShown("Tomorrow 31°/24°")      // forecast correctly labelled as tomorrow
        screenshot("dashboard_phone_top")

        assertShown("Today's farm plan")
        assertShown("Skip irrigation tomorrow")
        assertShown("+₹32,660")              // Indian-format profit
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Market pulse"))
        assertShown("Tomato")
        assertShown("+12% wk")
        screenshot("dashboard_phone_middle")

        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Sell or hold"))
        onNodeWithText("Sell or hold").performClick()
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Seed spacing"))
        screenshot("dashboard_phone_tools")
        onNodeWithText("Seed spacing").performClick()
        onNodeWithText("Pesticide").performClick()
        assertEquals(
            listOf(DashboardDestination.SellOrHold, DashboardDestination.SeedSpacing, DashboardDestination.PesticideCalc),
            destinations,
        )
    }

    @Test
    fun dashboardDarkAndDesktopLayouts() {
        runDesktopComposeUiTest(width = 412, height = 915) {
            show(dark = true) { DashboardScreen(onNavigate = {}, onLoggedOut = {}, viewModel = dashboardVm(sprayStore())) }
            assertShown("Skip irrigation tomorrow")
            screenshot("dashboard_phone_dark")
        }
        runDesktopComposeUiTest(width = 1280, height = 900) {
            show { DashboardScreen(onNavigate = {}, onLoggedOut = {}, viewModel = dashboardVm(sprayStore())) }
            assertShown("Skip irrigation tomorrow")
            screenshot("dashboard_desktop")
        }
    }

    @Test
    fun signOutAsksThenLogsOut() = phone {
        val auth = FakeAuthRepository()
        var loggedOut = false
        show { DashboardScreen(onNavigate = {}, onLoggedOut = { loggedOut = true }, viewModel = dashboardVm(sprayStore(), auth)) }
        assertShown("Ramesh")
        onNode(androidx.compose.ui.test.hasContentDescription("Sign out")).performClick()
        assertShown("Sign out?")
        screenshot("dashboard_signout_dialog")
        onAllNodesWithText("Sign out").onFirst().performClick()
        waitUntil(timeoutMillis = 5_000) { loggedOut }
        assertTrue(auth.loggedOut)
    }

    @Test
    fun dashboardSurvivesMarketFailure() = phone {
        show { DashboardScreen(onNavigate = {}, onLoggedOut = {}, viewModel = dashboardVm(sprayStore(), mandiFail = true)) }
        assertShown("Ramesh")
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Market pulse"))
        assertShown("Couldn't load mandi prices")
    }

    @Test
    fun dashboardWithoutFarm() = phone {
        val auth = FakeAuthRepository(farmer.copy(farmId = null))
        show { DashboardScreen(onNavigate = {}, onLoggedOut = {}, viewModel = dashboardVm(sprayStore(), auth)) }
        assertShown("No farm linked yet")
    }

    // ───────────────────────── Farm plan + spray log ─────────────────────────

    private fun farmPlanVm(store: SprayLogStore) = FarmPlanViewModel(
        FakeAuthRepository(), FakeWeatherRepository(), FakeAlarmRepository(), FakeMandiRepository(), store,
    )

    @Test
    fun farmPlanCrossChecksRemindersWeatherAndHeat() = phone {
        show { FarmPlanScreen(onBack = {}, onOpenSprayLog = {}, viewModel = farmPlanVm(sprayStore())) }
        assertShown("Skip irrigation tomorrow")
        assertShown("Reschedule spray")
        assertShown("Heat danger")             // 38°C @ 45% RH → feels ~43°C
        assertShown("Fungal disease risk") // 3 wet, humid days ahead, tomato grown
        screenshot("farm_plan_top")
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Worker heat safety"))
        screenshot("farm_plan_heat")
    }

    @Test
    fun loggingASprayBlocksEarlyHarvest() {
        val store = sprayStore()
        phone {
            show { SprayLogScreen(onBack = {}, viewModel = SprayLogViewModel(store, FakeAuthRepository(), FakeFarmRepository())) }
            assertShown("Protect your workers")
            screenshot("spray_log_empty")
            onNodeWithText("Log first spray").performClick()
            assertShown("North plot")
            onNodeWithText("North plot").performClick()
            onNodeWithText("Pesticide / product").performTextInput("Mancozeb 75 WP")
            onNodeWithText("PHI (days)").performTextInput("10")
            screenshot("spray_log_form")
            onNode(hasText("Save") and isEnabled()).performClick()
            assertShown("No entry until")
            assertShown("Harvest from")
            screenshot("spray_log_entry")
        }
        assertEquals("f1", store.records.value.single().fieldId)

        // The same spray must now flag the tomato harvest reminder 5 days out as too early.
        phone {
            show { FarmPlanScreen(onBack = {}, onOpenSprayLog = {}, viewModel = farmPlanVm(store)) }
            assertShown("Keep workers out of North plot")
            assertShown("is too early for North plot")
            screenshot("farm_plan_with_spray")
        }
    }

    @Test
    fun sprayFormRequiresProductAndPhi() = phone {
        show { SprayLogScreen(onBack = {}, viewModel = SprayLogViewModel(sprayStore(), FakeAuthRepository(), FakeFarmRepository())) }
        onNodeWithText("Log first spray").performClick()
        assertShown("North plot")
        onNodeWithText("North plot").performClick()
        onNode(hasText("Save") and isNotEnabled()).assertExists()
    }

    // ───────────────────────── Sell or hold ─────────────────────────

    @Test
    fun sellOrHoldFollowsTrend() = phone {
        show { SellOrHoldScreen(onBack = {}, viewModel = SellOrHoldViewModel(FakeAuthRepository(), FakeMandiRepository())) }
        assertShown("spoils fast")              // tomato is perishable: no multi-week hold
        assertTrue(onAllNodesWithText("Hold for ~", substring = true).fetchSemanticsNodes().isEmpty())
        screenshot("sell_or_hold_tomato")
        onNodeWithText("Rice · Mandya APMC").performScrollTo().performClick()
        assertShown("stores well")
        screenshot("sell_or_hold_rice")
        onNodeWithText("Onion · Lasalgaon APMC").performClick()
        assertShown("Sell now")                 // onion falling 8%/wk
        screenshot("sell_or_hold_onion")
    }

    // ───────────────────────── Weather ─────────────────────────

    @Test
    fun weatherRendersAndLabelsTomorrow() = phone {
        show { WeatherScreen(onBack = {}, viewModel = WeatherViewModel(FakeWeatherRepository(), FakeAuthRepository())) }
        assertShown("Safe to spray pesticide")
        screenshot("weather_top")
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Tmrw"))
        screenshot("weather_forecast")
        assertTrue(onAllNodesWithText("Today").fetchSemanticsNodes().isEmpty(), "Forecast must not label tomorrow as Today")
    }

    @Test
    fun weatherWithoutFarmShowsErrorNotEndlessSpinner() = phone {
        val auth = FakeAuthRepository(farmer.copy(farmId = null))
        show { WeatherScreen(onBack = {}, viewModel = WeatherViewModel(FakeWeatherRepository(), auth)) }
        assertShown("No farm is linked")
        assertShown("Try again")
    }

    @Test
    fun weatherFailureShowsRetry() = phone {
        show { WeatherScreen(onBack = {}, viewModel = WeatherViewModel(FakeWeatherRepository(fail = true), FakeAuthRepository())) }
        assertShown("Network down")
    }

    // ───────────────────────── Sign in ─────────────────────────

    @Test
    fun signInValidatesPhone() = phone {
        show { PhonePasswordScreen(onSignedIn = {}, viewModel = AuthViewModel(FakeAuthRepository())) }
        assertShown("Mobile number")
        onNodeWithText("Mobile number").performTextInput("98765abc43210999")
        assertShown("10/10")                    // letters stripped, capped at 10 digits
        onNode(hasText("Sign in") and hasClickAction() and isNotEnabled()).assertExists() // no password yet
        onNodeWithText("Password").performTextInput("secret")
        onNode(hasText("Sign in") and hasClickAction() and isEnabled()).assertExists()
        screenshot("sign_in")
    }
}
