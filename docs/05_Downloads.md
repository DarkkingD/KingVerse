# 05 — Système de Téléchargements

## 1. Objectifs

Permettre une lecture 100% hors-ligne fiable, avec une file d'attente robuste face aux interruptions réseau, redémarrages d'application, et contraintes de stockage.

## 2. Modèle de Données

```kotlin
data class DownloadTask(
    val id: String,
    val chapterId: String,
    val mangaId: String,
    val sourceId: String,
    val status: DownloadStatus,
    val priority: Int,
    val totalPages: Int,
    val downloadedPages: Int,
    val createdAt: Instant,
    val lastError: DownloadError? = null
)

enum class DownloadStatus { QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, CANCELLED }
```

## 3. Architecture

```
DownloadManager (singleton, scope applicatif)
     │
     ├─ DownloadQueue (priorité + ordre FIFO par défaut)
     ├─ DownloadWorker(s) (parallélisme configurable, défaut = 2 chapitres simultanés)
     ├─ PageDownloader (par worker, télécharge les pages d'un chapitre séquentiellement ou en lot de N)
     └─ StorageManager (écriture disque, vérification d'intégrité, nommage)
```

- Implémentation Android : `WorkManager` pour la persistance et la résilience aux redémarrages/Doze mode
- Implémentation Desktop : scope de coroutines applicatif avec persistance d'état en DB (reprise manuelle au redémarrage de l'app)

## 4. Cycle de Vie d'un Téléchargement

1. **Ajout à la file** : l'utilisateur sélectionne un ou plusieurs chapitres → création de `DownloadTask` en statut `QUEUED`, persistée immédiatement en DB (résilience crash)
2. **Exécution** : un worker disponible prend la tâche de plus haute priorité → statut `RUNNING`
3. **Téléchargement des pages** : récupération des URLs de pages via l'extension source, téléchargement séquentiel avec retry automatique (3 tentatives, backoff exponentiel) par page
4. **Vérification d'intégrité** : taille de fichier > 0, format image valide (vérification des magic bytes)
5. **Finalisation** : statut `COMPLETED`, mise à jour de la bibliothèque locale (chapitre marqué "disponible hors-ligne")

## 5. Gestion de la File d'Attente

- Réordonnancement manuel (drag & drop dans l'UI) → mise à jour du champ `priority`
- Pause individuelle ou globale (toutes les tâches `RUNNING`/`QUEUED` → `PAUSED`)
- Annulation avec nettoyage des fichiers partiels déjà écrits sur disque
- Reprise après échec : reprise au niveau de la page, pas du chapitre entier (pas de re-téléchargement des pages déjà validées)

## 6. Contraintes Réseau

| Contrainte | Comportement |
|---|---|
| Wifi uniquement (option utilisateur) | Tâches mises en `PAUSED` automatiquement si perte du wifi, reprise à la reconnexion |
| Limite de bande passante (option) | Throttling configurable (Ko/s) appliqué au niveau `PageDownloader` |
| Perte de connexion totale | Tâche en cours passe en `FAILED` avec `DownloadError.NETWORK`, retry automatique différé (backoff) |

## 7. Gestion du Stockage

- Structure de fichiers : `storage/manga/{sourceId}/{mangaId}/{chapterId}/{pageIndex}.{ext}`
- Vérification d'espace disque disponible avant démarrage d'une tâche (seuil minimum configurable, défaut 200 Mo de marge)
- Nettoyage automatique configurable :
  - Par ancienneté (chapitres lus + téléchargés depuis > X jours)
  - Par espace (limite totale de stockage allouée à KingVerse, éviction LRU des chapitres les plus anciens lus)
- Export/déplacement du dossier de stockage vers un emplacement personnalisé (utile sur desktop pour disques externes)

## 8. Téléchargement Automatique

- Option "télécharger automatiquement les nouveaux chapitres" par série suivie
- Déclenché après détection de mise à jour (voir `US-B3` dans le PRD), ajout automatique à la file avec priorité basse par défaut

## 9. Cas Limites

- **Source ayant changé/supprimé un chapitre entre la mise en file et l'exécution** : statut `FAILED` avec `DownloadError.SOURCE_UNAVAILABLE`, notification non bloquante
- **Extension désinstallée pendant un téléchargement en cours** : annulation immédiate des tâches associées à cette source, conservation des chapitres déjà complétés
- **Conflit de noms de fichiers / caractères invalides dans les titres** : normalisation systématique des noms de dossiers (slug ASCII + hash court pour garantir l'unicité)
- **Redémarrage de l'app pendant un téléchargement** : au redémarrage, toute tâche `RUNNING` orpheline repasse en `QUEUED` (jamais reprise automatiquement en `RUNNING` sans vérification d'intégrité des pages déjà écrites)

## 10. Performance Cible

- Démarrage d'un téléchargement (de la sélection au premier octet écrit) < 1s
- Débit limité uniquement par la source/réseau, pas par le moteur (pas de sérialisation/désérialisation superflue)
- Aucune dégradation de la fluidité du lecteur ou de l'UI pendant des téléchargements actifs en arrière-plan (priorité thread basse)

## 11. Document Suivant

➡️ `06_Extensions.md` — Système d'extensions et sandboxing.
