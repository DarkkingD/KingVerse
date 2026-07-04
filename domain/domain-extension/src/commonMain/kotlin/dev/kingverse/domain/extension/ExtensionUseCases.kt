package dev.kingverse.domain.extension

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/** Expose le flux réactif des extensions installées. */
class ListExtensionsUseCase(private val repository: ExtensionRepository) {
    operator fun invoke(): Flow<List<Extension>> = repository.observeExtensions()
}

/** Active ou désactive une extension (activable manuellement après désactivation, §7). */
class ToggleExtensionUseCase(private val repository: ExtensionRepository) {
    suspend operator fun invoke(extensionId: String, enabled: Boolean): KvResult<Unit> =
        repository.setEnabled(extensionId, enabled)
}

/** Désinstalle une extension : déchargement du classloader, purge du cache dédié (§6). */
class UninstallExtensionUseCase(private val repository: ExtensionRepository) {
    suspend operator fun invoke(extensionId: String): KvResult<Unit> = repository.uninstall(extensionId)
}
