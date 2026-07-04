# 03 — UI / UX

## 1. Principes de Design

1. **Contenu d'abord** : les couvertures et pages de lecture occupent le maximum d'espace, le chrome UI (barres, boutons) se rétracte automatiquement.
2. **Cohérence cross-plateforme, pas uniformité** : les composants partagent un design system (`core-ui`), mais la disposition s'adapte aux conventions de chaque plateforme (navigation par onglets bas sur mobile, sidebar fixe sur desktop).
3. **Faible friction** : 2 taps maximum pour atteindre la lecture depuis l'écran d'accueil.
4. **Mode sombre par défaut**, recommandé pour la lecture prolongée, avec thème clair disponible.

## 2. Design System

### 2.1 Tokens
- Palette : fond neutre sombre (#121212 base), accent configurable par l'utilisateur (par défaut violet KingVerse #7C4DFF)
- Typographie : police système par plateforme (Roboto/Android, Segoe/Windows, SF/macOS, fallback Inter)
- Grille : 8dp/8px de base, rayons de coins 12dp pour les cartes
- Élévation : ombres légères réservées au mode clair ; séparation par contraste de surface en mode sombre

### 2.2 Composants partagés (`core-ui`)
- `MangaCard` (couverture + titre + badge non-lus)
- `ChapterRow` (numéro, titre, date, statut téléchargé/lu)
- `ProgressRing` (progression de lecture circulaire)
- `SourceChip` (badge identifiant une extension/source)
- `EmptyState`, `ErrorState`, `LoadingShimmer`

## 3. Écrans Principaux

### 3.1 Bibliothèque
- Grille de couvertures (mobile : 3 colonnes, desktop : adaptatif selon largeur)
- Filtres rapides en haut (Tout / Non lu / En cours / Terminé)
- Bouton flottant d'accès recherche (mobile), barre de recherche persistante (desktop)
- Onglets de collections personnalisées (swipe mobile, sidebar desktop)

### 3.2 Fiche Série (Détail)
- Bannière + couverture, résumé tronqué avec "lire plus"
- Liste des chapitres triable (ordre croissant/décroissant), indicateur lu/non lu/téléchargé
- Action principale contextuelle : "Continuer la lecture" si progression existante, sinon "Commencer"
- Sélection multiple pour téléchargement groupé

### 3.3 Lecteur
- Deux modes : **Page** (swipe horizontal, zoom pinch, pages doubles en paysage/desktop) et **Webtoon** (scroll vertical continu, préchargement par fenêtre glissante)
- Barre de contrôle masquable au tap central : slider de progression, sélecteur de chapitre, réglages rapides (luminosité overlay, sens de lecture)
- Indicateur de chargement par page (squelette gris), jamais d'écran blanc
- Geste "swipe haut" (webtoon) ou "tap bord" (page) pour navigation chapitre suivant/précédent

### 3.4 Recherche
- Barre de recherche unique interrogeant toutes les extensions actives
- Résultats groupés par source avec en-tête repliable, ou vue "Tout fusionné" avec badge de provenance
- Filtres latéraux (desktop) ou bottom sheet (mobile) : langue, statut, type

### 3.5 Extensions
- Liste des extensions installées avec statut (actif/inactif/erreur), version, source de mise à jour
- Catalogue/dépôt avec recherche et catégories
- Fiche extension : permissions demandées, changelog, bouton installer/désinstaller/mettre à jour

### 3.6 Téléchargements
- File d'attente ordonnée avec drag-to-reorder (priorité)
- Barre de progression par item, action pause/reprise/annuler
- Résumé d'espace disque utilisé + bouton de nettoyage

### 3.7 Paramètres
- Sections : Apparence, Lecture, Téléchargements, Extensions, Réseau, Données & Confidentialité, À propos

## 4. Adaptation Desktop

- Sidebar de navigation persistante (Bibliothèque / Recherche / Extensions / Téléchargements / Paramètres)
- Raccourcis clavier : `←/→` navigation page, `Espace` page suivante, `Ctrl+F` recherche, `Esc` quitter le lecteur plein écran
- Redimensionnement de fenêtre fluide avec relayout adaptatif (breakpoints : compact < 600dp, medium < 1024dp, expanded ≥ 1024dp)
- Support souris : molette pour scroll webtoon, clic droit pour menu contextuel sur une série

## 5. Accessibilité

- Toutes les icônes interactives possèdent un `contentDescription`/label
- Contraste minimum WCAG AA sur le texte
- Taille de police du chrome UI ajustable indépendamment du zoom de lecture
- Navigation clavier complète sur desktop (focus visible sur chaque élément interactif)

## 6. États Vides et Erreurs

| Contexte | Message | Action proposée |
|---|---|---|
| Bibliothèque vide | "Votre bibliothèque est vide" | Bouton "Rechercher une série" |
| Aucune extension installée | "Installez une extension pour découvrir du contenu" | Bouton "Parcourir le dépôt" |
| Échec réseau pendant recherche | "Certaines sources n'ont pas répondu" | Liste des sources en échec + retry individuel |
| Téléchargement échoué | "Échec du téléchargement du chapitre X" | Retry / Ignorer |

## 7. Document Suivant

➡️ `04_Reader.md` — Spécification détaillée du moteur de lecture.
