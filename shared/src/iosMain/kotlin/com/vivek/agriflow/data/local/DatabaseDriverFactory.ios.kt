package com.vivek.agriflow.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.vivek.agriflow.database.AgriFlowDatabase

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver =
        NativeSqliteDriver(
            schema = AgriFlowDatabase.Schema,
            name = "agriflow.db",
        )
}
