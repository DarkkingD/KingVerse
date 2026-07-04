# 12 — Coding Standards (Conventions de Code)

## 1. Style et Formatage

- **ktlint** appliqué automatiquement (pre-commit hook + vérification CI bloquante)
- **detekt** pour l'analyse statique (complexité cyclomatique, longueur de fonction, code mort)
- Indentation 4 espaces, pas de tabulations, largeur de ligne recommandée 120 caractères

## 2. Conventions de Nommage

| Élément | Convention | Exemple |
|---|---|---|
| Classes / Interfaces | PascalCase | `MangaRepository` |
| Fonctions / propriétés | camelCase | `observeLibrary()` |
| Constantes | SCREAMING_SNAKE_CASE | `MAX_PRELOAD_PAGES` |
| Fichiers Compose (UI) | suffixe `Screen`/`Component` | `LibraryScreen.kt`, `MangaCard.kt` |
| UseCases | verbe + nom, suffixe `UseCase` | `GetLibraryUseCase` |
| Modules Gradle | kebab-case préfixé par couche | `feature-library`, `data-extension` |

## 3. Règles d'Architecture (Enforced)

- Aucune dépendance d'un module `domain-*` vers Android SDK, Compose, ou SQLDelight généré directement (vérifié via règles de dépendances Gradle / lint personnalisé)
- Les `ViewModel` n'accèdent jamais directement à un `Repository` : uniquement via `UseCase` (même si un UseCase est parfois un simple passe-plat, pour garder la cohérence et faciliter les tests)
- Pas de logique métier dans les Composables : un Composable consomme un `State` et émet des `Event`, rien de plus

## 4. Gestion des Erreurs

- Pas d'exception non typée propagée jusqu'à l'UI : utilisation systématique du wrapper `Result<T>` défini dans `core-common` (voir `02_Architecture.md` §8)
- Les exceptions attrapées sont toujours loggées avec contexte (module, opération), jamais silencieusement avalées (`catch (e: Exception) {}` interdit en revue de code)

## 5. Documentation du Code

- KDoc obligatoire sur toute interface publique exposée par un module (notamment `extension-sdk`, `domain-*` UseCases)
- Commentaires en français ou anglais acceptés, mais cohérence requise au sein d'un même fichier (préférence anglais pour le code partagé avec la communauté open-source, français toléré pour les commentaires internes d'équipe)

## 6. Tests (rappel, voir `11_Testing.md`)

- Toute Pull Request introduisant une nouvelle règle métier doit inclure son test unitaire associé (revue bloquante sinon)
- Nommage des tests en style descriptif : `` `fonction returns X when Y` ``

## 7. Gestion des Dépendances Externes

- Toute nouvelle dépendance tierce doit être justifiée en description de Pull Request (pourquoi, alternatives considérées)
- Préférence systématique pour des bibliothèques multiplateformes (KMP-compatibles) afin d'éviter la prolifération de code `expect/actual`
- Vérification automatisée des vulnérabilités connues (Software Composition Analysis) en CI

## 8. Revue de Code (Code Review)

- Minimum une approbation requise avant fusion
- Checklist de revue : respect de l'architecture en couches, présence de tests, absence de TODO non justifié, respect des conventions de nommage, impact performance documenté si pertinent (voir `10_Performance.md` §6)
- Pas de fusion directe sur la branche principale (`main`) : toute modification passe par Pull Request avec CI verte

## 9. Gestion des TODOs et Dette Technique

```kotlin
// TODO(KV-123): Décrire le problème, référencer un ticket, jamais un TODO orphelin sans contexte
```

Tout `TODO` doit référencer un identifiant de ticket de suivi ; les TODOs orphelins sont signalés par detekt et bloquent la fusion en l'absence de justification explicite en revue.

## 10. Document Suivant

➡️ `13_Roadmap.md` — Feuille de route du projet.
