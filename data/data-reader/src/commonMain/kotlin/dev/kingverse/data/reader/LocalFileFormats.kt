package dev.kingverse.data.reader

import dev.kingverse.domain.reader.LocalArchiveFormat

/**
 * Détection du format à partir du nom de fichier choisi par l'utilisateur (04_Reader.md :
 * import CBZ/CBR/PDF). Fonction pure, testable sans dépendance plateforme.
 */
fun detectLocalArchiveFormat(displayName: String): LocalArchiveFormat? =
    when (displayName.substringAfterLast('.', missingDelimiterValue = "").lowercase()) {
        "cbz", "zip" -> LocalArchiveFormat.CBZ
        "cbr", "rar" -> LocalArchiveFormat.CBR
        "pdf" -> LocalArchiveFormat.PDF
        else -> null
    }

/** Extensions de fichier proposées au sélecteur (04_Reader.md — import local). */
val SUPPORTED_LOCAL_FILE_MIME_TYPES = arrayOf(
    "application/vnd.comicbook+zip",
    "application/zip",
    "application/vnd.comicbook-rar",
    "application/x-rar-compressed",
    "application/pdf",
    // Fallback large : de nombreux gestionnaires de fichiers Android ne déclarent pas de
    // type MIME précis pour .cbz/.cbr — sans ce filtre générique, le sélecteur SAF les
    // masquerait silencieusement (comportement observé sur Tachiyomi/Kotatsu, cf. leurs
    // trackers d'issues publics sur le sujet).
    "*/*",
)
