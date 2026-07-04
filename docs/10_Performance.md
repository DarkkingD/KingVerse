# 10 — Performance

## 1. Philosophie

Toute optimisation doit être justifiée par une métrique mesurée, jamais par une supposition. KingVerse établit une suite de benchmarks reproductibles dès les premières itérations de développement (voir `11_Testing.md` §6).

## 2. KPIs de Performance Cibles

| Métrique | Cible | Méthode de mesure |
|---|---|---|
| Démarrage à froid (mobile) | < 800 ms | Macrobenchmark Android (temps jusqu'au premier frame utile) |
| Démarrage à froid (desktop) | < 500 ms | Mesure JVM startup + premier rendu Compose |
| Affichage première page (cache chaud) | < 100 ms | Instrumentation `PageLoader` |
| Affichage première page (réseau) | < 1.5 s (réseau correct) | Instrumentation bout-en-bout |
| Scroll webtoon | 60 fps stable | Frame timing Compose (`JankStats` Android) |
| Recherche multi-sources (10 extensions) | Premiers résultats < 1.5 s | Mesure temps jusqu'au premier résultat affiché |
| Empreinte mémoire lecteur (pic) | < 256 Mo mobile / < 512 Mo desktop | Profiling mémoire dédié |
| Build CI complet | < 90 s | Temps pipeline CI |

## 3. Stratégies par Domaine

### 3.1 Démarrage de l'Application
- Initialisation Koin paresseuse (modules chargés à la demande par feature, pas tout au démarrage)
- Pas de lecture DB bloquante sur le thread principal au lancement (premier écran affiché avec état "loading" réactif)
- Lazy loading des extensions : le registre des extensions se charge en arrière-plan, l'UI bibliothèque n'attend pas leur disponibilité pour s'afficher

### 3.2 Lecteur (voir aussi `04_Reader.md`)
- Décodage d'image hors du thread principal systématique
- Réutilisation de buffers bitmap (pool) plutôt qu'allocation/désallocation répétée pour limiter la pression GC
- Limitation stricte du nombre de recompositions Compose par frame (clés stables, `remember` ciblé, éviter les lambdas recréées inutilement dans les listes de pages)

### 3.3 Recherche Multi-Sources
- Parallélisation totale des appels aux extensions (un coroutine par source, agrégées via `Flow` combiné)
- Timeout individuel par source n'affectant jamais le délai global d'affichage des résultats déjà reçus (streaming progressif des résultats dans l'UI)
- Cache de résultats de recherche à court terme (TTL configurable, défaut 10 minutes) pour éviter de re-solliciter les sources sur une requête identique répétée

### 3.4 Base de Données
- Requêtes indexées (voir `07_Database.md` §7)
- Pagination systématique des listes longues (bibliothèque, historique) — jamais de `SELECT *` sans limite sur une table pouvant dépasser quelques centaines de lignes
- Transactions groupées pour les opérations en lot (ex : marquer 50 chapitres comme lus = une seule transaction, pas 50 écritures séparées)

### 3.5 Réseau
- Connexions HTTP réutilisées (pooling Ktor), compression activée par défaut
- Déduplication des requêtes identiques émises simultanément (ex : deux écrans demandant la même couverture en parallèle ne déclenchent qu'un seul appel réseau)

## 4. Gestion du Cycle de Vie et des Ressources

- Annulation systématique des coroutines liées à un écran lors de sa destruction (`viewModelScope`/scope équivalent desktop)
- Libération explicite des ressources lourdes (bitmaps, connexions) dans des blocs `try/finally` ou via `Closeable`

## 5. Outils de Mesure et Profilage

- Android : Macrobenchmark, Perfetto, Android Studio Profiler
- Desktop : JFR (Java Flight Recorder), profiler JVM standard
- Tests de charge synthétiques sur le Reader Engine (génération de chapitres factices de tailles variées en environnement de test, voir `11_Testing.md`)

## 6. Budget de Performance par Fonctionnalité

Chaque nouvelle fonctionnalité majeure doit, avant fusion (merge), documenter son impact estimé sur :
- Le temps de démarrage (si elle s'initialise au lancement)
- L'empreinte mémoire (si elle charge des données en mémoire de façon persistante)
- Le nombre de requêtes réseau ou DB ajoutées par interaction utilisateur courante

## 7. Document Suivant

➡️ `11_Testing.md` — Stratégie de tests.
