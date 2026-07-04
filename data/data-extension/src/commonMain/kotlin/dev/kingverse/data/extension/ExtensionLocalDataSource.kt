package dev.kingverse.data.extension

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionStatus
import dev.kingverse.extensionsdk.Permission
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Source locale SQLDelight pour les métadonnées d'extensions (table `source`,
 * 07_Database.md §3.8). Les permissions, non représentables nativement par SQLDelight,
 * sont sérialisées en liste séparée par virgules — voir le commentaire du schéma.
 */
class ExtensionLocalDataSource(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    fun observeAll(): Flow<List<Extension>> =
        database.sourceQueries
            .observeAll()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toExtension() } }

    fun upsert(extension: Extension) {
        database.sourceQueries.insertOrReplace(
            id = extension.id,
            name = extension.name,
            version = extension.version,
            api_version = extension.apiVersion.toLong(),
            status = extension.status.name,
            permissions = extension.permissions.joinToString(",") { it.name },
            consecutive_timeouts = extension.consecutiveTimeouts.toLong(),
        )
    }

    fun setStatus(extensionId: String, status: ExtensionStatus) {
        database.sourceQueries.setStatus(status.name, extensionId)
    }

    fun delete(extensionId: String) {
        database.sourceQueries.deleteById(extensionId)
    }
}

private fun dev.kingverse.core.database.Source.toExtension(): Extension =
    Extension(
        id = id,
        name = name,
        version = version,
        apiVersion = api_version.toInt(),
        permissions = permissions
            .split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { name -> runCatching { Permission.valueOf(name) }.getOrNull() }
            .toSet(),
        status = runCatching { ExtensionStatus.valueOf(status) }.getOrDefault(ExtensionStatus.ERROR),
        consecutiveTimeouts = consecutive_timeouts.toInt(),
    )
