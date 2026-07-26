package dev.kingverse.domain.extension

import dev.kingverse.extensionsdk.Permission

/**
 * Extension disponible à l'installation depuis le dépôt (06_Extensions.md §8, §6 :
 * *"Vérification de signature → Chargement en sandbox → Validation du manifeste"*).
 *
 * Contrairement à [Extension] (une extension déjà installée), une [CatalogEntry] ne
 * porte jamais de statut ni de compteur de timeout — ce ne sont des propriétés
 * significatives qu'une fois l'extension effectivement chargée dans le sandbox.
 */
data class CatalogEntry(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int,
    val permissions: Set<Permission>,
    val description: String,
)
