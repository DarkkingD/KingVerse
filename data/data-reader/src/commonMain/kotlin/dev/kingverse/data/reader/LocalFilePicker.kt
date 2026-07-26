package dev.kingverse.data.reader

/** Fichier choisi par l'utilisateur, déjà résolu vers un chemin disque réel — voir le
 * KDoc de [LocalFilePicker] pour pourquoi aucune `content://` Uri ne remonte jusqu'ici. */
data class PickedFile(val path: String, val displayName: String)

/**
 * Sélecteur de fichier local, `expect/actual` par plateforme (02_Architecture.md §10 :
 * seul usage toléré d'`expect/actual` hors accès base de données — stockage fichiers).
 *
 * Contrat commun : quelle que soit la plateforme, [pickFile] retourne toujours un chemin
 * de fichier disque classique (`java.io.File`-compatible), jamais une `content://` Uri
 * Android brute. Sur Android, l'implémentation copie le contenu sélectionné via SAF vers
 * le cache applicatif avant de retourner — ainsi `LocalArchiveCodec`/`LocalPdfRenderer`
 * (code commun JVM) n'ont jamais besoin de connaître `ContentResolver`.
 */
expect class LocalFilePicker() {
    /** Ouvre le sélecteur natif ; `null` si l'utilisateur annule. */
    suspend fun pickFile(): PickedFile?
}
