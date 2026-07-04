package dev.kingverse.data.extension

import dev.kingverse.extensionsdk.ContentSource

/**
 * Registre en mémoire des extensions chargées avec succès (06_Extensions.md §2, §6 —
 * dernière étape du cycle de vie : *"Enregistrement dans ExtensionRegistry → Disponible
 * pour le domain layer"*).
 *
 * Seul composant de tout le projet à détenir une instance [ContentSource] vivante ; le
 * domaine et l'UI ne manipulent que des métadonnées ([dev.kingverse.domain.extension.Extension]).
 */
class ExtensionRegistry {
    private val loaded = mutableMapOf<String, ContentSource>()

    fun register(source: ContentSource) {
        loaded[source.id] = source
    }

    fun unregister(extensionId: String) {
        loaded.remove(extensionId)
    }

    fun get(extensionId: String): ContentSource? = loaded[extensionId]

    fun isRegistered(extensionId: String): Boolean = extensionId in loaded
}
