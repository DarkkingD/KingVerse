package dev.kingverse.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) // remplacé par un chemin fichier en Phase 1
        KingVerseDatabase.Schema.create(driver)
        return driver
    }
}
