package com.vivek.agriflow.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.vivek.agriflow.database.AgriFlowDatabase
import java.io.File

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver {
        val directory = File(System.getProperty("user.home"), ".agriflow")
        if (!directory.exists()) {
            directory.mkdirs()
        }

        val dbFile = File(directory, "agriflow.db")
        val isNewDatabase = !dbFile.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (isNewDatabase) {
            AgriFlowDatabase.Schema.create(driver)
        }
        return driver
    }
}
