# 00 — Vision du Projet KingVerse

## 1. Résumé Exécutif

KingVerse est une plateforme de lecture multiplateforme (Android + Desktop : Windows, Linux, macOS) dédiée aux mangas, webtoons, bandes dessinées et contenus images paginés. Le projet est conçu comme une **évolution architecturale** des lecteurs open-source existants (notamment Kotatsu et Tachiyomi/Mihon), en corrigeant leurs limites structurelles et en proposant une base technique moderne, modulaire et durable, fondée sur Kotlin Multiplatform et Compose Multiplatform.

KingVerse n'est pas un clone : c'est une refonte complète pensée dès le départ pour le multiplateforme, la scalabilité, la sécurité des extensions et la performance offline-first.

## 2. Constat de Départ

Les lecteurs de mangas open-source actuels (Kotatsu, Tachiyomi et ses forks) ont démontré la viabilité d'un modèle :

- Application "core" légère et stable
- Système d'extensions/plugins permettant d'agréger des sources de contenu externes
- Lecteur optimisé pour la lecture de longues pages (webtoon) et de pages doubles (manga)
- Bibliothèque locale avec suivi de progression

Cependant, ces projets restent **mono-plateforme (Android uniquement)**, reposent sur des architectures vieillissantes (Activities/Fragments, couplage fort entre UI et logique métier), et leur système d'extensions manque d'isolation réelle (sandboxing limité), ce qui pose des problèmes de sécurité, de stabilité et de maintenabilité à long terme.

## 3. Vision Produit

> **"Offrir une expérience de lecture unifiée, rapide et sécurisée, sur tous les appareils, avec une architecture d'extensions saine, performante et pérenne."**

KingVerse doit devenir :

- **Universel** : une seule base de code (Kotlin Multiplatform) pour Android et Desktop, avec une UI partagée via Compose Multiplatform et des adaptations spécifiques par plateforme (navigation, gestion fichiers, raccourcis clavier, fenêtrage).
- **Modulaire** : chaque grande fonctionnalité (lecteur, téléchargements, extensions, bibliothèque, recherche) est un module Gradle indépendant avec des interfaces claires (Clean Architecture).
- **Offline-first** : la lecture, la gestion de bibliothèque et le suivi de progression fonctionnent sans connexion ; le réseau n'intervient que pour la découverte de contenu et les mises à jour.
- **Extensible en toute sécurité** : un système de plugins versionné, avec une API stable et un mécanisme d'isolation (sandbox) empêchant une extension de compromettre l'application hôte.
- **Performant** : objectif de fluidité comparable aux meilleures apps de streaming (Netflix) en matière de préchargement, mise en cache et gestion mémoire, malgré la nature très lourde des images haute résolution.
- **Évolutif** : architecture pensée pour intégrer, dans le futur, une synchronisation cloud multi-appareils sans réécriture majeure.

## 4. Public Cible

| Persona | Besoin principal |
|---|---|
| Lecteur occasionnel mobile | Interface simple, lecture fluide en déplacement, mode hors-ligne pour le transport |
| Lecteur intensif (power user) | Bibliothèque organisée (tags, collections), suivi de centaines de séries, mises à jour automatiques |
| Lecteur desktop / confort | Lecture grand écran, raccourcis clavier, mode double page, gestion fenêtres multiples |
| Développeur d'extension | API stable, documentation claire, SDK de test, cycle de publication simple |
| Contributeur open-source | Code lisible, architecture modulaire, tests, conventions de code strictes |

## 5. Périmètre du Projet (Scope)

### Inclus dans la v1
- Application Android (Compose)
- Application Desktop (Windows/Linux/macOS) via Compose Multiplatform
- Lecteur avancé (mode page et mode webtoon/scroll continu)
- Bibliothèque locale avec favoris, historique, collections, tags
- Système de téléchargement offline avec gestion de file d'attente
- Système d'extensions sandboxées avec API versionnée
- Recherche multi-sources avec agrégation et cache
- Base de données locale performante (SQLDelight)

### Exclu de la v1 (mais préparé architecturalement)
- Synchronisation cloud temps réel (la v1 prépare le terrain via une couche d'abstraction `SyncProvider`, mais sans backend actif)
- Application mobile iOS (non prioritaire, mais Compose Multiplatform laisse la porte ouverte)
- Système social (commentaires, partage communautaire)

## 6. Positionnement par rapport à l'Existant

| Critère | Kotatsu | Tachiyomi/Mihon | **KingVerse** |
|---|---|---|---|
| Plateformes | Android uniquement | Android uniquement | Android + Desktop |
| Architecture UI | Compose (partiel) | Compose | Compose Multiplatform natif |
| Isolation des extensions | Limitée | Limitée | Sandbox dédiée + API contractuelle |
| Base de données | Room | SQLDelight (forks) | SQLDelight dès la conception |
| DI | Koin | Hilt (forks variables) | Koin (multiplateforme) |
| Sync cloud | Non | Non (forks tiers) | Préparée nativement |
| Téléchargements | Basique | Avancé | Avancé + priorisation + reprise |

## 7. Valeurs de Conception

1. **Clarté avant tout** : une architecture qu'un nouveau contributeur comprend en moins d'une journée.
2. **Aucune dette technique cachée** : chaque raccourci documenté est planifié pour être résolu (voir `13_Roadmap.md`).
3. **Sécurité par conception** : les extensions sont considérées comme du code non fiable par défaut.
4. **Performance mesurée, pas supposée** : chaque optimisation est justifiée par un cas d'usage réel (voir `10_Performance.md`).
5. **Respect du modèle open-source** : inspiration conceptuelle uniquement, aucune reprise de code tiers (voir note légale ci-dessous).

## 8. Note Légale et Éthique sur les Sources de Contenu

KingVerse est un **lecteur** : l'application elle-même ne fournit aucun contenu protégé par le droit d'auteur. Le système d'extensions est une architecture technique neutre, comparable à un navigateur web ou un agrégateur RSS. La responsabilité du contenu agrégé par une extension tierce relève de l'éditeur de cette extension et de l'utilisateur qui choisit de l'installer. La documentation produite ici se concentre exclusivement sur l'architecture logicielle (lecteur, cache, base de données, UI, sécurité du sandbox) et ne contient et ne contiendra aucune liste de sources, aucun code de scraping ciblant un site précis, ni aucune instruction facilitant l'accès à du contenu protégé sans autorisation. Les développeurs souhaitant publier des extensions restent seuls responsables de la légalité de leurs sources.

## 9. Objectifs Mesurables (KPIs Techniques)

- Temps de démarrage à froid < 800 ms (mobile), < 500 ms (desktop)
- Temps de chargement d'une page manga depuis le cache < 50 ms
- Scroll webtoon à 60 fps constant sur un appareil milieu de gamme (2021+)
- Taux de crash < 0.1% des sessions
- Couverture de tests unitaires > 75% sur les modules `core` et `domain`
- Temps d'intégration d'une nouvelle extension (côté dev) < 1 jour avec le SDK fourni

## 10. Document Suivant

➡️ `01_PRD.md` — Product Requirements Document détaillant les fonctionnalités, user stories et critères d'acceptation.
