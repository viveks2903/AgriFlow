package com.vivek.agriflow.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.vivek.agriflow.database.AgriFlowDatabase

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(
            schema = AgriFlowDatabase.Schema,
            context = AndroidPlatformContext.requireContext(),
            name = "agriflow.db",
        )
}
