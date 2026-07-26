package dev.kingverse.android

import android.content.Context
import android.util.Log
import dev.kingverse.core.common.initKoin
import dev.kingverse.core.database.AndroidContextHolder
import dev.kingverse.core.database.DatabaseDriverFactory
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.core.network.networkModule
import dev.kingverse.data.download.BackgroundDownloadScheduler
import dev.kingverse.data.download.WorkManagerDownloadScheduler
import dev.kingverse.data.download.downloadDataModule
import dev.kingverse.data.extension.AndroidManualExtensionLoader
import dev.kingverse.data.extension.ManualExtensionLoader
import dev.kingverse.data.extension.extensionDataModule
import dev.kingverse.data.library.libraryDataModule
import dev.kingverse.data.reader.readerDataModule
import dev.kingverse.data.search.searchDataModule
import dev.kingverse.domain.download.CleanupReadDownloadsUseCase
import dev.kingverse.domain.download.RecoverOrphanedDownloadsUseCase
import dev.kingverse.domain.library.CheckForNewChaptersUseCase
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.feature.downloads.downloadsFeatureModule
import dev.kingverse.feature.extensions.extensionsFeatureModule
import dev.kingverse.feature.library.libraryFeatureModule
import dev.kingverse.feature.reader.readerFeatureModule
import dev.kingverse.feature.search.searchFeatureModule
import dev.kingverse.feature.settings.settingsFeatureModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import org.koin.dsl.module

private const val TAG = "KoinBootstrap"

/**
 * Point d'initialisation Koin unique et idempotent, appelé à la fois par
 * [KingVerseApplication.onCreate] (chemin normal) et par [MainActivity.onCreate]
 * (filet de sécurité).
 *
 * Contexte : un crash au tout premier lancement (`IllegalStateException:
 * KoinApplication has not been started`, voir le README) a montré que
 * `android:name=".KingVerseApplication"` avait disparu du manifeste sans que
 * personne ne s'en aperçoive avant l'exécution réelle sur appareil — la
 * compilation ne détecte jamais ce genre d'erreur. Plutôt que de dépendre d'un
 * seul point d'entrée fragile, [MainActivity] vérifie désormais elle-même que
 * Koin est démarré avant d'afficher le moindre écran, et le démarre sinon.
 */
internal fun ensureKoinStarted(context: Context) {
    if (GlobalContext.getOrNull() != null) {
        return // déjà démarré (chemin normal : Application.onCreate() a fait son travail)
    }

    Log.w(
        TAG,
        "Koin n'était pas démarré à ce stade — probablement Application.onCreate() " +
            "qui n'a pas tourné (vérifier android:name dans AndroidManifest.xml). " +
            "Démarrage de secours depuis MainActivity.",
    )

    AndroidContextHolder.applicationContext = context.applicationContext

    val androidPlatformModule = module {
        single { DatabaseDriverFactory() }
        single { KingVerseDatabase(get<DatabaseDriverFactory>().createDriver()) }
        single<BackgroundDownloadScheduler> { WorkManagerDownloadScheduler() }
        single<ManualExtensionLoader> { AndroidManualExtensionLoader(get()) }
    }

    initKoin(
        platformModules = listOf(androidPlatformModule),
        featureModules = listOf(
            networkModule,
            libraryDataModule,
            libraryFeatureModule,
            readerDataModule,
            readerFeatureModule,
            extensionDataModule,
            extensionsFeatureModule,
            downloadDataModule,
            downloadsFeatureModule,
            settingsFeatureModule,
            searchDataModule,
            searchFeatureModule,
        ),
    )

    // Recouvrement au démarrage (05_Downloads.md §9) : toute tâche RUNNING orpheline
    // (arrêt brutal précédent) repasse en QUEUED puis reprend automatiquement — sans
    // attendre que l'utilisateur rouvre l'écran Téléchargements.
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        GlobalContext.get().get<RecoverOrphanedDownloadsUseCase>().invoke()

        // Nettoyage auto des téléchargements lus (US-D3, 05_Downloads.md) : un seul
        // passage au démarrage, avec la valeur de rétention actuellement réglée dans
        // Paramètres (voir ReadingSettings.cleanupAfterDays).
        val retentionDays = GlobalContext.get().get<ObserveReadingSettingsUseCase>()().first().cleanupAfterDays
        GlobalContext.get().get<CleanupReadDownloadsUseCase>().invoke(retentionDays)

        // Vérification des nouveaux chapitres (US-B3, 01_PRD.md) : un seul passage au
        // démarrage, best-effort par série — pas de vraie planification périodique
        // configurable ni de détection wifi-only/quota réseau (limite documentée,
        // nécessiterait un vrai scheduler par plateforme comme BackgroundDownloadScheduler).
        val checkForNewChapters = GlobalContext.get().get<CheckForNewChaptersUseCase>()
        GlobalContext.get().get<GetLibraryUseCase>()().first().forEach { entry ->
            checkForNewChapters(entry.manga.id, entry.manga.sourceId, entry.manga.remoteId)
        }
    }
}
