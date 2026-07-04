# 04 — Reader Engine

## 1. Objectifs du Module

Le Reader Engine est le cœur de l'expérience KingVerse. Il doit garantir une lecture fluide (60fps), un préchargement intelligent minimisant les temps d'attente, et une gestion mémoire robuste face à des images haute résolution (jusqu'à 4000px de hauteur pour certains webtoons).

## 2. Modes de Lecture

### 2.1 Mode Page (Manga)
- Navigation horizontale par swipe ou clic/clavier
- Sens de lecture configurable : Gauche→Droite (comics occidentaux) ou Droite→Gauche (manga japonais)
- Mode page double automatique en paysage/desktop large, avec détection d'orientation de la première page (cover) pour éviter un décalage de pagination
- Zoom pinch-to-zoom avec pan, réinitialisé au changement de page

### 2.2 Mode Webtoon (Scroll Continu)
- Rendu de toutes les pages d'un chapitre comme un flux vertical continu
- Découpage virtuel des images très longues en tuiles (tiling) pour éviter les limites de taille de texture GPU (max 4096px sur de nombreux appareils Android)
- Transition inter-chapitres transparente (le chapitre suivant se charge en fin de scroll sans interruption explicite, configurable)

## 3. Architecture du Moteur

```
ReaderViewModel
     │
     ├─ PageLoader (gère le cycle de vie des pages visibles + voisines)
     │     ├─ MemoryCache (LRU, bitmaps décodés)
     │     ├─ DiskCache (pages déjà téléchargées/temporaires)
     │     └─ SourceFetcher (récupération via extension si non local)
     │
     ├─ PreloadStrategy (fenêtre glissante de préchargement)
     │
     └─ ProgressTracker (sauvegarde position toutes les N secondes / changements de page)
```

## 4. Stratégie de Préchargement

- Fenêtre de préchargement par défaut : 2 pages en avant, 1 page en arrière (configurable 1-5)
- Priorité de chargement : page courante > pages suivantes > pages précédentes
- Annulation immédiate des requêtes hors-fenêtre lors d'un changement rapide de position (éviter de saturer la bande passante/CPU lors d'un scroll rapide)
- En mode webtoon, le préchargement est basé sur la position de scroll prédite (vélocité) plutôt que sur un nombre fixe de pages, pour anticiper les scrolls rapides

## 5. Gestion Mémoire des Images

- Décodage avec sous-échantillonnage (`inSampleSize` équivalent) adapté à la résolution d'écran réelle : jamais de décodage en pleine résolution si l'affichage est plus petit
- Cache mémoire LRU avec budget dynamique : 1/8 de la RAM disponible (plafonné à 256 Mo sur mobile, 512 Mo sur desktop)
- Libération immédiate des bitmaps hors de la fenêtre de préchargement (pas de fuite mémoire sur de longs chapitres de 200+ pages)
- Format de décodage préférant les formats économes (WebP/AVIF si fournis par la source) avec fallback JPEG/PNG

## 6. Cache Disque

- Cache disque séparé du système de téléchargement permanent (`05_Downloads.md`) : un cache temporaire LRU (taille configurable, défaut 500 Mo) pour les pages consultées en streaming (non téléchargées explicitement)
- Politique d'éviction : LRU avec exemption des chapitres marqués "favoris temporaires" pendant la session de lecture active

## 7. Suivi de Progression

```kotlin
data class ReadingProgress(
    val chapterId: String,
    val pageIndex: Int,
    val scrollOffsetRatio: Float?, // pour le mode webtoon
    val timestamp: Instant
)
```

- Sauvegarde locale immédiate (DB) à chaque changement de page significatif, débattue (debounce 500ms) pour éviter l'écriture excessive en scroll continu
- Reprise automatique à la position exacte (y compris l'offset de scroll en webtoon, pas seulement le numéro de page)
- Marquage automatique "lu" lorsque la dernière page d'un chapitre est atteinte à plus de 90% de hauteur visible

## 8. Personnalisation de Lecture

| Réglage | Options |
|---|---|
| Sens de lecture | LTR / RTL / Vertical (webtoon) |
| Mode d'affichage | Ajusté largeur / Ajusté hauteur / Original |
| Double page | Auto / Toujours / Jamais |
| Espacement webtoon | Aucun / Petit / Standard |
| Filtre couleur | Aucun / Sépia / Niveaux de gris / Luminosité réduite |
| Sens de tap | Zones configurables (gauche=précédent, droite=suivant, ou inversé) |

## 9. Cas Limites (Edge Cases)

- **Page corrompue/non téléchargeable** : affichage d'un placeholder avec bouton retry individuel, sans bloquer la lecture des pages suivantes
- **Chapitre avec 0 page retournée par la source** : message d'erreur explicite + log technique pour diagnostic extension
- **Changement d'orientation pendant la lecture** : préservation exacte de la position de lecture (recalcul de l'offset proportionnel, pas absolu)
- **Mémoire critique (low memory callback OS)** : vidage agressif du cache mémoire hors page courante, sans interruption visible si possible
- **Chapitre très long (300+ pages webtoon)** : pagination virtuelle de la liste (lazy list), jamais de chargement de la liste complète des pages en mémoire UI d'un coup

## 10. Performance Cible

- Temps d'affichage de la première page d'un chapitre déjà en cache : < 100ms
- Scroll webtoon : 60fps maintenu avec au plus 4 pages décodées simultanément en mémoire
- Pas de "jank" (frame drop) perceptible lors du préchargement en arrière-plan (priorité thread basse pour le préchargement vs thread UI)

## 11. Document Suivant

➡️ `05_Downloads.md` — Système de téléchargement offline.
