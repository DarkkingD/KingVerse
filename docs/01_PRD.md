# 01 — Product Requirements Document (PRD)

## 1. Objectif du Document

Ce PRD traduit la vision de KingVerse (`00_Vision.md`) en exigences fonctionnelles précises, mesurables et testables. Il sert de référence contractuelle entre conception, développement et QA.

## 2. Glossaire

| Terme | Définition |
|---|---|
| Source / Extension | Module externe fournissant un catalogue de contenu (recherche, métadonnées, chapitres, pages) |
| Série | Une œuvre (manga, webtoon, BD) regroupant plusieurs chapitres |
| Chapitre | Unité de lecture contenant une liste ordonnée de pages |
| Page | Image individuelle affichée par le lecteur |
| Bibliothèque | Ensemble des séries suivies par l'utilisateur |
| Collection | Regroupement personnalisé de séries (ex : "À lire ce soir") |
| Sandbox | Environnement d'exécution isolé pour une extension |
| Offline-first | Principe selon lequel toute fonctionnalité critique fonctionne sans réseau |

## 3. Modules Fonctionnels

### 3.1 Reader Engine (Lecteur)
### 3.2 Library System (Bibliothèque)
### 3.3 Search System (Recherche multi-sources)
### 3.4 Download System (Téléchargements)
### 3.5 Extension System (Plugins)
### 3.6 Settings & Profile
### 3.7 Sync Layer (préparation)

Chaque module est détaillé dans son propre document (`04` à `08`). Ce PRD couvre les exigences transverses et les user stories de haut niveau.

## 4. User Stories Principales

### Epic A — Découverte de contenu
- **US-A1** : En tant qu'utilisateur, je veux rechercher une série par titre à travers toutes mes extensions installées, afin de trouver rapidement où elle est disponible.
  - *Critères d'acceptation* : la recherche interroge toutes les sources actives en parallèle, affiche les résultats au fur et à mesure (streaming UI), regroupe les doublons probables par titre normalisé, timeout par source à 8s sans bloquer les autres.
- **US-A2** : En tant qu'utilisateur, je veux filtrer les résultats de recherche par source, langue ou statut (en cours / terminé).
- **US-A3** : En tant qu'utilisateur, je veux voir l'historique de mes recherches récentes.

### Epic B — Bibliothèque
- **US-B1** : En tant qu'utilisateur, je veux ajouter une série à ma bibliothèque depuis sa fiche détail.
- **US-B2** : En tant qu'utilisateur, je veux organiser mes séries en collections personnalisées et leur assigner des tags.
- **US-B3** : En tant qu'utilisateur, je veux être notifié (badge) lorsqu'un nouveau chapitre est disponible pour une série suivie.
  - *Critères d'acceptation* : vérification en arrière-plan configurable (manuelle, toutes les X heures), respect des quotas réseau, pas de vérification si l'appareil est en data mobile et que l'option "wifi only" est active.
- **US-B4** : En tant qu'utilisateur, je veux trier et filtrer ma bibliothèque (alphabétique, dernière lecture, nombre de chapitres non lus, statut).

### Epic C — Lecture
- **US-C1** : En tant qu'utilisateur, je veux lire un chapitre en mode page par page avec navigation tactile/clavier.
- **US-C2** : En tant qu'utilisateur, je veux lire un webtoon en scroll vertical continu avec préchargement fluide.
- **US-C3** : En tant qu'utilisateur, je veux que ma progression de lecture soit sauvegardée automatiquement, y compris hors-ligne.
- **US-C4** : En tant qu'utilisateur, je veux personnaliser l'affichage (sens de lecture, zoom, luminosité, couleur de fond, double page).
- **US-C5** : En tant qu'utilisateur, je veux passer automatiquement au chapitre suivant en fin de lecture.

### Epic D — Téléchargements
- **US-D1** : En tant qu'utilisateur, je veux télécharger un ou plusieurs chapitres pour une lecture hors-ligne.
- **US-D2** : En tant qu'utilisateur, je veux gérer une file d'attente de téléchargements (pause, reprise, priorité, annulation).
- **US-D3** : En tant qu'utilisateur, je veux configurer un nettoyage automatique des chapitres lus téléchargés après X jours.

### Epic E — Extensions
- **US-E1** : En tant qu'utilisateur, je veux parcourir un dépôt d'extensions et les installer/désinstaller facilement.
- **US-E2** : En tant qu'utilisateur, je veux être informé des permissions/capacités d'une extension avant de l'installer.
- **US-E3** : En tant que développeur, je veux un SDK et une documentation pour créer une extension conforme à l'API KingVerse.

### Epic F — Multiplateforme
- **US-F1** : En tant qu'utilisateur desktop, je veux une navigation adaptée (sidebar, raccourcis clavier, redimensionnement de fenêtre).
- **US-F2** : En tant qu'utilisateur, je veux une expérience cohérente entre mobile et desktop (mêmes données locales si import/export, mêmes réglages).

## 5. Exigences Non-Fonctionnelles

| Catégorie | Exigence |
|---|---|
| Performance | Voir KPIs détaillés dans `10_Performance.md` |
| Sécurité | Isolation stricte des extensions, voir `09_Security.md` |
| Accessibilité | Support du contraste élevé, taille de police ajustable, navigation clavier complète sur desktop |
| Internationalisation | Architecture i18n dès la v1 (chaînes externalisées), FR/EN au lancement |
| Disponibilité offline | 100% des fonctions de lecture, bibliothèque, et gestion locale opérationnelles sans réseau |
| Compatibilité | Android 8.0+ (API 26), Windows 10+, Ubuntu 20.04+/distributions récentes, macOS 12+ |

## 6. Hors-Périmètre Explicite

- Pas de lecteur vidéo intégré
- Pas de système de paiement intégré en v1
- Pas de profils utilisateurs multiples sur un même appareil en v1
- Pas de modération de contenu (responsabilité des extensions tierces)

## 7. Priorisation (MoSCoW)

| Fonctionnalité | Priorité |
|---|---|
| Lecteur page + webtoon | Must |
| Bibliothèque locale | Must |
| Téléchargements offline | Must |
| Système d'extensions sandboxé | Must |
| Recherche multi-sources | Must |
| Notifications nouveaux chapitres | Should |
| Collections personnalisées | Should |
| Mode double page desktop | Should |
| Synchronisation cloud | Could (préparée, non activée) |
| Profils multiples | Won't (v1) |

## 8. Métriques de Succès Produit

- Taux de rétention J7 > 35%
- Temps moyen de lecture par session > 12 minutes
- Taux d'échec d'installation d'extension < 2%
- Nombre moyen d'extensions actives par utilisateur ≥ 2 (indicateur d'adoption de l'écosystème)

## 9. Document Suivant

➡️ `02_Architecture.md` — Architecture technique détaillée du système.
