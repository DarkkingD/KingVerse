# 13 — Roadmap

## 1. Vue d'Ensemble des Phases

```
Phase 0 — Fondations           Phase 1 — Core MVP            Phase 2 — Extension & Multiplateforme
       │                              │                                    │
       ▼                              ▼                                    ▼
Architecture, modules,        Lecteur + Bibliothèque +        App Desktop complète,
DB, design system de base     Téléchargements + 1 extension   Système d'extensions
                               de référence (test)             sandboxé complet, dépôt

Phase 3 — Robustesse                Phase 4 — Préparation Sync
       │                                    │
       ▼                                    ▼
Performance, sécurité,              SyncProvider activable,
tests E2E, accessibilité            isolation process desktop
```

## 2. Phase 0 — Fondations (Semaines 1-4)

- Mise en place du monorepo Gradle multi-module (structure de `02_Architecture.md`)
- Configuration CI (lint, build, tests) — voir `11_Testing.md` §8
- Design system de base (`core-ui`) : tokens, composants fondamentaux
- Schéma de base de données initial (`07_Database.md`)
- **Livrable** : squelette d'application Android + Desktop qui compile et affiche un écran de bibliothèque vide

## 3. Phase 1 — Core MVP (Semaines 5-12)

- Reader Engine (mode page) fonctionnel avec une source de données factice/locale (fixtures)
- Bibliothèque locale complète (ajout, favoris, tags, collections)
- Système de téléchargement basique (sans priorisation avancée)
- Une extension de référence interne (à but de test technique uniquement, non publiée) validant le contrat d'API
- **Livrable** : application utilisable en lecture/bibliothèque/téléchargement sur Android, sans écosystème d'extensions externe encore ouvert

## 4. Phase 2 — Extensions & Multiplateforme (Semaines 13-22)

- Sandbox d'extensions complet (permission gating, vérification de signature) — `06_Extensions.md`
- SDK développeur publié avec documentation et template
- Application Desktop complète avec adaptation UI (`03_UI_UX.md` §4)
- Mode webtoon (scroll continu) finalisé avec préchargement avancé
- Dépôt d'extensions (catalogue) v1
- **Livrable** : KingVerse v1.0 publiable, Android + Desktop, écosystème d'extensions ouvert

## 5. Phase 3 — Robustesse (Semaines 23-28)

- Suite de benchmarks de performance complète et seuils de régression en CI
- Audit de sécurité approfondi du sandbox (tests de fuzzing, revue externe si possible)
- Couverture de tests E2E des parcours critiques
- Accessibilité complète (navigation clavier, contraste, labels)
- **Livrable** : KingVerse v1.x stabilisé

## 6. Phase 4 — Préparation Synchronisation (Semaines 29+)

- Décision du backend de synchronisation (voir `08_Sync.md` §6)
- Implémentation d'un `SyncProvider` réel en remplacement du `NoOpSyncProvider`
- Isolation par processus pour les extensions sur desktop (renforcement sécurité, voir `09_Security.md`)
- **Livrable** : KingVerse v2.0 avec synchronisation multi-appareils

## 7. Risques et Dépendances

| Risque | Impact | Mitigation |
|---|---|---|
| Maturité de Compose Multiplatform Desktop sur certaines fonctionnalités natives | Retard Phase 2 | Veille technologique continue, fallback sur composants custom si nécessaire |
| Adoption faible de l'écosystème d'extensions tierces | Valeur produit limitée | SDK simple, documentation soignée, extension de référence open-source comme modèle |
| Complexité du sandboxing sur Android (limites classloader) | Sécurité incomplète en Phase 2 | Documentation claire des limites connues, renforcement prévu en Phase 4 |

## 8. Indicateurs de Passage de Phase

Chaque phase ne démarre que lorsque les livrables de la précédente respectent les KPIs définis dans `00_Vision.md` §9 et `10_Performance.md` §2, validés par une revue d'équipe formelle.

## 9. Document Suivant

➡️ `14_Master_Prompt.md` — Prompt maître de référence pour les futures sessions de conception/développement assistées par IA.
