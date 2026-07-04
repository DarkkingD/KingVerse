package dev.kingverse.data.download

/**
 * Passerelle neutre vers la récupération réelle des pages d'un chapitre, du même
 * esprit que `ExtensionGateway` dans `data-library` (09_Security.md, 06_Extensions.md).
 * Aucune implémentation de source concrète ici — voir `FixtureDownloadPageSource` pour
 * la fixture utilisée tant que le sandbox d'extensions n'est pas branché (Phase 2,
 * `13_Roadmap.md` §3-4).
 */
interface DownloadPageSource {
    /** Télécharge une page individuelle. Ne lève jamais : erreurs remontées via le [Boolean]. */
    suspend fun downloadPage(sourceId: String, chapterId: String, pageIndex: Int): Boolean
}

/**
 * Fixture de développement : simule un téléchargement de page (latence + succès quasi
 * systématique) sans aucun accès réseau réel, à l'image de `FixtureChapterProvider`
 * dans `data-reader`. Remplacée par une implémentation réelle adossée au sandbox
 * d'extensions en Phase 2.
 */
class FixtureDownloadPageSource : DownloadPageSource {
    override suspend fun downloadPage(sourceId: String, chapterId: String, pageIndex: Int): Boolean {
        kotlinx.coroutines.delay(SIMULATED_WRITE_DELAY_MS)
        return true
    }

    private companion object {
        const val SIMULATED_WRITE_DELAY_MS = 30L
    }
}
