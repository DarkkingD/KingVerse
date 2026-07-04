# 11 — Testing (Stratégie de Tests)

## 1. Pyramide de Tests

```
        ▲
        │   E2E (peu nombreux, parcours critiques)
        │   ───────────────────────────
        │   Tests d'intégration (modules data/domain)
        │   ───────────────────────────
        │   Tests unitaires (domain, use cases, mappers) — base large
        ▼
```

## 2. Tests Unitaires

- **Couverture cible** : > 75% sur `domain-*` et `core-common`, > 60% sur `data-*`
- Toute logique métier pure (use cases, calculs de progression, stratégies de cache) doit être testable sans dépendance Android/JVM-spécifique
- Utilisation de doubles de test (fakes) plutôt que de mocks lourds pour les repositories dans les tests de use cases, afin de garder des tests lisibles et représentatifs du comportement réel

```kotlin
class GetLibraryUseCaseTest {
    private val fakeRepo = FakeMangaRepository()
    private val useCase = GetLibraryUseCase(fakeRepo)

    @Test
    fun `returns sorted library by last added`() = runTest {
        fakeRepo.seed(mangaA, mangaB)
        val result = useCase().first()
        assertEquals(listOf(mangaB, mangaA), result)
    }
}
```

## 3. Tests d'Intégration

- Tests SQLDelight exécutés sur driver en mémoire (validation des migrations, requêtes complexes de bibliothèque)
- Tests du `data-extension` avec une extension factice (fixture) validant le respect du sandbox (permissions refusées correctement interceptées, timeout respecté)
- Tests réseau avec serveur HTTP local de test (MockWebServer) pour valider le comportement de `core-network` face à des erreurs (timeout, 404, réponse malformée)

## 4. Tests UI (Compose)

- Tests de composants isolés (`core-ui`) avec `ComposeTestRule` : vérification d'affichage selon état (loading/error/success), interactions (clic, swipe simulé)
- Tests de snapshot visuel pour détecter les régressions de design system non intentionnelles
- Tests spécifiques par breakpoint (compact/medium/expanded) pour valider l'adaptation desktop (voir `03_UI_UX.md` §4)

## 5. Tests End-to-End (E2E)

Parcours critiques couverts en priorité :
1. Installation d'une extension de test → recherche → ajout à la bibliothèque → téléchargement d'un chapitre → lecture hors-ligne
2. Reprise de lecture après fermeture complète de l'application
3. Gestion de la file de téléchargement (pause/reprise/annulation) sur un scénario multi-chapitres

Outils : Android (Espresso/Compose UI Test instrumenté), Desktop (tests d'intégration Compose Desktop avec simulation d'interaction).

## 6. Tests de Performance (liés à `10_Performance.md`)

- Suite de benchmarks automatisée exécutée en CI sur chaque release candidate (non sur chaque commit, pour limiter le temps de build)
- Génération de fixtures synthétiques (chapitres factices de tailles variées : 20, 100, 300 pages) pour des mesures reproductibles indépendantes d'une source réseau réelle
- Seuils de régression : un build est marqué en alerte si une métrique clé se dégrade de plus de 15% par rapport à la baseline précédente

## 7. Tests de Sécurité (liés à `09_Security.md`)

- Suite dédiée validant l'isolation du sandbox d'extension (voir `09_Security.md` §8)
- Fuzzing léger du parsing des réponses réseau/extensions (entrées malformées volontaires) pour vérifier l'absence de crash non géré

## 8. Intégration Continue (CI)

```
Pipeline CI (par Pull Request) :
1. Lint + format check (ktlint/detekt)
2. Build multiplateforme (Android + Desktop)
3. Tests unitaires (tous modules)
4. Tests d'intégration (DB, réseau simulé, sandbox)
5. Tests UI critiques (sous-ensemble rapide)
6. Rapport de couverture (bloquant si régression > seuil défini)

Pipeline nocturne / release :
7. Suite E2E complète
8. Suite de benchmarks de performance
9. Audit de sécurité automatisé (dépendances vulnérables - SCA)
```

## 9. Gestion des Régressions

- Tout bug remonté en production donne lieu à l'ajout d'un test de non-régression avant correction (TDD inversé pour les bugfix)
- Journal de régressions connues maintenu dans le dépôt pour traçabilité

## 10. Document Suivant

➡️ `12_Coding_Standards.md` — Conventions de code et qualité.
