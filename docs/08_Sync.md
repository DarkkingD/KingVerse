# 08 — Sync Layer (Préparation Architecturale)

## 1. Statut

La synchronisation cloud multi-appareils est **hors périmètre fonctionnel de la v1** (voir `01_PRD.md` §6), mais l'architecture est conçue dès maintenant pour l'accueillir sans réécriture majeure, conformément au principe d'évolutivité énoncé dans `00_Vision.md`.

## 2. Objectif Futur

Permettre à un utilisateur de retrouver sa bibliothèque, sa progression de lecture, ses collections et ses tags sur plusieurs appareils (mobile + desktop), avec résolution de conflits en cas de modification hors-ligne simultanée.

## 3. Principe d'Abstraction

Aucune couche métier (`domain-*`) ne dépend directement d'un backend cloud. Une interface neutre est définie dès la v1 :

```kotlin
interface SyncProvider {
    suspend fun push(changes: List<SyncableChange>): SyncResult
    suspend fun pull(since: Instant): List<SyncableChange>
    val isConfigured: Boolean
}
```

- En v1, une implémentation `NoOpSyncProvider` est injectée par défaut (aucune opération réseau, retourne immédiatement un résultat vide).
- Cette abstraction garantit que l'introduction future d'un vrai backend (auto-hébergé ou service tiers) ne nécessite que l'ajout d'une nouvelle implémentation, sans modification du `domain` ni de l'UI.

## 4. Modèle de Changement Synchronisable

```kotlin
data class SyncableChange(
    val entityType: SyncEntityType, // LIBRARY_ENTRY, READING_PROGRESS, COLLECTION, TAG
    val entityId: String,
    val payload: String, // JSON sérialisé de l'entité
    val updatedAt: Instant,
    val deviceId: String
)
```

## 5. Stratégie de Résolution de Conflits (Conception Future)

- **Last-Write-Wins** par défaut sur `updatedAt`, suffisant pour la majorité des champs (progression de lecture, statut lu/non lu)
- **Fusion ensembliste** pour les collections et tags (union des ajouts, jamais de suppression silencieuse d'un élément ajouté sur un autre appareil sans confirmation)
- Horloge logique (compteur de version par entité) envisagée en complément du timestamp pour fiabiliser l'ordre en cas de désynchronisation d'horloge système entre appareils

## 6. Options de Backend Envisagées (Non Décidées)

| Option | Avantages | Inconvénients |
|---|---|---|
| Backend auto-hébergeable open-source | Respect vie privée, aligné avec l'esprit du projet | Charge de maintenance pour l'équipe |
| Service cloud tiers (ex : backend-as-a-service) | Rapidité de mise en œuvre | Dépendance externe, coûts récurrents |
| Sync pair-à-pair (local network / WebDAV) | Aucune dépendance serveur centrale | UX plus complexe, pas de sync à distance réelle |

Cette décision sera tranchée dans une phase ultérieure de la roadmap (voir `13_Roadmap.md`), après validation de l'adoption de la v1.

## 7. Sécurité Anticipée

- Chiffrement de bout en bout envisagé pour les données synchronisées (la bibliothèque d'un utilisateur peut révéler des préférences personnelles sensibles)
- Authentification déléguée (OAuth) plutôt que gestion de mots de passe propriétaire, pour limiter la surface de responsabilité sécurité du projet

## 8. Impact sur le Schéma de Données Actuel

Pour faciliter la synchronisation future sans migration douloureuse, le schéma défini dans `07_Database.md` inclut déjà :
- Des identifiants `TEXT` (UUID) plutôt que des entiers auto-incrémentés (évite les collisions d'ID entre appareils)
- Des colonnes `updated_at`/`added_at` sur les entités synchronisables potentielles

## 9. Document Suivant

➡️ `09_Security.md` — Sécurité applicative et sandboxing.
