# darkking1 — pack de 10 sources KingVerse (scan FR)

Ce module regroupe 10 squelettes de sources KingVerse, générés à partir du
template officiel (`templates/extension-template`) :

| Fichier (`sources/`)       | id               | Site visé                | URL vérifiée ? |
|-----------------------------|------------------|---------------------------|:---:|
| ScanMangaSource.kt          | scan-manga       | scan-manga.com            | ✅ |
| MangasOriginesSource.kt     | mangas-origines  | mangas-origines.fr        | ✅ |
| RimuScanSource.kt           | rimu-scan        | rimu-scan.fr (placeholder)| ❌ |
| RaijinScansSource.kt        | raijin-scans     | raijin-scans.fr           | ✅ |
| SolarisScansSource.kt       | solaris-scans    | solaris-scans.com         | ✅ |
| AnteikuScansSource.kt       | anteiku-scans    | anteiku-scans.fr (placeholder) | ❌ |
| ShadowScanSource.kt         | shadow-scan      | shadow-scan.fr (placeholder)   | ❌ |
| AsuraScansSource.kt         | asura-scans      | asuracomic.net (⚠️ site anglophone) | ❌ |
| SushiScanSource.kt          | sushi-scan       | sushiscan.net             | ✅ |
| PhenixScansSource.kt        | phenix-scans     | phenix-scans.co           | ✅ |

**❌ = domaine non confirmé, placeholder à corriger.** Je n'ai pas pu vérifier
en direct les 10 sites (certains noms correspondent à plusieurs teams/sites
différents, ou n'ont pas de site propre trouvé). Vérifie chaque `baseUrl`
avant de builder.

## Ce qui est fait vs ce qu'il reste à faire

Fait, pour chaque source :
- Classe `ContentSource` valide (constructeur `(SourceHttpClient)`, id/name/language/apiVersion).
- `search()`, `getSeriesDetail()`, `getChapterList()`, `getPageList()` déjà câblées vers des URLs plausibles.
- `parseSearchResults()` et `parseChapterList()` déjà branchées sur `parser/MadaraHtmlParser.kt`
  (beaucoup de sites de scan FR tournent sur le thème WordPress "Madara" — sélecteurs génériques
  inspirés de ce thème, **non testés en conditions réelles**).

**Encore des `TODO()` à remplir à la main, site par site** (le vrai format varie trop
pour être deviné sans inspecter chaque site) :
- `parseSeriesDetail()` — description, statut, tags.
- `parsePageList()` — liste des images d'un chapitre.
- Pour les sources marquées ❌ ci-dessus : corriger `baseUrl` avant tout.
- Pour toutes : vérifier que les sélecteurs de `MadaraHtmlParser` collent vraiment
  (ouvrir le site, F12 → inspecter le DOM des pages de recherche / chapitre).

## Structure du module

```
darkking1/
├── build.gradle.kts
├── scripts/build-all.sh                  # compile les 10 jars (1 par source)
└── src/main/
    ├── kotlin/dev/kingverse/darkking1/
    │   ├── Darkking1Extension.kt          # registre des 10 sources (voir limite ci-dessous)
    │   ├── sources/*.kt                   # une classe ContentSource par site
    │   ├── parser/MadaraHtmlParser.kt      # parsing HTML partagé (thème Madara)
    │   ├── models/RawApiModels.kt          # DTO internes si une source a une API JSON
    │   └── utils/{HttpUtils,DateParser}.kt # helpers partagés
    └── resources/META-INF/
        ├── kingverse-extension.properties          # manifeste ACTIF (scan-manga par défaut)
        └── properties/kingverse-extension-*.properties  # un manifeste par source
```

## ⚠️ Limite importante du SDK actuel

`kingverse-extension.properties` (le manifeste lu par l'app) n'accepte qu'**un
seul** `contentSourceClass`. Autrement dit : **un jar = une source active**, ce
qui n'a pas changé par rapport au template de base. `Darkking1Extension.kt` ne
contourne pas cette limite — c'est un simple registre Kotlin (pratique pour du
test local via `Darkking1Extension.create(id, httpClient)`), pas un mécanisme
de chargement multi-sources côté app.

Pour obtenir tes 10 sources installables séparément dans KingVerse, deux options :

1. **Recommandé** : lance `scripts/build-all.sh` — il swap le `.properties`
   actif et rebuild pour chacune des 10 sources, produisant
   `darkking1-<id>.jar` pour chacune (à installer une par une via "Depuis un
   fichier" dans l'app Desktop, comme n'importe quelle extension).
2. Change manuellement le fichier `kingverse-extension.properties` actif (copie
   celui de `properties/` que tu veux) puis lance
   `./gradlew :templates:darkking1:jar` toi-même.

## Compiler / installer une source

Identique au template de base (voir procédure complète dans
`templates/extension-template/README.md`) :

```bash
./gradlew :templates:darkking1:jar
```

Puis dans l'app Desktop : écran **Extensions** → **"Depuis un fichier"** →
sélectionner le `.jar` généré.

> **Android** : pas supporté (ART exécute du DEX, pas du `.class` JVM classique).
