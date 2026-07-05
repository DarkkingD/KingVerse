# 07 — Database (Persistance Locale)

## 1. Choix Technologique

**SQLDelight** est retenu pour la persistance locale, en remplacement de Room, pour les raisons suivantes :
- Support natif multiplateforme (Android, JVM Desktop) avec un seul schéma SQL source de vérité
- Génération de code typé à la compilation à partir de fichiers `.sq`
- Exposition native de `Flow<List<T>>` pour l'intégration réactive avec l'UI (Compose)
- Contrôle total et lisible du SQL généré (utile pour l'optimisation de requêtes complexes de bibliothèque)

## 2. Schéma de Données (Vue d'Ensemble)

```
manga ──< manga_chapter ──< chapter_page (métadonnées, pas les images elles-mêmes)
  │
  ├──< library_entry (1:1, présence = "dans la bibliothèque")
  ├──< manga_tag (n:n via manga_tag_cross_ref)
  └──< reading_progress (1:1 par chapitre via manga_chapter)

collection ──< collection_manga_cross_ref >── manga

download_task ──> manga_chapter (référence)

source (extension) ──< manga (référence d'origine)
```

## 3. Définitions des Tables Principales

### 3.1 `manga`
```sql
CREATE TABLE manga (
    id TEXT NOT NULL PRIMARY KEY,
    source_id TEXT NOT NULL,
    remote_id TEXT NOT NULL,
    title TEXT NOT NULL,
    cover_url TEXT,
    cover_local_path TEXT,
    description TEXT,
    status TEXT NOT NULL, -- ONGOING, COMPLETED, HIATUS, UNKNOWN
    last_metadata_sync INTEGER NOT NULL,
    UNIQUE(source_id, remote_id)
);
```

### 3.2 `manga_chapter`
```sql
CREATE TABLE manga_chapter (
    id TEXT NOT NULL PRIMARY KEY,
    manga_id TEXT NOT NULL REFERENCES manga(id) ON DELETE CASCADE,
    chapter_number REAL NOT NULL,
    title TEXT,
    published_at INTEGER,
    is_downloaded INTEGER NOT NULL DEFAULT 0,
    is_read INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_chapter_manga ON manga_chapter(manga_id);
```

### 3.3 `library_entry`
```sql
CREATE TABLE library_entry (
    manga_id TEXT NOT NULL PRIMARY KEY REFERENCES manga(id) ON DELETE CASCADE,
    added_at INTEGER NOT NULL,
    notify_new_chapters INTEGER NOT NULL DEFAULT 1,
    auto_download INTEGER NOT NULL DEFAULT 0
);
```

### 3.4 `reading_progress`
```sql
CREATE TABLE reading_progress (
    chapter_id TEXT NOT NULL PRIMARY KEY REFERENCES manga_chapter(id) ON DELETE CASCADE,
    page_index INTEGER NOT NULL,
    scroll_offset_ratio REAL,
    updated_at INTEGER NOT NULL
);
```

### 3.5 `collection` / `collection_manga_cross_ref`
```sql
CREATE TABLE collection (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE collection_manga_cross_ref (
    collection_id TEXT NOT NULL REFERENCES collection(id) ON DELETE CASCADE,
    manga_id TEXT NOT NULL REFERENCES manga(id) ON DELETE CASCADE,
    PRIMARY KEY (collection_id, manga_id)
);
```

### 3.6 `manga_tag` / `manga_tag_cross_ref`
```sql
CREATE TABLE manga_tag (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE manga_tag_cross_ref (
    manga_id TEXT NOT NULL REFERENCES manga(id) ON DELETE CASCADE,
    tag_id TEXT NOT NULL REFERENCES manga_tag(id) ON DELETE CASCADE,
    PRIMARY KEY (manga_id, tag_id)
);
```

### 3.7 `download_task`
```sql
CREATE TABLE download_task (
    id TEXT NOT NULL PRIMARY KEY,
    chapter_id TEXT NOT NULL REFERENCES manga_chapter(id) ON DELETE CASCADE,
    status TEXT NOT NULL,
    priority INTEGER NOT NULL DEFAULT 0,
    total_pages INTEGER NOT NULL DEFAULT 0,
    downloaded_pages INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL,
    last_error TEXT
);
```

### 3.8 `source` (registre des extensions installées)
```sql
CREATE TABLE source (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    version TEXT NOT NULL,
    api_version INTEGER NOT NULL,
    status TEXT NOT NULL -- ACTIVE, DISABLED, ERROR
);
```

### 3.9 `reader_settings`
```sql
CREATE TABLE reader_settings (
    id TEXT NOT NULL PRIMARY KEY,           -- toujours 'default' tant qu'il n'existe
    mode TEXT NOT NULL,                     -- pas de profils multiples (04_Reader.md §8)
    direction TEXT NOT NULL,
    fit_mode TEXT NOT NULL,
    double_page TEXT NOT NULL,
    webtoon_spacing_dp INTEGER NOT NULL,
    color_filter TEXT NOT NULL,
    preload_ahead INTEGER NOT NULL,
    preload_behind INTEGER NOT NULL
);
```
Une ligne par défaut (`id = 'default'`) est insérée à la création de la table, aussi
bien pour une nouvelle installation (`ReaderSettings.sq`) que pour une mise à jour
(`migrations/1.sqm`) — `selectDefault` ne doit jamais retourner aucune ligne.

## 4. Requêtes Réactives Typiques

```sql
-- library_entries.sq
observeLibrary:
SELECT manga.*, library_entry.added_at
FROM manga
JOIN library_entry ON manga.id = library_entry.manga_id
ORDER BY library_entry.added_at DESC;
```

Exposée côté Kotlin sous forme de `Flow<List<MangaWithLibraryInfo>>`, consommée directement par le ViewModel sans mapping manuel intermédiaire complexe (mapper généré).

## 5. Stratégie de Migration

- Fichiers de migration `.sqm` numérotés séquentiellement, gérés nativement par SQLDelight
- Règle stricte : aucune migration destructive sans étape de sauvegarde préalable des données utilisateur critiques (bibliothèque, progression de lecture)
- Tests de migration automatisés : chaque version de schéma est testée en CI par application séquentielle de toutes les migrations depuis la v1 du schéma

**Cas réel appliqué** : `migrations/1.sqm` (v1 → v2) ajoute la table `reader_settings`
(§3.9), introduite après la sortie initiale de l'app. Sans ce fichier, toute
installation existante conservait son schéma v1 et échouait avec `SQLiteException:
no such table: reader_settings` au premier accès à l'écran Paramètres — corrigé en
ajoutant le fichier de migration plutôt qu'en modifiant seulement le `.sq` (qui ne
s'applique qu'aux nouvelles installations, jamais aux mises à niveau d'une base déjà
créée).

## 6. Séparation Métadonnées vs Fichiers Binaires

- La base de données ne stocke **jamais** d'image binaire : uniquement des chemins de fichiers locaux (`cover_local_path`) et métadonnées
- Les images (couvertures, pages téléchargées) résident dans le système de fichiers, structuré comme défini dans `05_Downloads.md` §7

## 7. Performance et Indexation

- Index sur toutes les clés étrangères fréquemment filtrées (`manga_id`, `chapter_id`)
- Index composite `(source_id, remote_id)` pour la déduplication lors de l'ajout d'une série déjà connue
- Requêtes de bibliothèque paginées (LIMIT/OFFSET ou keyset pagination pour les très grandes bibliothèques > 1000 séries)

## 8. Sauvegarde et Export

- Export complet de la base (bibliothèque, progression, collections, tags) au format JSON portable, indépendant du schéma SQL interne
- Import avec stratégie de fusion (merge) ou remplacement, au choix de l'utilisateur, avec résolution de conflits basée sur `updated_at`

## 9. Document Suivant

➡️ `08_Sync.md` — Architecture de synchronisation cloud (préparation).
