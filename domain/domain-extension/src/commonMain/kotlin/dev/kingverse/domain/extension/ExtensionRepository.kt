package dev.kingverse.domain.extension

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt d'extensions, implémenté par `data-extension` (02_Architecture.md §4).
 *
 * Phase 1 (13_Roadmap.md §3) : une seule extension "bundlée" (extension de référence
 * interne, sans téléchargement de package ni vérification de signature) sert à valider
 * le contrat d'API. L'installation depuis un dépôt tiers (§8) est hors périmètre ici.
 */
interface ExtensionRepository {

    /** Source unique de vérité pour l'écran de gestion des extensions. */
    fun observeExtensions(): Flow<List<Extension>>

    suspend fun setEnabled(extensionId: String, enabled: Boolean): KvResult<Unit>

    suspend fun uninstall(extensionId: String): KvResult<Unit>
}
