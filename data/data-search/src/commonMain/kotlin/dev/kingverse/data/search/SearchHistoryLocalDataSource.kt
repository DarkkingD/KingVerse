package dev.kingverse.data.search

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.kingverse.core.database.KingVerseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow

/** Source locale SQLDelight pour l'historique de recherche (table `search_history`, US-A3). */
class SearchHistoryLocalDataSource(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    fun observeRecent(): Flow<List<String>> =
        database.searchHistoryQueries
            .observeRecent()
            .asFlow()
            .mapToList(ioDispatcher)

    fun record(query: String) {
        database.searchHistoryQueries.upsert(query = query, searched_at = System.currentTimeMillis())
    }

    fun clearAll() {
        database.searchHistoryQueries.clearAll()
    }
}
