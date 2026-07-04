package dev.kingverse.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Détenteur du `Context` applicatif Android, renseigné une seule fois par
 * `KingVerseApplication.onCreate()` avant toute résolution Koin.
 *
 * Nécessaire car `expect class DatabaseDriverFactory` ne déclare aucun constructeur en
 * `commonMain` (constructeur implicite sans argument) : la règle d'appariement Kotlin
 * `expect`/`actual` exige que le constructeur de chaque `actual class` corresponde
 * exactement à celui de l'`expect class` (voir la documentation Kotlin sur les
 * déclarations expected/actual). `android.content.Context` n'existe pas dans le
 * classpath de la cible `desktop`, il est donc impossible de le déclarer dans le
 * constructeur partagé — ce holder est le point d'injection local à `androidMain`.
 */
object AndroidContextHolder {
    lateinit var applicationContext: Context
}

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(KingVerseDatabase.Schema, AndroidContextHolder.applicationContext, "kingverse.db")
}
