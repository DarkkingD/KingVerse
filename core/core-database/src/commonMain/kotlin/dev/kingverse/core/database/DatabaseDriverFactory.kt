package dev.kingverse.core.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Fabrique du driver SQLDelight, implémentée par `expect/actual` pour chaque plateforme
 * (seul usage toléré d'`expect/actual` ici, conformément à 02_Architecture.md §10).
 */
expect class DatabaseDriverFactory() {
    fun createDriver(): SqlDriver
}
