# KingVerse — Squelette Phase 0 + Phase 1 (Reader Engine)

Ce monorepo est généré à partir du cahier des charges fourni (`docs/00_Vision.md` à
`docs/14_Master_Prompt.md`). Il couvre désormais :

- **Phase 0** (`docs/13_Roadmap.md` §2) : *« Squelette d'application Android + Desktop
  qui compile et affiche un écran de bibliothèque vide »*
- **Phase 1** (`docs/13_Roadmap.md` §3) : *« Moteur du lecteur en mode page avec des
  fixtures locales »* — étendu ici aux deux modes (Page **et** Webtoon), conformément
  à `docs/04_Reader.md`.

## Ce qui est implémenté dans ce squelette

- **Structure Gradle multi-module** conforme à `docs/02_Architecture.md` §2 (toutes les
  couches : `core-*`, `domain-*`, `data-*`, `feature-*`, `app-android`, `app-desktop`,
  `extension-sdk`).
- **`core-common`** : wrapper d'erreur typé `KvResult`/`KvError`, `DispatcherProvider`,
  agrégateur Koin `initKoin()`.
- **`core-database`** : schéma SQLDelight complet conforme à `docs/07_Database.md`
  (`manga`, `manga_chapter`, `library_entry`, `reading_progress`, `collection`,
  `manga_tag`, `download_task`, `source`), drivers Android/Desktop.
- **Vertical slice complet de la feature Bibliothèque** (`domain-library` →
  `data-library` → `feature-library`) : entités, repository, use cases, ViewModel,
  écran Compose, modules Koin, **tests unitaires** sur les use cases.
- **`app-android`** et **`app-desktop`** : points d'entrée fonctionnels affichant
  l'écran de bibliothèque, partageant la même base SQLDelight.
- Modules `domain-reader`, `domain-download`, `domain-search`, `domain-extension`,
  leurs équivalents `data-*`/`feature-*`, `core-network` et `extension-sdk` sont
  créés comme **squelettes vides compilables**, prêts à être remplis en Phase 1
  (`docs/13_Roadmap.md` §3).

## Reader Engine (Phase 1, `docs/04_Reader.md`)

Vertical slice complet `domain-reader` → `data-reader` → `feature-reader` :

- **Domaine** : entités (`ChapterPage`, `ReaderChapter`, `ReadingProgress`,
  `ReadingSettings`), contrat `ReaderRepository`, et surtout
  `ComputePreloadWindowUseCase` — l'algorithme de fenêtre de préchargement glissante
  (§4 : priorité page courante > suivantes > précédentes, clamp aux bords, fenêtre
  configurable 1-5), **entièrement testé unitairement** (6 cas, y compris les bords de
  chapitre et la coercition des réglages).
- **Data** : `FixtureChapterProvider` (chapitre de démo à 12 pages, en attendant le
  sandbox d'extensions de Phase 2), `ReadingProgressLocalDataSource` (persistance réelle
  via SQLDelight, table `reading_progress`), `InMemoryPageLoader` (cycle de vie de
  statut par page + éviction LRU sur 4 pages simultanées, §10 — le décodage bitmap réel
  avec sous-échantillonnage sera branché en Phase 2 via un `expect/actual` par
  plateforme).
- **Feature** : `ReaderViewModel` orchestrant le préchargement à chaque changement de
  page et la sauvegarde de progression **débattue à 500ms** (§7, avec annulation du job
  précédent) ; `ReaderScreen` implémentant les deux modes de `04_Reader.md` §2 — Page
  (tap gauche/droite avec inversion automatique en RTL) et Webtoon (liste paresseuse,
  jamais de chargement complet en mémoire, §9) — ainsi que le placeholder d'erreur avec
  retry individuel par page (§9) et le message explicite pour un chapitre à 0 page.
- **Navigation** : `app-android` et `app-desktop` exposent un point d'entrée de
  démonstration (« Ouvrir le chapitre de démonstration » depuis la bibliothèque vide)
  qui bascule vers `Route.Reader`, jusqu'à ce que de vraies séries alimentent la
  bibliothèque en Phase 2.

## Système d'extensions (Phase 1, `docs/06_Extensions.md`)

Vertical slice complet `extension-sdk` → `domain-extension` → `data-extension` →
`feature-extensions` :

- **`extension-sdk`** : le contrat public exact de la spec — interface `ContentSource`,
  `SourceHttpClient`, modèles (`SearchResult`, `SeriesDetail`, `ChapterRef`, `PageRef`),
  `Permission`, `ExtensionManifest`. Module 100% Kotlin pur, sans dépendance vers le
  reste du monorepo (§4.3 : isolation), pour rester à terme extractible en template Gradle
  distinct destiné aux développeurs tiers (§9).
- **`domain-extension`** : deux règles pures **testées unitairement** — vérification de
  compatibilité de version d'API (`CheckApiVersionCompatibilityUseCase`, §3 et §7 : refus
  de chargement explicite plutôt qu'échec silencieux) et seuil de désactivation
  automatique après timeouts répétés (`ShouldAutoDisableUseCase`, §7 : ">5 appels
  consécutifs").
- **`data-extension`** : `PermissionGate` (rejette tout appel utilisant une permission non
  déclarée, §4.2, **testé unitairement**), `RateLimiter` (fenêtre glissante fixe par
  source, §5, **testé unitairement**), `HostSourceHttpClient` (façade réseau appliquant
  gating + rate-limiting avant tout fetch), `ExtensionRegistry` (seul composant à détenir
  une instance `ContentSource` vivante, §2), `ExtensionLoader` (cycle de chargement du §6,
  simplifié pour une extension bundlée en Phase 1 — pas de téléchargement de package ni
  vérification de signature), et surtout **`ReferenceContentSource`** : une implémentation
  complète et fonctionnelle du contrat `ContentSource` avec des données 100% fictives,
  qui prouve que l'interface est bien implémentable telle quelle par une extension tierce
  (§9 : *"Environnement de test local... simulant le host pour valider... conformité
  API"*).
- **`feature-extensions`** : écran listant les extensions installées avec leurs
  permissions déclarées, statut (Active/Désactivée/Erreur) et un interrupteur
  activer/désactiver.
- **Navigation** : bouton « Extensions » dans la barre du haut de la Bibliothèque.

Aucune donnée, URL ou logique issue d'un site tiers n'apparaît nulle part dans ce
module, conformément au préambule de `06_Extensions.md` — la responsabilité légale du
contenu fourni par une extension incombe entièrement à l'auteur de cette extension.

## Audit Build Engineering (corrections Gradle/AGP/Kotlin/Compose)

Un audit complet de configuration a été réalisé et corrigé. Résumé :

| # | Problème | Fichiers concernés | Correction |
|---|---|---|---|
| 1 | 13 modules déclaraient `androidTarget()` + un bloc `android {}` sans jamais appliquer le plugin Android Gradle → échec Gradle garanti (`Unresolved reference: android`) | `core-common`, `core-network`, `domain-library`, `domain-reader`, `domain-extension`, `domain-download`, `domain-search`, `data-download`, `data-search`, `extension-sdk`, `feature-downloads`, `feature-search`, `feature-settings` | Ajout de `alias(libs.plugins.androidLibrary)` |
| 2 | Aucun Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.properties`, `gradle-wrapper.jar`) → `./gradlew build` ne peut pas démarrer | racine du projet | Wrapper complet régénéré, Gradle **8.9** (compatible AGP 8.7.2 qui exige Gradle ≥8.7, et Kotlin 2.1.0 qui supporte jusqu'à Gradle 8.10) |
| 3 | `AndroidManifest.xml` référence `@mipmap/ic_launcher` sans aucune ressource mipmap → échec AAPT2 (resource linking) | `app-android/src/main/res/mipmap-*` | 5 densités (`mdpi` à `xxxhdpi`) régénérées depuis `assets/logo/kingverse_icon_1024.png`, + `roundIcon` |
| 4 | Aucun `jvmToolchain` déclaré nulle part → risque de "Inconsistent JVM-target compatibility" entre Kotlin et AGP | tous les modules (23) | `kotlin { jvmToolchain(21) }` + `android { compileOptions { source/targetCompatibility = VERSION_21 } }` partout, de façon homogène |
| 5 | `buildFeatures { compose = true }` absent sur les modules Android-library utilisant Compose (seul `app-android` l'avait) | `core-ui`, `feature-library`, `feature-reader`, `feature-extensions` | Ajouté explicitement (recommandation officielle JetBrains/Google, même si souvent auto-configuré) |
| 6 | Dépendance `koin-compose-viewmodel` déclarée mais jamais utilisée (`koinViewModel()` n'apparaît nulle part, le projet utilise un pattern ViewModel maison) | `feature-library`, `libs.versions.toml` | Supprimée du module et du catalogue |
| 7 | `ktor-client-core` présent dans le catalogue mais jamais câblé dans `core-network`, dont c'est pourtant la raison d'être | `core-network` | `implementation(libs.ktor.client.core)` ajouté |
| 8 | `allprojects { apply ktlint/detekt }` appliquait ces plugins au projet racine lui-même, qui n'a aucun plugin Kotlin/Android | `build.gradle.kts` (racine) | Remplacé par `subprojects { ... }` |

**Compatibilité de versions vérifiée (recherche officielle JetBrains/Google, pas de supposition) :**
- Kotlin 2.1.0 + Compose Multiplatform 1.7.1 : compatibles sans contrainte d'alignement strict (CMP ≥1.6.10 + Kotlin ≥1.7.10 suffit).
- AGP 8.7.x exige Gradle ≥8.7 ; Kotlin 2.1.0 supporte Gradle jusqu'à 8.10 → **Gradle 8.9 retenu**.
- SQLDelight 2.0.2 : outil de génération de code indépendant du compilateur Kotlin, aucune incompatibilité connue avec Kotlin 2.1.0.

**Risques résiduels / prochaines vérifications recommandées :**
- Le `gradle-wrapper.jar` a été récupéré depuis le dépôt public `gradle/gradle` (tag `v8.9.0`) faute d'accès réseau vers `services.gradle.org` dans cet environnement — à revalider avec un `./gradlew --version` après clonage.
- Aucun test de compilation réelle (`./gradlew build`) n'a pu être exécuté ici (pas d'accès Maven/Google en sandbox) : à valider en priorité à l'ouverture du projet.
- `detekt` 1.23.7 n'a pas été testé sur la syntaxe Kotlin 2.1 la plus récente du projet ; en cas d'échec d'analyse statique (pas de compilation), envisager de monter la version detekt.
- Les modules stub (`domain-download`, `data-search`, etc.) compilent mais sont vides : c'est un état attendu de Phase 0/1, pas un bug.

## Audit sourceSets & expect/actual

Un deuxième audit ciblé, indépendant du précédent, a porté spécifiquement sur la
correspondance entre les cibles KMP déclarées (`androidTarget()`, `jvm("desktop")`) et
les dossiers `src/*` réellement présents sur disque, ainsi que sur la stricte
correspondance des signatures `expect`/`actual`. **3 bugs supplémentaires trouvés**,
tous auraient empêché la compilation ou produit un module vide de façon silencieuse :

| # | Problème | Fichiers concernés | Correction |
|---|---|---|---|
| 1 | `expect class DatabaseDriverFactory` sans constructeur (implicite, 0 argument) mais `actual class` Android déclarant un constructeur `(context: Context)` → violation stricte de la règle d'appariement Kotlin `expect`/`actual` (les constructeurs doivent correspondre exactement) | `core-database` (`DatabaseDriverFactory.android.kt`), `app-android` (`KingVerseApplication.kt`) | Constructeur Android ramené à zéro argument ; `Context` injecté via un `AndroidContextHolder` interne à `androidMain`, renseigné dans `Application.onCreate()` avant toute résolution Koin |
| 2 | `app-desktop` déclare `jvm("desktop")` (donc source set `desktopMain`) mais tout le code source vivait physiquement dans `src/jvmMain/` → dossier silencieusement ignoré par Gradle, `MainKt` introuvable au lancement | `app-desktop` | `src/jvmMain` renommé en `src/desktopMain` |
| 3 | `app-android` appliquait le plugin Kotlin Multiplatform avec `androidTarget()` et `val androidMain by getting`, alors que **tous** ses fichiers (`MainActivity.kt`, `AndroidManifest.xml`, `res/`) vivaient dans `src/main/` (convention Android classique) → manifeste et sources introuvables. Convention officielle (kotlinlang.org, *"Recommended Kotlin Multiplatform project structure"*) : le module d'application finale n'est **pas** un module KMP, il dépend des modules KMP partagés comme de simples librairies | `app-android` | Remplacement de `kotlinMultiplatform`+`androidTarget()` par les plugins classiques `androidApplication`+`kotlinAndroid` (ajouté au catalogue), dépendances migrées vers un bloc `dependencies {}` standard. Aucun fichier déplacé : `src/main/` était déjà la bonne convention |

**Vérification finale** : script d'audit comparant, pour les 23 modules, les cibles
déclarées dans chaque `build.gradle.kts` aux dossiers `src/*` réellement présents —
**0 anomalie restante**. Équilibrage des accolades vérifié sur tous les fichiers Gradle
modifiés par les corrections automatiques — aucune corruption de syntaxe.

**Pourquoi ces bugs n'avaient pas été détectés lors de l'audit Gradle précédent** :
l'audit précédent portait sur la présence des plugins et la cohérence des versions,
pas sur la correspondance dossier-par-dossier avec les cibles déclarées ni sur les
signatures `expect`/`actual` — d'où la nécessité de ce second passage dédié.

## Adoption de la base réelle compilée (KingVerse2) + Système de téléchargement

**Contexte** : le fichier fourni `KingVerse2.zip` contenait un build Android réellement
exécuté (`.gradle/8.9`, `app-android-debug.apk`, plusieurs `.aar` générés). Comparaison
fichier par fichier avec mon dernier livrable : mêmes 78 fichiers source, mais 7 d'entre
eux avaient été corrigés par un vrai compilateur — des bugs que mon audit statique
n'avait pas pu détecter :

| Fichier | Correction réelle |
|---|---|
| `MainActivity.kt`, `Main.kt` (desktop) | Import manquant `androidx.compose.runtime.getValue` (nécessaire pour la délégation `by remember { mutableStateOf(...) }`) |
| `DatabaseDriverFactory.android.kt` | `AndroidContextHolder` passé de `internal` à public — `internal` est privé au *module* Gradle, inaccessible depuis `app-android` |
| `DatabaseDriverFactory.desktop.kt` | Chemin de package corrigé : `app.cash.sqldelight.driver.sqlite` → `app.cash.sqldelight.driver.jdbc.sqlite` |
| `InMemoryPageLoader.kt` | `pageStates`/`PageKey` harmonisés en `internal` (erreur "public property exposes private type") |
| `ExtensionsScreen.kt`, `LibraryScreen.kt` | `@OptIn(ExperimentalMaterial3Api::class)` ajouté (API Material3 marquée expérimentale) |

Cette version a également révélé que le projet réel tourne désormais en **JDK 21**
partout (`jvmToolchain(21)` + override global via `plugins.withType<JavaBasePlugin>`
dans le `build.gradle.kts` racine), et utilise `activity-compose:1.9.3` (encore plus
conservateur que ma recommandation précédente) — **ces choix ont été conservés tels
quels**, conformément à la consigne de ne plus modifier l'architecture globale sans
raison technique majeure.

**Niveau du projet vs `13_Roadmap.md`** :
- ✅ Phase 0 (Fondations) : terminée, confirmée par un vrai APK.
- 🟡 Phase 1 (Core MVP) : Reader Engine ✅, extension de référence ✅, bibliothèque
  basique ✅, mais **système de téléchargement manquant** — livrable explicite de
  Phase 1 (*"application utilisable en lecture/bibliothèque/téléchargement"*).

**Développement de la Phase 1 manquante** : vertical slice complet
`domain-download` → `data-download` → `feature-downloads`, suivant `05_Downloads.md` :

- **Domaine** : `DownloadTask`/`DownloadStatus`/`DownloadError` (modèle exact du §2),
  `DownloadRepository`, et deux règles pures **testées unitairement** —
  `ComputeRetryDelayUseCase` (backoff exponentiel, 3 tentatives max, §4.3) et
  `RecoverOrphanedTasksUseCase` (tâches `RUNNING` orphelines → `QUEUED` au redémarrage,
  §9).
- **Data** : nouvelles requêtes SQLDelight sur `download_task` (colonnes `manga_id`/
  `source_id` ajoutées pour éviter une jointure à chaque lecture), `DownloadWorker`
  (parallélisme = 2 téléchargements simultanés par défaut §3, retry par page avec
  backoff, reprise au niveau de la page et non du chapitre entier §5),
  `FixtureDownloadPageSource` (simulation, même esprit que `FixtureChapterProvider`
  côté lecteur, en attendant le sandbox d'extensions réel).
- **Feature** : écran file d'attente avec barre de progression, pause/reprise/
  annulation par tâche.
- **Navigation** : nouvelle route `Route.Downloads`, bouton « Téléchargements » dans la
  bibliothèque, plus un déclencheur de démonstration (« Télécharger le chapitre de
  démonstration ») cohérent avec celui déjà existant pour le lecteur.

**Ce qui reste hors périmètre Phase 1** (documenté explicitement dans le code, pas
improvisé) : persistance `WorkManager` sur Android et isolation par processus sur
Desktop (renforcements de robustesse prévus Phases 3-4, §5-6 de la roadmap),
réordonnancement manuel par glisser-déposer, contraintes réseau (wifi uniquement,
throttling).

**Faux positif d'audit noté et non corrigé** : mon script d'audit exhaustif signale
`kotlinx.coroutines` comme "non couvert" dans `app-desktop`, `feature-reader`,
`feature-downloads`, `feature-extensions`, `feature-library` — c'est un faux positif
confirmé par le build réel : `compose.runtime` expose `CoroutineScope`/`Flow` dans sa
propre API publique (ex. `rememberCoroutineScope()`), rendant `kotlinx-coroutines-core`
transitivement disponible sans déclaration explicite. Les deux nouveaux modules non-UI
(`domain-download`, `data-download`) le déclarent malgré tout explicitement, n'ayant
pas ce filet de sécurité.

## Bibliothèque complète : Collections & Tags (fin de Phase 1)

Dernier morceau manquant du livrable Phase 1 (*"Bibliothèque locale complète (ajout,
favoris, tags, collections)"*, `13_Roadmap.md` §3, US-B2 de `01_PRD.md`) :

- **Domaine** : `Collection`/`Tag`, contrat `CollectionRepository` (séparé de
  `MangaRepository` — responsabilité unique, `12_Coding_Standards.md` §3), UseCases
  pour créer/supprimer une collection, y ajouter/retirer une série, et gérer les tags
  d'une série. Règle de validation du nom de tag (trim + rejet des chaînes vides)
  **testée unitairement**.
- **Data** : nouvelles requêtes SQLDelight sur `collection`, `collection_manga_cross_ref`,
  `manga_tag`, `manga_tag_cross_ref` (tables déjà présentes depuis la Phase 0, jamais
  exploitées jusqu'ici) ; `CollectionRepositoryImpl` complet.
- **Feature** : écran Collections (liste, création, détail avec ajout de la série de
  démonstration) ; la Bibliothèque expose désormais un bouton « Ajouter la série de
  démonstration à la bibliothèque » — jusqu'ici elle ne pouvait jamais sortir de son
  état vide, faute de flux de recherche réel.

**Phase 1 est maintenant complète sur les 4 piliers de son livrable** : lecture,
bibliothèque (avec collections/tags), téléchargement, extension de référence.

## Amorce de Phase 2 : vérification de signature des extensions

Note de gouvernance : `13_Roadmap.md` §8 précise que *"chaque phase ne démarre que
lorsque les livrables de la précédente respectent les KPIs... validés par une revue
d'équipe formelle"* — la Phase 2 ne devrait donc pas démarrer formellement sans cette
validation. Ce qui suit est une avance ciblée sur un item bien délimité de la Phase 2
(`09_Security.md` §4), pas un basculement complet.

**Vérification cryptographique réelle** (RSA/SHA-256, pas une fixture simulée) :
- `data-extension/PackageSignatureVerifier` utilise directement `java.security.*` en
  `commonMain` — sans `expect`/`actual` — car ce projet ne cible que des plateformes
  JVM (Android + Desktop) : `Signature`, `KeyFactory` et `java.util.Base64` sont
  disponibles nativement sur les deux, aucune indirection multiplateforme nécessaire.
  **Testé avec de vraies paires de clés RSA générées à la volée** (signature valide,
  contenu altéré, mauvaise clé, Base64 malformé — fail-safe par défaut).
- `domain-extension/VerifyUpdateKeyPinningUseCase` implémente la règle TOFU (*Trust On
  First Use*) exacte de `09_Security.md` §4 : *"les mises à jour doivent être signées
  par la même clé que la version initialement installée"* — **testée unitairement**
  (première installation, mise à jour légitime, changement de clé rejeté même si
  cryptographiquement valide).
- `ExtensionLoader.installFromRepository(...)` assemble le pipeline complet décrit en
  `06_Extensions.md` §6, prêt à être appelé dès que le dépôt d'extensions existera —
  le téléchargement du package lui-même reste hors périmètre (cette méthode part
  d'octets déjà reçus). `loadBundledReferenceExtension()` reste inchangée : l'extension
  de référence, intégrée à l'application, n'a pas besoin de vérification de signature.

**Ce qui reste explicitement hors périmètre** : le dépôt d'extensions lui-même
(catalogue, téléchargement de packages), l'isolation par classloader dédié (§4.1), et
la persistance de l'empreinte de clé épinglée en base (actuellement un paramètre de
méthode — la table `source` devra être étendue quand le flux d'installation réel
existera).

## Correction critique : `expect`/`actual` en conflit dans `data-download`

Bug signalé par un vrai build local (`Overload resolution ambiguity between
candidates: actual fun currentTimeMillis()...`), diagnostiqué avec précision : lors de
la création de `data-download`, les dossiers `androidMain`/`desktopMain` avaient été
créés **à l'intérieur** de `commonMain` au lieu d'être des dossiers frères, à cause
d'une commande shell exécutée depuis le mauvais répertoire de travail :

- Chemin erroné : `data-download/src/commonMain/kotlin/.../download/src/androidMain/...`
- Chemin correct : `data-download/src/androidMain/...`

Conséquence : le compilateur Kotlin traitait **les deux** implémentations `actual fun
currentTimeMillis()` (Android et Desktop) comme faisant partie du code commun,
provoquant une ambiguïté de résolution de surcharge à chaque appel.

C'est exactement le même type d'erreur que celle trouvée et corrigée pour
`data-extension` plus tôt dans le projet — mais je n'avais pas revérifié
`data-download` après coup. **Correction** : les deux fichiers `CurrentTimeMillis.*.kt`
déplacés vers leurs bons emplacements, arborescence fantôme supprimée. Un balayage
complet du reste du monorepo (recherche de tout dossier `src` imbriqué dans un autre
`src`, et de tout chemin `dev/kingverse` dupliqué) confirme qu'aucune autre occurrence
de ce type d'erreur ne subsiste ailleurs dans le projet.

## Découplage Android / Desktop — réduire le risque de contamination croisée

Suite au bug `data-download` (voir section précédente), un principe technique
important à clarifier : Gradle/KMP compile **déjà** Android et Desktop comme des
tâches séparées (`compileDebugKotlinAndroid` vs `compileKotlinDesktop`) — un bug
purement localisé dans `androidMain` ne casse normalement pas Desktop, et
réciproquement. Le vrai risque, démontré par le bug précédent, c'est qu'une erreur de
placement de fichier **pollue `commonMain`** (le code partagé par les deux
plateformes) : dans ce cas précis, les deux échouent ensemble.

Deux actions pour réduire structurellement ce risque, sans rien changer à
l'architecture Clean Architecture / MVVM :

**1. Élimination des `expect`/`actual` superflus.** Ce projet ne cible que des
plateformes JVM (Android + Desktop), et `java.lang.System.currentTimeMillis()` est
disponible nativement dans `commonMain` pour les deux — aucune indirection
`expect`/`actual` n'était réellement nécessaire pour un simple horodatage. **4 paires
`expect`/`actual` supprimées** (8 fichiers, dans `data-library`, `data-extension`,
`data-download`, `feature-reader`), remplacées par des appels directs à
`System.currentTimeMillis()`. Il ne reste plus qu'**un seul** couple `expect`/`actual`
dans tout le projet — `DatabaseDriverFactory` — qui est le seul cas où Android et
Desktop ont *réellement* besoin d'implémentations différentes (driver SQLDelight +
Context vs fichier JDBC). Moins de paires `expect`/`actual` = moins d'endroits où une
erreur de placement de dossier peut silencieusement contaminer `commonMain`.

**2. `scripts/verify-project-structure.sh`** : script de vérification structurelle
ajouté **dans le projet lui-même** (pas seulement dans mon audit ponctuel), à lancer
avant tout `./gradlew build` — en particulier après avoir créé un nouveau module ou un
nouveau fichier `expect`/`actual` :

```bash
sh scripts/verify-project-structure.sh
```

Il vérifie en quelques secondes, sans lancer Gradle : les sourceSets imbriqués (la
classe exacte du bug `data-download`), les chemins de package dupliqués, la présence
du plugin Android partout où `androidTarget()` est déclaré, l'équilibrage des
accolades, et la cohérence structure-déclarée vs disque. Code de sortie 0/1,
utilisable tel quel en CI. **Testé** : j'ai délibérément réintroduit le bug corrigé
pour confirmer que le script le détecte bien avant de le livrer.

## L'APK s'installe mais crashe au lancement — comment le diagnostiquer

Contrairement aux erreurs précédentes (échecs de compilation), un crash **après**
installation réussie signifie que le code compile et s'exécute, mais qu'une exception
survient au runtime — le type d'erreur que je ne peux pas deviner sans le message
exact : le même symptôme (« l'application s'est arrêtée ») peut avoir des dizaines de
causes différentes (Koin, base de données, Compose...).

**Pour récupérer le message précis** (indispensable pour un vrai diagnostic) :

1. Dans Android Studio, ouvre l'onglet **Logcat** (en bas de la fenêtre).
2. Relance l'application sur ton appareil/émulateur.
3. Dans la barre de recherche de Logcat, tape `KingVerseApplication` **ou**
   `FATAL EXCEPTION` pour filtrer directement le message qui compte.
4. Copie-colle le bloc complet (la ligne `FATAL EXCEPTION: main` et toute la pile
   d'appels juste en dessous, souvent 10-20 lignes) — c'est ce bloc qui permet un
   diagnostic exact plutôt qu'une hypothèse.

**Ce que j'ai déjà fait en attendant** : `KingVerseApplication.onCreate()`
(l'initialisation Koin + base de données, la partie qui s'exécute avant même que le
premier écran s'affiche) est maintenant enveloppée dans un bloc `try/catch` qui logue
l'exception complète sous le tag `KingVerseApplication` avant de la relancer — donc
si le crash vient de là, le message sera immédiatement visible en filtrant ce tag,
sans avoir à chercher dans tout le flux Logcat.

**Vérifié et écarté comme cause probable** : le schéma SQL (8 fichiers `.sq`,
relu intégralement) est syntaxiquement valide, aucune anomalie trouvée.

## Correction critique : crash au lancement (`ExtensionGateway` jamais fourni à Koin)

Bug signalé : l'APK s'ouvre puis se ferme immédiatement (*"l'app a cessé de
fonctionner"*). Diagnostic par audit du graphe de dépendances Koin (pas de logcat
disponible ici, donc analyse statique rigoureuse de chaque `single`/`factory` contre
chaque constructeur) :

`MangaRepositoryImpl` exige un `ExtensionGateway` dans son constructeur, mais **aucun
module Koin ne le fournissait** — le commentaire du code disait *"lié par
`data-extension` (Phase 2)"*, mais ce câblage n'avait en réalité jamais été fait.
Résultat : dès que l'écran Bibliothèque (le tout premier écran affiché) déclenche la
résolution de `MangaRepository` via Koin, `NoDefinitionFoundException` — crash
immédiat, cohérent avec le symptôme rapporté.

**Correction** : `FixtureExtensionGateway`, une implémentation de secours qui échoue
explicitement si jamais elle était appelée (`refreshSeries()` n'est utilisée nulle
part dans le flux UI actuel), enregistrée dans `libraryDataModule`. Le graphe Koin est
désormais entièrement résolvable.

**Durcissement** : le script `scripts/verify-project-structure.sh` (ajouté au tour
précédent) intègre maintenant une **6ᵉ vérification** : une analyse heuristique du
graphe Koin qui compare, pour chaque classe instanciée dans un module (`single { X(...) }`),
les types de paramètres de son constructeur aux types réellement fournis ailleurs. Ce
n'est pas un vérificateur de types complet (c'est de l'analyse texte, pas un vrai
compilateur), mais il détecte précisément la classe de bug qui vient de causer ce
crash. **Testé rigoureusement** : ma première version avait un bug de regex (les
parenthèses imbriquées de `get()` cassaient la capture des arguments) qui produisait
un faux négatif — je l'ai détecté en réintroduisant délibérément le bug corrigé et en
constatant que le script ne le voyait pas, corrigé le script avec un vrai comptage de
profondeur de parenthèses, puis reconfirmé sur le même test qu'il le détecte
maintenant correctement, avant de le livrer.

## Correction critique #2 : crash au lancement (`KoinApplication has not been started`)

Bug signalé avec un **vrai logcat complet** cette fois — bien plus efficace qu'une
analyse statique seule :

```
java.lang.IllegalStateException: KoinApplication has not been started
	at org.koin.core.context.GlobalContext.get(GlobalContext.kt:36)
	at dev.kingverse.android.MainActivityKt.KingVerseNavHost(MainActivity.kt:211)
```

Diagnostic : `android:name=".KingVerseApplication"` avait disparu de
`AndroidManifest.xml` — exactement le même correctif que j'avais déjà appliqué lors
d'un round précédent (voir plus haut), mais réintroduit d'une manière ou d'une autre
avant ce build. Conséquence : Android instancie l'`Application` par défaut au lieu de
`KingVerseApplication`, donc `onCreate()` (et `initKoin(...)` avec) ne s'exécute
jamais — premier écran affiché, premier accès à Koin, crash immédiat.

**Deux corrections, pas une seule**, pour que ce type de régression — invisible à la
compilation — ne puisse plus reproduire ce crash :

1. **Filet de sécurité runtime** : la logique d'initialisation Koin est désormais
   factorisée dans `ensureKoinStarted()` (`KoinBootstrap.kt`), idempotente (vérifie
   `GlobalContext.getOrNull()` avant d'agir). `KingVerseApplication.onCreate()`
   l'appelle normalement, et **`MainActivity.onCreate()` l'appelle aussi**, avant tout
   `setContent {}`. Si jamais `Application.onCreate()` ne tourne pas pour une raison
   quelconque, l'app démarre quand même au lieu de planter — avec un simple
   avertissement dans Logcat plutôt qu'un crash.
2. **Détection statique** : le script `scripts/verify-project-structure.sh` a une
   **7ᵉ vérification** : il repère toute classe étendant `Application` et vérifie
   qu'elle est bien déclarée via `android:name` dans le manifeste. **Testé** en
   réintroduisant délibérément la régression exacte : code de sortie 1 avec le bug,
   message d'erreur explicite citant la conséquence réelle déjà observée, 0 une fois
   restauré.

## Adaptation Desktop (Phase 2, `03_UI_UX.md` §4)

Vérification préalable : comparaison systématique d'`app-android`/`app-desktop`
(routes gérées, callbacks câblés, dépendances de module) — **aucune dérive** entre les
deux plateformes malgré plusieurs rounds de correction appliqués isolément à Android
lors des crashs précédents.

Desktop reproduisait jusqu'ici exactement l'interface mobile (barre du haut avec
boutons de navigation). Deux améliorations concrètes de `03_UI_UX.md` §4 :

- **Sidebar de navigation persistante** (`NavigationRail` de Material3) : Bibliothèque,
  Collections, Téléchargements, Extensions toujours visibles sur la gauche. Les
  boutons de navigation redondants de la barre du haut sont masqués sur Desktop via
  un nouveau paramètre `showTopBarActions: Boolean = true` sur `LibraryScreen`
  (Android inchangé, `false` uniquement passé depuis `app-desktop`).
- **Raccourcis clavier du lecteur** : `←`/`→` page précédente/suivante, `Espace` page
  suivante, `Échap` retour à la bibliothèque. Implémentés via
  `Modifier.onPreviewKeyEvent` sur un composable racine avec focus explicite
  (`FocusRequester`) — le pattern confirmé par la documentation officielle
  kotlinlang.org pour les raccourcis "à l'échelle de la fenêtre" en Compose
  Multiplatform. `Ctrl+F` (recherche) est omis : `feature-search` n'existe pas encore.

**Dépendances Compose explicitées** dans `app-desktop` (`runtime`, `foundation`, `ui`,
`material3`, `materialIconsExtended`) plutôt que de compter sur leur disponibilité
transitive via `compose.desktop.currentOs` — devenu réellement nécessaire avec
`NavigationRail`/`Icon` (material3) et les icônes du pack étendu (`LibraryBooks`,
`Extension`, `CloudDownload`, `Collections`, absentes du set de base).

## Correction critique #3 : échec de compilation Desktop + navigation retour impossible

**Bug #1 (Desktop, bloquant)** :
```
Cannot access 'val RowColumnParentData?.weight: Float': it is internal in file.
```
`import androidx.compose.foundation.layout.weight` était erroné : `weight` n'est pas
une fonction top-level, mais une extension membre de `RowScope`/`ColumnScope`,
résolue automatiquement à l'intérieur d'un `Row {}`/`Column {}` sans le moindre
import. Cet import fautif faisait résoudre le compilateur vers une propriété interne
homonyme du package `androidx.compose.foundation.layout`. **Import supprimé.**

**Bug #2 (Android + Desktop)** : aucun bouton retour n'existait sur les écrans
Extensions, Téléchargements, Collections et Lecteur, et le bouton système Android
n'était jamais intercepté (aucune pile de navigation native utilisée, ce hand-rolled
`Route` state n'ayant rien à dépiler par défaut) — le bouton retour fermait donc
directement l'application plutôt que de revenir à la Bibliothèque.

**Corrections** :
- `navigationIcon` (flèche retour) ajoutée aux `TopAppBar` d'Extensions,
  Téléchargements et Collections, via un nouveau paramètre `onBack: () -> Unit = {}`
  sur chaque écran.
- `CollectionsScreen` a un comportement contextuel : depuis la liste des collections,
  retour à la Bibliothèque ; depuis le détail d'une collection, retour à la liste
  (l'événement `CollectionsEvent.BackToList` existait déjà côté ViewModel mais
  n'était câblé à aucun bouton — trouvé en même temps).
- `ReaderScreen` (lecture plein écran, sans barre de navigation) : petit bouton retour
  semi-transparent superposé en haut à gauche.
- **`BackHandler` ajouté dans `MainActivity.kt`** (`androidx.activity.compose.BackHandler`,
  déjà disponible via `activity-compose`) : le bouton/geste retour système Android
  ramène désormais à la Bibliothèque depuis n'importe quel écran, au lieu de fermer
  l'application.
- `onBack` câblé de façon identique dans `Main.kt` (Desktop), en complément du
  raccourci `Échap` déjà existant.

Vérifié : `Icons.Filled.ArrowBack` fait partie de `material-icons-core`, inclus
automatiquement avec `material3` — aucune dépendance supplémentaire nécessaire dans
les 4 modules concernés (confirmé par recherche, pas supposé).

## Écran Paramètres (`feature-settings`)

Dernier module vide du monorepo comblé. `ReadingSettings` existait côté domaine
depuis la Phase 1 (mode, sens, ajustement, double page, filtre couleur, préchargement)
mais n'était jamais éditable : le lecteur utilisait toujours les valeurs par défaut
codées en dur.

- **Schéma** : nouvelle table `reader_settings` (une seule ligne `'default'`, pas
  encore de profils multiples) — persistée dans la même base SQLDelight partagée
  Android/Desktop (US-F2, `01_PRD.md` : *"mêmes réglages"* sur les deux plateformes).
- **Domaine** : `ReaderSettingsRepository`, `ObserveReadingSettingsUseCase`,
  `UpdateReadingSettingsUseCase` — ajoutés à `domain-reader` (`ReadingSettings` y vit
  déjà).
- **`ReaderViewModel` modifié** : observe désormais réactivement les paramètres
  persistés au lieu d'un `ReadingSettings()` par défaut figé — un changement de mode
  Page/Webtoon ou de sens de lecture depuis l'écran Paramètres s'applique
  **immédiatement** à une lecture déjà en cours, sans redémarrer le chapitre.
- **UI** : réglages par groupes de choix (`FilterChip`), accessible depuis la
  Bibliothèque (bouton "Paramètres" sur Android, entrée de sidebar dédiée sur Desktop).

**Incident détecté et corrigé pendant ce round** : une édition programmatique de
`ReaderViewModel.kt` a accidentellement dupliqué toute la fin du fichier (90 lignes en
double) — détecté immédiatement par le contrôle #4 du script de vérification
(équilibrage des accolades, 39 `{` vs 40 `}`), corrigé avant livraison plutôt que
découvert au moment de la compilation.

## Correction critique #4 : `SQLiteException` — table `reader_settings` manquante après mise à jour

Bug réel de versioning SQLDelight, distinct des précédents : ajouter une nouvelle
table à un fichier `.sq` ne la crée que sur une **nouvelle installation** (schéma créé
d'un bloc via `Schema.create()`). Sur un appareil ayant déjà une base existante d'une
version antérieure de l'app, la table `reader_settings` n'était jamais créée —
`SQLiteException: no such table: reader_settings` au premier accès à l'écran
Paramètres.

**Corrections** (vérifiées contre la documentation officielle SQLDelight 2.0.2, pas
supposées) :
1. **`core/core-database/src/commonMain/sqldelight/migrations/1.sqm`** — fichier de
   migration v1→v2, dans le dossier `migrations/` **frère** du dossier de package
   (convention officielle, pas imbriqué dedans). Contient exactement le même
   `CREATE TABLE reader_settings` + la ligne par défaut. `AndroidSqliteDriver` applique
   cette migration **automatiquement** dès qu'il détecte une base existante à une
   version antérieure — aucun code supplémentaire nécessaire dans
   `DatabaseDriverFactory.android.kt`.
2. **`INSERT OR IGNORE`** ajouté à la fois dans `ReaderSettings.sq` (nouvelles
   installations) et `1.sqm` (mises à jour), pour que `selectDefault` ne retourne
   jamais aucune ligne.
3. **`docs/07_Database.md`** mis à jour : nouvelle section §3.9 documentant
   `reader_settings`, et §5 (Stratégie de Migration) référence désormais ce cas réel
   comme exemple concret.

**Precision technique notée en vérifiant le code existant** : ce bug ne concernait que
**Android**. Le driver Desktop (`JdbcSqliteDriver.IN_MEMORY`) recrée une base fraîche
en mémoire à chaque lancement — jamais de fichier persisté à faire migrer, donc jamais
affecté par ce type de problème (au prix, déjà documenté séparément, de ne rien
persister entre deux lancements sur Desktop).

## Ce qui n'est volontairement PAS implémenté ici

- Toute implémentation concrète de source/extension (scraping d'un site nommé) :
  exclu du périmètre cœur, voir `docs/00_Vision.md` §8 et `docs/14_Master_Prompt.md` §4.
- L'isolation réelle par classloader dédié ou processus séparé (§4.1) : le sandbox
  actuel applique le permission gating et le rate-limiting, mais pas encore l'isolation
  mémoire/processus complète.
- Le dépôt d'extensions tiers, le téléchargement de packages et la vérification de
  signature (§6, §8) : Phase 1 ne charge qu'une extension bundlée en mémoire.
- Le décodage bitmap réel avec sous-échantillonnage, prévu Phase 2 — le `PageLoader`
  actuel gère le cycle de vie et l'éviction LRU mais simule le fetch.
- La file de téléchargement avancée et la synchronisation cloud (`SyncProvider`),
  prévues Phases 2 et 4 respectivement.

## Démarrer

Ce projet nécessite Android Studio (ou IntelliJ + plugin Android) avec le SDK Android
35 installé, le JDK 17+, et une connexion réseau pour la résolution des dépendances
Gradle (non disponible dans l'environnement où ce squelette a été généré, donc le
build n'a pas pu être vérifié de bout en bout ici — à valider à l'import du projet).

```bash
./gradlew :app-desktop:run        # lance la version Desktop
./gradlew :app-android:assembleDebug   # build l'APK Android
./gradlew test                    # exécute les tests unitaires (domain-library inclus)
```

## Prochaine étape recommandée

Suivre `docs/13_Roadmap.md` §3 (Phase 1) : implémenter le moteur du lecteur en mode
page avec des fixtures locales, compléter la bibliothèque (tags, collections), et
créer l'extension de référence interne validant le contrat d'API (`docs/06_Extensions.md`).
