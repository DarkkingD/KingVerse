# 02 — Architecture Technique

## 1. Principes Architecturaux

KingVerse applique une **Clean Architecture** stricte combinée à **MVVM** pour la couche présentation, organisée en modules Gradle indépendants, sur une base **Kotlin Multiplatform (KMP)**.

```
┌─────────────────────────────────────────────┐
│                Presentation                  │  Compose UI, ViewModels, State
├─────────────────────────────────────────────┤
│                   Domain                     │  UseCases, Entités métier, Interfaces
├─────────────────────────────────────────────┤
│                    Data                      │  Repositories, DB, Réseau, Extensions
└─────────────────────────────────────────────┘
```

Règle de dépendance : les couches externes dépendent des couches internes, jamais l'inverse. Le `domain` ne connaît ni Compose, ni SQLDelight, ni Ktor.

## 2. Découpage en Modules Gradle

```
kingverse/
├── app-android/             # Point d'entrée Android
├── app-desktop/             # Point d'entrée Desktop (Compose Desktop)
├── core/
│   ├── core-common/         # Utilitaires, Result wrapper, dispatchers
│   ├── core-ui/             # Design system, composants partagés Compose
│   ├── core-network/        # Client Ktor, intercepteurs, gestion erreurs réseau
│   └── core-database/       # SQLDelight, migrations, DAO génériques
├── domain/
│   ├── domain-library/      # Use cases bibliothèque
│   ├── domain-reader/       # Use cases lecture
│   ├── domain-download/     # Use cases téléchargement
│   ├── domain-search/       # Use cases recherche
│   └── domain-extension/    # Use cases extensions
├── data/
│   ├── data-library/
│   ├── data-reader/
│   ├── data-download/
│   ├── data-search/
│   └── data-extension/      # Implémentation sandbox + chargement plugins
├── feature/
│   ├── feature-library/     # UI bibliothèque
│   ├── feature-reader/      # UI lecteur
│   ├── feature-search/      # UI recherche
│   ├── feature-downloads/   # UI gestion téléchargements
│   ├── feature-extensions/  # UI gestion extensions
│   └── feature-settings/
└── extension-sdk/           # SDK public pour développeurs d'extensions
```

Chaque `feature-*` ne dépend que de son `domain-*` correspondant et de `core-ui`. Aucune feature ne dépend directement d'une autre feature : la communication inter-features passe par la couche `domain` ou par un système de navigation découplé (voir §6).

## 3. Flux de Données (Unidirectional Data Flow)

```
UI Event → ViewModel → UseCase → Repository → (DB local | Source réseau/extension)
                                                          │
DB local ←──────────────────────── normalisation ────────┘
   │
   └─→ Flow<State> ──→ ViewModel (StateFlow) ──→ UI (recomposition)
```

- Toute lecture de données passe par un `Flow` réactif issu de SQLDelight, garantissant que l'UI reste synchronisée avec l'état local sans appel manuel de rafraîchissement.
- Le réseau (extensions) alimente la base locale ; l'UI ne lit **jamais** directement une extension. Cela garantit le offline-first et un point unique de vérité (Single Source of Truth).

## 4. Pattern Repository

```kotlin
interface MangaRepository {
    fun observeLibrary(): Flow<List<Manga>>
    suspend fun refreshSeries(sourceId: String, mangaId: String): Result<Manga>
    suspend fun addToLibrary(manga: Manga)
}

class MangaRepositoryImpl(
    private val localDataSource: MangaLocalDataSource,
    private val extensionGateway: ExtensionGateway
) : MangaRepository {
    override fun observeLibrary(): Flow<List<Manga>> =
        localDataSource.observeAll()

    override suspend fun refreshSeries(sourceId: String, mangaId: String): Result<Manga> =
        runCatching {
            val remote = extensionGateway.fetchManga(sourceId, mangaId)
            localDataSource.upsert(remote)
            remote
        }
}
```

## 5. Injection de Dépendances (Koin)

Koin est choisi pour sa compatibilité multiplateforme native (contrairement à Hilt, lié à Android/KSP). Chaque module Gradle expose un module Koin :

```kotlin
val libraryModule = module {
    single<MangaRepository> { MangaRepositoryImpl(get(), get()) }
    factory { GetLibraryUseCase(get()) }
    viewModel { LibraryViewModel(get(), get()) }
}
```

Les modules sont agrégés au démarrage de chaque application (`app-android`, `app-desktop`) via une fonction commune `initKoin()` définie dans `core-common`.

## 6. Navigation

Navigation déclarative basée sur une machine à états de routes partagée (`core-ui`), avec adaptateurs spécifiques :
- **Android** : intégration avec le système de back stack natif
- **Desktop** : gestion de fenêtre, panneaux redimensionnables (sidebar persistante)

```kotlin
sealed interface Route {
    data object Library : Route
    data class SeriesDetail(val mangaId: String) : Route
    data class Reader(val chapterId: String) : Route
    data object Search : Route
    data object Extensions : Route
    data object Settings : Route
}
```

## 7. Gestion de la Concurrence

- Toute opération I/O (réseau, disque, DB) s'exécute via `Dispatchers.IO` injecté (jamais codé en dur, pour faciliter les tests).
- Les `UseCase` exposent des `suspend fun` ou des `Flow`, jamais de callbacks.
- Un `SupervisorJob` par fonctionnalité critique (téléchargements, recherche multi-sources) évite qu'une erreur isolée n'annule les opérations parallèles soeurs.

## 8. Gestion des Erreurs

Wrapper `Result<T>` typé maison (`core-common`) distinguant :
- `NetworkError` (timeout, DNS, indisponibilité source)
- `ExtensionError` (plugin crashé, sandbox violée, API incompatible)
- `StorageError` (disque plein, permission refusée)
- `ParsingError` (réponse source malformée)

Chaque erreur remonte à l'UI sous forme d'état explicite (`UiState.Error(type, retry: () -> Unit)`), jamais d'exception non gérée.

## 9. Schéma Global des Couches et Dépendances

```
        app-android / app-desktop
                  │
         ┌────────┴────────┐
         │   feature-*      │  (Compose UI + ViewModel)
         └────────┬────────┘
                  │
         ┌────────┴────────┐
         │   domain-*       │  (UseCases, entités pures Kotlin)
         └────────┬────────┘
                  │
         ┌────────┴────────┐
         │    data-*        │  (Repository impl, DB, réseau, extensions)
         └────────┬────────┘
                  │
     ┌────────────┼────────────┐
core-database  core-network  data-extension (sandbox)
```

## 10. Contraintes Techniques Globales

- Aucune dépendance Android-only dans `domain` ou `data` (sauf `expect/actual` ciblé pour le stockage fichiers).
- Toute fonctionnalité testable unitairement sans émulateur (logique métier 100% pure Kotlin).
- Build Gradle modulaire avec compilation incrémentale (objectif : build complet < 90s sur CI).

## 11. Document Suivant

➡️ `03_UI_UX.md` — Spécifications UI/UX détaillées.
