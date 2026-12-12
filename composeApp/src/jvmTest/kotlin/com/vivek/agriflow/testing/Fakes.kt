package com.vivek.agriflow.testing

import com.russhwolf.settings.PreferencesSettings
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.domain.enums.SoilType
import com.vivek.agriflow.domain.enums.UserRole
import com.vivek.agriflow.domain.models.CropSeason
import com.vivek.agriflow.domain.models.Farm
import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.domain.models.WeatherAlertConfig
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.network.dto.CreateIncomeRequest
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.network.dto.MandiPriceItemResponse
import com.vivek.agriflow.network.dto.MandiPricesResponse
import com.vivek.agriflow.network.dto.PesticideSprayWindow
import com.vivek.agriflow.network.dto.UpdateAlertConfigRequest
import com.vivek.agriflow.network.dto.UpdateProfileRequest
import com.vivek.agriflow.network.dto.WeatherAlertItem
import com.vivek.agriflow.network.dto.WeatherAlertsResponse
import com.vivek.agriflow.network.dto.WeatherHistoryItem
import com.vivek.agriflow.network.dto.WeatherHistoryResponse
import com.vivek.agriflow.network.dto.WeatherResponse
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FinanceRepository
import com.vivek.agriflow.repository.MandiRepository
import com.vivek.agriflow.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.prefs.Preferences

const val FARM_ID = "farm-1"
private val tz = TimeZone.currentSystemDefault()
val today: LocalDate get() = Clock.System.todayIn(tz)
fun day(offset: Int): LocalDate = today.plus(offset, DateTimeUnit.DAY)
fun at(offset: Int, hour: Int) = LocalDateTime(day(offset), LocalTime(hour, 0))

val farmer = User(id = "u1", phone = "+919876543210", name = "Ramesh Patil", role = UserRole.FARMER, farmId = FARM_ID)

class FakeAuthRepository(var user: User = farmer) : AuthRepository {
    var loggedOut = false
    override suspend fun signIn(phone: String, password: String) = Result.success(user)
    override suspend fun restoreSession() = Result.success<User?>(null)
    override suspend fun logout(): Result<Unit> { loggedOut = true; return Result.success(Unit) }
    override suspend fun getMe() = Result.success(user)
    override suspend fun updateProfile(request: UpdateProfileRequest) = Result.success(user)
}

/** Hot afternoon, heavy rain tomorrow, a humid spell after: enough to trigger several rules. */
class FakeWeatherRepository(var fail: Boolean = false) : WeatherRepository {
    val current = WeatherData(38.0, 45, 8.0, 9, 0.0, "Clear sky")
    val forecasts = listOf(
        WeatherForecast(day(1), 24.0, 31.0, 14.0, 88, "Moderate rain"),
        WeatherForecast(day(2), 23.0, 29.0, 6.0, 92, "Light rain"),
        WeatherForecast(day(3), 22.0, 28.0, 2.0, 90, "Drizzle"),
        WeatherForecast(day(4), 23.0, 33.0, 0.0, 60, "Partly cloudy"),
        WeatherForecast(day(5), 25.0, 39.0, 0.0, 40, "Clear sky"),
        WeatherForecast(day(6), 26.0, 40.0, 0.0, 35, "Clear sky"),
    )
    override suspend fun getCurrentWeather(farmId: String) =
        if (fail) Result.failure(IllegalStateException("Network down")) else Result.success(WeatherResponse(current, forecasts))
    override suspend fun getAlerts(farmId: String) = Result.success(
        WeatherAlertsResponse(
            alerts = listOf(WeatherAlertItem("Heavy rain tomorrow", "14 mm expected. Secure harvested produce.", "HIGH", "RAIN")),
            pesticideSprayWindow = PesticideSprayWindow(true, "Wind 8 km/h and no rain in the next 6 hours.", null),
        ),
    )
    override suspend fun getAlertConfig(farmId: String) = Result.success(WeatherAlertConfig(farmId))
    override suspend fun updateAlertConfig(farmId: String, request: UpdateAlertConfigRequest) = Result.success(WeatherAlertConfig(farmId))
    override suspend fun getWeatherHistory(farmId: String, days: Int) = Result.success(
        WeatherHistoryResponse(farmId, (1..30).map { WeatherHistoryItem(day(-it).toString(), 22.0, 30.0 + it % 5, if (it % 4 == 0) 6.0 else 0.0, 70) }),
    )
}

class FakeFinanceRepository : FinanceRepository {
    private val summary = FinanceSummaryResponse(
        FARM_ID, totalExpenses = 52_340.0, totalIncome = 85_000.0, profitLoss = 32_660.0,
        expensesByCategory = mapOf(ExpenseCategory.entries.first() to 30_000.0, ExpenseCategory.entries.last() to 22_340.0),
    )
    override fun observeExpenses(farmId: String, month: String?): Flow<List<FarmExpense>> = flowOf(emptyList())
    override fun observeIncome(farmId: String, month: String?): Flow<List<FarmIncome>> = flowOf(emptyList())
    override fun observeSummary(farmId: String, month: String?) = flowOf(summary)
    override suspend fun refreshExpenses(farmId: String, month: String?) = Result.success(Unit)
    override suspend fun refreshIncome(farmId: String, month: String?) = Result.success(Unit)
    override suspend fun getExpenses(farmId: String, month: String?) = Result.success(emptyList<FarmExpense>())
    override suspend fun addExpense(farmId: String, request: CreateExpenseRequest): Result<FarmExpense> =
        Result.failure(UnsupportedOperationException("Not available in demo data"))
    override suspend fun deleteExpense(id: String) = Result.success(Unit)
    override suspend fun getIncome(farmId: String, month: String?) = Result.success(emptyList<FarmIncome>())
    override suspend fun addIncome(farmId: String, request: CreateIncomeRequest): Result<FarmIncome> =
        Result.failure(UnsupportedOperationException("Not available in demo data"))
    override suspend fun deleteIncome(id: String) = Result.success(Unit)
    override suspend fun getSummary(farmId: String, month: String?) = Result.success(summary)
}

class FakeAlarmRepository(alarms: List<FieldAlarm> = defaultAlarms()) : AlarmRepository {
    val flow = MutableStateFlow(alarms)
    override fun observeAlarms(farmId: String) = flow
    override suspend fun refreshAlarms(farmId: String) = Result.success(Unit)
    override suspend fun getAlarms(farmId: String) = Result.success(flow.value)
    override suspend fun createAlarm(alarm: FieldAlarm): Result<FieldAlarm> { flow.value = flow.value + alarm; return Result.success(alarm) }
    override suspend fun updateAlarm(alarm: FieldAlarm) = Result.success(alarm)
    override suspend fun deleteAlarm(id: String): Result<Unit> { flow.value = flow.value.filterNot { it.id == id }; return Result.success(Unit) }
    override suspend fun getAiSuggestions(farmId: String, fieldId: String) = Result.success(emptyList<FieldAlarm>())

    companion object {
        fun defaultAlarms() = listOf(
            FieldAlarm("a1", FARM_ID, "f1", "Drip irrigation – North plot", ActivityType.IRRIGATION, at(1, 6)),
            FieldAlarm("a2", FARM_ID, "f1", "Fungicide spray – tomato", ActivityType.PESTICIDE_SPRAY, at(2, 7)),
            FieldAlarm("a3", FARM_ID, "f1", "Tomato harvest – North plot", ActivityType.HARVEST, at(5, 7)),
        )
    }
}

class FakeMandiRepository(var fail: Boolean = false) : MandiRepository {
    val prices = listOf(
        price(CropType.TOMATO, "Tomato", "Kolar APMC", 18.5, 12.0, "UP"),
        price(CropType.ONION, "Onion", "Lasalgaon APMC", 22.0, -8.0, "DOWN"),
        price(CropType.RICE, "Rice", "Mandya APMC", 31.0, 1.0, "STEADY"),
    )
    override suspend fun getPrices(farmId: String) =
        if (fail) Result.failure(IllegalStateException("Mandi feed down"))
        else Result.success(MandiPricesResponse(farmId, "Kolar, Karnataka", today.toString(), "Agmarknet", "Tomato up 12% this week", prices))

    private fun price(c: CropType, label: String, mandi: String, p: Double, ch: Double, trend: String) =
        MandiPriceItemResponse(c, label, mandi, "Kolar", "Karnataka", today.toString(), p, p - 2, p + 2, 120.0, ch, trend)
}

class FakeFarmRepository : FarmRepository {
    private val fields = listOf(
        Field("f1", FARM_ID, "North plot", 2.5, SoilType.entries.first()),
        Field("f2", FARM_ID, "River side", 1.0, SoilType.entries.first()),
    )
    override fun observeFields(farmId: String) = flowOf(fields)
    override suspend fun refreshFields(farmId: String) = Result.success(Unit)
    override suspend fun getFarm(farmId: String) = Result.success(Farm(farmId, "Patil Farm", "u1", 13.1, 78.1, 3.5, "Karnataka", "Kolar"))
    override suspend fun updateFarm(farm: Farm) = Result.success(farm)
    override suspend fun getFields(farmId: String) = Result.success(fields)
    override suspend fun addField(field: Field) = Result.success(field)
    override suspend fun updateField(field: Field) = Result.success(field)
    override suspend fun getCropSeasons(fieldId: String) = Result.success(emptyList<CropSeason>())
    override suspend fun addCropSeason(season: CropSeason) = Result.success(season)
}

/** Spray log backed by a throwaway Java Preferences node (never the user's real store). */
fun testSprayStore(): Pair<SprayLogStore, () -> Unit> {
    val node = Preferences.userRoot().node("agriflow-test-${UUID.randomUUID()}")
    val store = SprayLogStore(PreferencesSettings(node), Json { ignoreUnknownKeys = true })
    return store to { node.removeNode() }
}
