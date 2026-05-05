package com.vivek.agriflow.data.local

import app.cash.sqldelight.db.SqlDriver

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver =
        error("Offline SQL storage is not supported for the Wasm target in Phase 4.")
}
