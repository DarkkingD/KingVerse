package dev.kingverse.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

/**
 * Base de données persistée sur disque (Desktop) — remplace l'ancienne base en mémoire
 * (`JdbcSqliteDriver.IN_MEMORY`, recréée entièrement vide à chaque lancement) qui ne
 * conservait jamais rien d'une session à l'autre : bibliothèque, historique de
 * recherche, progression de lecture, téléchargements, extensions installées...
 * disparaissaient tous à la fermeture de l'app (bug signalé par l'utilisateur pour
 * l'historique de recherche, mais touchait en réalité *toute* donnée persistée).
 *
 * Emplacement standard par OS pour les données applicatives (créé s'il n'existe pas
 * encore) :
 * - Windows : `%LOCALAPPDATA%\KingVerse\kingverse.db`
 * - macOS : `~/Library/Application Support/KingVerse/kingverse.db`
 * - Linux : `$XDG_DATA_HOME/KingVerse/kingverse.db` (ou `~/.local/share/...` par défaut)
 *
 * Gère les migrations manuellement via `PRAGMA user_version` (contrairement à
 * `AndroidSqliteDriver`, `JdbcSqliteDriver` n'a pas de cycle de vie
 * create/upgrade intégré) : première connexion à un fichier neuf → `Schema.create`,
 * fichier existant à une version antérieure → `Schema.migrate`, même mécanisme de
 * fond que celui déjà utilisé côté Android pour `1.sqm`…`5.sqm`.
 */
actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val databaseFile = resolveDatabaseFile()
        databaseFile.parentFile?.mkdirs()

        val driver = JdbcSqliteDriver("jdbc:sqlite:${databaseFile.absolutePath}")
        val currentVersion = readUserVersion(driver)
        val targetVersion = KingVerseDatabase.Schema.version

        when {
            currentVersion == 0L -> {
                KingVerseDatabase.Schema.create(driver)
                writeUserVersion(driver, targetVersion)
            }
            currentVersion < targetVersion -> {
                KingVerseDatabase.Schema.migrate(driver, currentVersion, targetVersion)
                writeUserVersion(driver, targetVersion)
            }
        }
        return driver
    }

    private fun readUserVersion(driver: SqlDriver): Long =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version",
            mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
            parameters = 0,
        ).value

    private fun writeUserVersion(driver: SqlDriver, version: Long) {
        driver.execute(identifier = null, sql = "PRAGMA user_version = $version", parameters = 0)
    }

    private fun resolveDatabaseFile(): File {
        val os = (System.getProperty("os.name") ?: "").lowercase()
        val appDataDir = when {
            os.contains("win") ->
                File(System.getenv("LOCALAPPDATA") ?: System.getenv("APPDATA") ?: System.getProperty("user.home"), "KingVerse")
            os.contains("mac") ->
                File(System.getProperty("user.home"), "Library/Application Support/KingVerse")
            else ->
                File(System.getenv("XDG_DATA_HOME") ?: "${System.getProperty("user.home")}/.local/share", "KingVerse")
        }
        return File(appDataDir, "kingverse.db")
    }
}
