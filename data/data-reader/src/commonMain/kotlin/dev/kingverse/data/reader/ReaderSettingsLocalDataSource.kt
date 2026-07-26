package dev.kingverse.data.reader

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.reader.AppThemeMode
import dev.kingverse.domain.reader.ColorFilter
import dev.kingverse.domain.reader.DoublePageMode
import dev.kingverse.domain.reader.FitMode
import dev.kingverse.domain.reader.ReadingDirection
import dev.kingverse.domain.reader.ReadingMode
import dev.kingverse.domain.reader.ReadingSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Source locale SQLDelight pour les préférences de lecture (table `reader_settings`).
 * Retourne [ReadingSettings.defaults] tant qu'aucune ligne n'a encore été enregistrée
 * (premier lancement) — jamais de valeur nulle exposée au domaine.
 */
class ReaderSettingsLocalDataSource(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    fun observe(): Flow<ReadingSettings> =
        database.readerSettingsQueries
            .selectDefault()
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { row -> row?.toReadingSettings() ?: ReadingSettings() }

    fun upsert(settings: ReadingSettings) {
        database.readerSettingsQueries.upsert(
            mode = settings.mode.name,
            direction = settings.direction.name,
            fit_mode = settings.fitMode.name,
            double_page = settings.doublePage.name,
            webtoon_spacing_dp = settings.webtoonSpacingDp.toLong(),
            color_filter = settings.colorFilter.name,
            preload_ahead = settings.preloadAhead.toLong(),
            preload_behind = settings.preloadBehind.toLong(),
            theme_mode = settings.themeMode.name,
            cleanup_after_days = settings.cleanupAfterDays.toLong(),
            font_scale = settings.fontScale.toDouble(),
            app_language = settings.appLanguage.name,
        )
    }
}

private fun dev.kingverse.core.database.Reader_settings.toReadingSettings(): ReadingSettings =
    ReadingSettings(
        mode = runCatching { ReadingMode.valueOf(mode) }.getOrDefault(ReadingMode.PAGE),
        direction = runCatching { ReadingDirection.valueOf(direction) }.getOrDefault(ReadingDirection.RTL),
        fitMode = runCatching { FitMode.valueOf(fit_mode) }.getOrDefault(FitMode.FIT_WIDTH),
        doublePage = runCatching { DoublePageMode.valueOf(double_page) }.getOrDefault(DoublePageMode.AUTO),
        webtoonSpacingDp = webtoon_spacing_dp.toInt(),
        colorFilter = runCatching { ColorFilter.valueOf(color_filter) }.getOrDefault(ColorFilter.NONE),
        preloadAhead = preload_ahead.toInt(),
        preloadBehind = preload_behind.toInt(),
        themeMode = runCatching { AppThemeMode.valueOf(theme_mode) }.getOrDefault(AppThemeMode.DARK),
        cleanupAfterDays = cleanup_after_days.toInt(),
        fontScale = font_scale.toFloat(),
        appLanguage = runCatching { AppLanguage.valueOf(app_language) }.getOrDefault(AppLanguage.FR),
    )
