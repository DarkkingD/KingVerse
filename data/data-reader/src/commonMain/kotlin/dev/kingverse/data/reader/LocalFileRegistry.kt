package dev.kingverse.data.reader

import dev.kingverse.domain.reader.LocalArchiveFormat
import dev.kingverse.domain.reader.ReaderChapter

/**
 * Registre en mémoire des fichiers locaux importés dans la session (mirroring le
 * pattern de `ExtensionRegistry` dans `data-extension`). Un import n'est pas persisté
 * en base : rouvrir l'application oblige à réimporter le fichier — comportement
 * volontairement simple pour cette itération, cohérent avec le fait que le fichier
 * réside déjà de façon permanente dans le stockage de l'utilisateur (rien n'est perdu).
 */
internal class LocalFileRegistry {
    private val entries = mutableMapOf<String, LocalFileEntry>()

    fun register(entry: LocalFileEntry) {
        entries[entry.chapter.id] = entry
    }

    fun get(chapterId: String): LocalFileEntry? = entries[chapterId]

    fun isRegistered(chapterId: String): Boolean = chapterId in entries

    internal data class LocalFileEntry(
        val path: String,
        val format: LocalArchiveFormat,
        val pageEntryNames: List<String>, // vide pour PDF (pages indexées, pas nommées)
        val chapter: ReaderChapter,
    )
}
