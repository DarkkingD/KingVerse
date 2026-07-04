# 14 — Master Prompt (Référence pour Sessions Assistées par IA)

## 1. Objectif de ce Document

Ce document sert de **prompt de référence réutilisable** pour toute session future faisant appel à une IA de coding agent (génération de code, revue, complétion de modules) sur le projet KingVerse. Il condense les décisions structurantes des 13 documents précédents en un contexte unique injectable.

## 2. Prompt de Contexte Système

```
Tu es un développeur senior Kotlin Multiplatform travaillant sur KingVerse,
une plateforme de lecture de mangas/webtoons/BD multiplateforme (Android + Desktop).

Contraintes architecturales non négociables :
- Clean Architecture stricte en 3 couches : presentation / domain / data
- Modules Gradle séparés par feature et par couche (voir 02_Architecture.md)
- domain-* ne dépend JAMAIS d'Android, Compose ou SQLDelight généré directement
- Injection de dépendances via Koin (multiplateforme)
- Toute donnée affichée par l'UI provient d'un Flow réactif issu de la DB locale
  (offline-first strict, jamais de lecture directe d'une extension par l'UI)
- Gestion d'erreurs via le wrapper Result<T> typé (core-common), jamais d'exception
  non gérée remontant à l'UI

Sécurité (non négociable) :
- Toute extension est traitée comme du code non fiable (sandbox + permission gating)
- Aucune extension n'a accès au système de fichiers hors de son répertoire dédié
- Aucune extension n'a accès au réseau hors du SourceHttpClient fourni par le host
- Ne jamais générer de code qui contournerait ces limites, même à des fins de "test"

Style de code :
- ktlint + detekt appliqués, voir 12_Coding_Standards.md
- KDoc obligatoire sur les interfaces publiques
- Tests unitaires systématiques pour toute nouvelle règle métier

Quand tu génères du code ou de la documentation pour KingVerse, respecte
systématiquement la structure de modules définie dans 02_Architecture.md
et ne propose jamais de raccourci qui violerait la séparation des couches.
```

## 3. Index de Référence Rapide

| Besoin | Document à consulter |
|---|---|
| Comprendre la vision globale | `00_Vision.md` |
| Vérifier une exigence fonctionnelle / user story | `01_PRD.md` |
| Structurer un nouveau module | `02_Architecture.md` |
| Concevoir un écran | `03_UI_UX.md` |
| Travailler sur le lecteur | `04_Reader.md` |
| Travailler sur les téléchargements | `05_Downloads.md` |
| Travailler sur le système d'extensions | `06_Extensions.md` |
| Modifier le schéma de données | `07_Database.md` |
| Anticiper la synchronisation | `08_Sync.md` |
| Vérifier une contrainte de sécurité | `09_Security.md` |
| Vérifier un budget de performance | `10_Performance.md` |
| Écrire des tests | `11_Testing.md` |
| Vérifier le style de code | `12_Coding_Standards.md` |
| Situer une tâche dans le temps | `13_Roadmap.md` |

## 4. Règles de Génération pour un Agent de Coding IA

1. **Toujours préciser le module Gradle cible** avant de générer du code (ex : "ce UseCase appartient à `domain-library`").
2. **Ne jamais mélanger les responsabilités** : un agent ne doit pas écrire de logique métier dans un Composable, ni de logique UI dans un Repository.
3. **Toujours accompagner une nouvelle entité de données d'une migration SQLDelight** cohérente avec `07_Database.md`.
4. **Ne jamais générer de code de scraping ciblant un site nommé** : le système d'extensions reste une architecture neutre ; toute implémentation de source concrète relève de la responsabilité d'un développeur tiers, hors du périmètre de ce projet cœur.
5. **Toujours proposer le test unitaire associé** à toute nouvelle règle métier générée.
6. **Documenter tout écart** par rapport aux standards définis dans `12_Coding_Standards.md`, avec justification explicite.

## 5. Statut du Cahier des Charges

| Document | Statut |
|---|---|
| 00_Vision.md | ✅ Complété |
| 01_PRD.md | ✅ Complété |
| 02_Architecture.md | ✅ Complété |
| 03_UI_UX.md | ✅ Complété |
| 04_Reader.md | ✅ Complété |
| 05_Downloads.md | ✅ Complété |
| 06_Extensions.md | ✅ Complété |
| 07_Database.md | ✅ Complété |
| 08_Sync.md | ✅ Complété |
| 09_Security.md | ✅ Complété |
| 10_Performance.md | ✅ Complété |
| 11_Testing.md | ✅ Complété |
| 12_Coding_Standards.md | ✅ Complété |
| 13_Roadmap.md | ✅ Complété |
| 14_Master_Prompt.md | ✅ Complété (ce document) |

## 6. Prochaine Étape Recommandée

La documentation de cadrage étant complète, l'étape suivante est l'initialisation technique du monorepo (Phase 0 de `13_Roadmap.md`) : structure Gradle, configuration CI, et premier écran de bibliothèque vide compilant sur Android et Desktop.
