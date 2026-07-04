package dev.kingverse.domain.extension

import dev.kingverse.extensionsdk.Permission

/** État d'une extension installée — table exacte du §7 de 06_Extensions.md. */
enum class ExtensionStatus {
    ACTIVE,
    DISABLED,
    /** Crash au chargement ou violation de permission détectée (§7). */
    ERROR,
}

/**
 * Métadonnées d'une extension installée, telles qu'exposées à l'UI (`feature-extensions`).
 * Ne porte jamais l'instance `ContentSource` elle-même : celle-ci reste confinée à
 * l'`ExtensionRegistry` de `data-extension` (06_Extensions.md §2 — séparation stricte
 * entre couche de données métier et sandbox d'exécution).
 */
data class Extension(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int,
    val permissions: Set<Permission>,
    val status: ExtensionStatus,
    /** Nombre de timeouts consécutifs observés — déclenche une désactivation au-delà de 5 (§7). */
    val consecutiveTimeouts: Int = 0,
)
