package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult

/**
 * Contrat d'accès aux fichiers locaux importés par l'utilisateur (CBZ/CBR/PDF), en
 * complément des sources d'extension (04_Reader.md, 05_Downloads.md). Implémenté par
 * `data-reader`, qui seul connaît les détails de sélection de fichier (SAF sur Android,
 * sélecteur natif sur Desktop — voir `LocalFilePicker`) et de décodage d'archive/PDF.
 *
 * Le domaine ne manipule ici que des chemins de fichiers et des octets bruts : aucune
 * dépendance Android (`Uri`, `ContentResolver`) ni Compose (`ImageBitmap`) ne remonte
 * jusqu'à cette interface, conformément à 02_Architecture.md §10.
 */
interface LocalFileRepository {

    /**
     * Déclenche le sélecteur de fichier de la plateforme, puis inspecte le fichier choisi
     * (nombre de pages) pour produire un [ReaderChapter] directement consommable par le
     * Reader Engine existant — aucune adaptation requise côté `feature-reader` ou
     * `ReaderViewModel`, un fichier local se comporte comme n'importe quel autre chapitre.
     *
     * Retourne [KvResult.Failure] si l'utilisateur annule la sélection, si le format n'est
     * pas reconnu (extension autre que .cbz/.cbr/.pdf), ou si le fichier est corrompu/vide.
     */
    suspend fun pickAndOpenFile(): KvResult<ReaderChapter>

    /** Chapitre déjà connu (import précédent dans la session), sans redéclencher le sélecteur. */
    suspend fun getChapter(chapterId: String): ReaderChapter?

    /** Liste ordonnée des pages d'un chapitre local déjà importé — cf. [ReaderRepository.getPages]. */
    suspend fun getPages(chapterId: String): List<ChapterPage>

    /** Octets bruts (image déjà encodée PNG/JPEG) d'une page — décodage bitmap laissé à l'appelant. */
    suspend fun readPageBytes(chapterId: String, pageIndex: Int): KvResult<ByteArray>

    /** `true` si ce chapterId correspond à un fichier importé plutôt qu'à une extension/fixture. */
    fun isLocalChapter(chapterId: String): Boolean
}
