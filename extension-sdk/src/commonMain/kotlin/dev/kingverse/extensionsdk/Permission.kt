package dev.kingverse.extensionsdk

/**
 * Permissions déclaratives qu'une extension peut demander (06_Extensions.md §4.2).
 * Toute capacité non listée ici est, par construction, inaccessible à une extension —
 * il n'existe pas de mécanisme d'extension de cette liste depuis une extension elle-même.
 */
enum class Permission {
    /** Autorise l'usage du [SourceHttpClient] fourni par le host. Jamais d'accès socket direct. */
    NETWORK,

    /** Accès uniquement à un répertoire de cache dédié et isolé par extension. */
    STORAGE_CACHE_ONLY,
}

/**
 * Manifeste déclaratif d'une extension (06_Extensions.md §4.2), vérifié par le host au
 * chargement puis à chaque appel sensible (permission gating, toutes plateformes).
 */
data class ExtensionManifest(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int,
    val permissions: Set<Permission>,
    /** Signature du package, vérifiée avant chargement (§6). Non vérifiée en Phase 1 (bundled only). */
    val signature: String? = null,
)
