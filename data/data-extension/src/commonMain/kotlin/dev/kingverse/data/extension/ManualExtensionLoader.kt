package dev.kingverse.data.extension

import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.extension.Extension

/** Résultat d'une installation manuelle réussie : l'extension chargée + le chemin du
 * fichier source, à persister pour pouvoir la recharger au prochain démarrage de l'app
 * (voir [ExtensionRepositoryImpl.ensureReloaded] — sans ça, une extension installée
 * manuellement redevenait invisible pour la recherche/le sandbox après un redémarrage,
 * même listée "Active" en base). */
data class ManualExtensionInstall(val extension: Extension, val filePath: String)

/**
 * Charge une extension depuis un fichier `.jar` (développement/test local,
 * 06_Extensions.md §6/§8) — implémentation à binding spécifique par plateforme, fournie
 * par le module de plateforme de chaque application hôte (`KoinBootstrap.kt`/`Main.kt`),
 * même principe que `BackgroundDownloadScheduler`.
 *
 * - Desktop (`DesktopManualExtensionLoader`) : `URLClassLoader` sur un `.jar` classique
 *   (bytecode JVM standard).
 * - Android (`AndroidManualExtensionLoader`) : `DexClassLoader` sur un `.jar` contenant
 *   `classes.dex` (ART n'exécute jamais de `.class` JVM classiques — voir
 *   `templates/extension-template` pour la tâche Gradle `dexJar` qui produit ce format).
 */
interface ManualExtensionLoader {

    /** Ouvre un sélecteur de fichier, charge et enregistre l'extension choisie. */
    suspend fun installFromFile(): KvResult<ManualExtensionInstall>

    /**
     * Recharge une extension déjà installée depuis un chemin connu, sans dialogue —
     * utilisé au démarrage de l'app pour restaurer le sandbox (aucune extension
     * manuellement installée n'est jamais rechargée automatiquement autrement, le
     * `ExtensionRegistry` étant purement en mémoire).
     */
    suspend fun loadFromPath(path: String): KvResult<Extension>
}
