package dev.kingverse.domain.extension

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt d'extensions (06_Extensions.md §8), implémenté par `data-extension`.
 *
 * Phase 2 (13_Roadmap.md §4) : le dépôt lui-même est un catalogue fixture local — aucun
 * téléchargement réseau, aucune extension tierce réelle (00_Vision.md §8) — mais le
 * pipeline de vérification qu'il déclenche (signature RSA, épinglage de clé TOFU,
 * enregistrement dans le sandbox) est intégralement réel, identique à celui prévu pour
 * un vrai dépôt distant.
 */
interface ExtensionCatalogRepository {

    /** Extensions disponibles à l'installation (non encore installées ou réinstallables). */
    fun observeCatalog(): Flow<List<CatalogEntry>>

    /**
     * Installe (ou met à jour) l'extension [catalogEntryId] : vérifie la signature du
     * package, applique l'épinglage de clé TOFU, puis charge et enregistre l'extension
     * dans le sandbox si tout est valide. Échoue explicitement (jamais silencieusement)
     * en cas de signature invalide, de changement de clé, ou d'incompatibilité d'API.
     */
    suspend fun installFromCatalog(catalogEntryId: String): KvResult<Unit>

    /**
     * Installe une extension choisie manuellement sur le disque (développement/test
     * local, §6/§8) — l'utilisateur choisit un fichier `.jar` contenant une
     * implémentation de `ContentSource` et son manifeste embarqué
     * (`META-INF/kingverse-extension.properties`).
     *
     * Contrairement à [installFromCatalog], **aucune vérification de signature** n'est
     * appliquée ici : l'utilisateur désigne explicitement un fichier de son propre
     * disque, la confiance est donc déjà établie par ce geste — même modèle que "charger
     * une extension non empaquetée" dans un navigateur en mode développeur.
     */
    suspend fun installFromFile(): KvResult<Unit>
}
