# 06 — Extension System (Plugins)

## ⚠️ Préambule

Ce document décrit une **architecture technique générique** de système de plugins (chargement, sandboxing, API contractuelle, versioning). Il ne contient, et ne doit jamais contenir, de liste de sources de contenu, d'URLs spécifiques, ni de logique de contournement de protections techniques d'un site tiers. La responsabilité légale du contenu fourni par une extension incombe entièrement à l'auteur de cette extension, conformément à la note de `00_Vision.md` (§8).

## 1. Objectifs du Module

Fournir un mécanisme permettant à du code tiers (non maintenu par l'équipe cœur de KingVerse) d'alimenter l'application en métadonnées et contenus, **sans compromettre la stabilité, la sécurité ou la vie privée de l'utilisateur**.

## 2. Architecture en Couches

```
feature-extensions (UI : catalogue, installation, permissions)
        │
domain-extension (UseCases : install, uninstall, query, update)
        │
data-extension
        │
   ┌────┴────┐
ExtensionLoader   ExtensionSandbox   ExtensionRegistry
```

## 3. Contrat d'API (Extension SDK)

Chaque extension implémente une interface stable et versionnée, publiée dans `extension-sdk` :

```kotlin
interface ContentSource {
    val id: String
    val name: String
    val language: String
    val apiVersion: Int

    suspend fun search(query: String, page: Int): SearchResult
    suspend fun getSeriesDetail(seriesId: String): SeriesDetail
    suspend fun getChapterList(seriesId: String): List<ChapterRef>
    suspend fun getPageList(chapterId: String): List<PageRef>
}
```

- `apiVersion` permet une compatibilité descendante contrôlée : le host refuse de charger une extension dont la version d'API est incompatible avec sa version courante, plutôt que de tenter un appel qui échouerait silencieusement.
- Aucune méthode de l'interface ne donne accès au système de fichiers, au réseau brut, ou à des API sensibles de l'OS : toute opération I/O autorisée transite par un `SourceHttpClient` fourni par le host (voir §5).

## 4. Mécanisme de Sandbox

### 4.1 Niveaux d'isolation envisagés

| Niveau | Description | Plateformes |
|---|---|---|
| Process Isolation | L'extension s'exécute dans un processus séparé (IPC) | Desktop (priorité) |
| Classloader Isolation | Classloader dédié par extension avec accès restreint aux classes du host | Android (contrainte technique) |
| Permission Gating | Chaque appel sensible passe par une couche de vérification de permissions déclarées | Toutes plateformes |

KingVerse vise une isolation par **classloader dédié + permission gating** en v1 (compatible Android), avec une trajectoire vers l'**isolation par processus** sur desktop dans une version ultérieure (voir `13_Roadmap.md`).

### 4.2 Permissions Déclaratives

Chaque extension déclare un manifeste :

```json
{
  "id": "example-source",
  "apiVersion": 3,
  "permissions": ["NETWORK", "STORAGE_CACHE_ONLY"],
  "signature": "..."
}
```

- `NETWORK` : autorise l'usage du `SourceHttpClient` fourni (jamais d'accès socket direct)
- `STORAGE_CACHE_ONLY` : accès uniquement à un répertoire de cache dédié et isolé par extension, jamais au système de fichiers global
- Toute permission non déclarée et utilisée déclenche une exception immédiate et la désactivation automatique de l'extension, avec notification à l'utilisateur

### 4.3 Limites Imposées au Runtime

- Timeout strict par appel (8s par défaut, configurable par le host, non par l'extension)
- Quota mémoire par extension (process isolation desktop) ou limitation du nombre d'objets alloués surveillée (classloader isolation Android)
- Aucun accès réseau hors du `SourceHttpClient` (pas d'accès direct à `java.net.Socket`, intercepté/refusé par le classloader restreint)
- Aucune réflexion permettant d'accéder aux classes internes du host (`core-*`, `domain-*`)

## 5. SourceHttpClient (Façade Réseau Contrôlée)

```kotlin
interface SourceHttpClient {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResponse
}
```

- Implémentation host : journalisation centralisée, rate-limiting par source (évite qu'une extension mal codée ne sature le réseau ou ne soit perçue comme abusive par un serveur tiers), respect des en-têtes `robots.txt` lorsque applicable
- Aucune extension ne peut contourner le rate-limiting imposé par le host

## 6. Cycle de Vie d'une Extension

```
Catalogue/Dépôt → Téléchargement du package → Vérification de signature
       → Chargement en sandbox → Validation du manifeste de permissions
       → Enregistrement dans ExtensionRegistry → Disponible pour le domain layer
```

- Mise à jour : comparaison de version sémantique, téléchargement différentiel non requis (package complet, taille typique faible car logique pure, pas d'assets lourds)
- Désinstallation : déchargement du classloader, purge du cache dédié, suppression du manifeste

## 7. Gestion des Erreurs d'Extension

| Erreur | Comportement Host |
|---|---|
| Crash au chargement | Extension marquée `ERROR`, non proposée dans les recherches, log technique accessible à l'utilisateur |
| Timeout répété (> 5 appels consécutifs) | Désactivation temporaire automatique avec notification, réactivable manuellement |
| Violation de permission détectée | Désactivation immédiate et définitive jusqu'à réinstallation explicite |
| Incompatibilité de version d'API | Refus de chargement avec message clair invitant à mettre à jour l'extension ou l'application |

## 8. Dépôt d'Extensions (Repository)

- Format de catalogue : index JSON signé listant les extensions disponibles (métadonnées uniquement : nom, description, version, permissions, URL de package)
- KingVerse ne maintient pas de contenu dans ce dépôt : il s'agit d'un index de référencement technique, à la manière d'un store d'extensions de navigateur
- Possibilité pour l'utilisateur d'ajouter des dépôts tiers (avec avertissement explicite sur les risques de sécurité d'un dépôt non vérifié)

## 9. SDK Développeur

- Projet template Gradle avec interface `ContentSource` pré-implémentée (squelette)
- Environnement de test local (`extension-sdk-test-harness`) simulant le host pour valider permissions et conformité API sans build complet de l'application
- Documentation de référence générée automatiquement depuis les KDoc de l'interface publique

## 10. Document Suivant

➡️ `07_Database.md` — Modèle de données et persistance locale.
