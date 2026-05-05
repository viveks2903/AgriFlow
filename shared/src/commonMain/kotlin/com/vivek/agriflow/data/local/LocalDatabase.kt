package com.vivek.agriflow.data.local

import app.cash.sqldelight.db.SqlDriver
import com.vivek.agriflow.database.AgriFlowDatabase

expect class DatabaseDriverFactory() {
    fun createDriver(): SqlDriver
}

class LocalDatabase(
    driverFactory: DatabaseDriverFactory,
) {
    val database: AgriFlowDatabase = AgriFlowDatabase(driverFactory.createDriver())
}
