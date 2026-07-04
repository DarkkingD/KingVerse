# 09 — Security (Sécurité Applicative)

## 1. Modèle de Menace

KingVerse traite **toute extension tierce comme du code non fiable par défaut**, même si elle provient du dépôt officiel. Le modèle de menace principal n'est pas un attaquant externe au réseau, mais un plugin mal conçu ou malveillant tentant de :
- Accéder à des données hors de son périmètre (autres extensions, fichiers système)
- Épuiser les ressources de l'appareil (CPU, mémoire, réseau)
- Exfiltrer des données utilisateur sans consentement
- Provoquer un crash applicatif persistant (déni de service local)

## 2. Surface d'Attaque Identifiée

| Surface | Risque | Mitigation |
|---|---|---|
| Système d'extensions | Code tiers exécuté dans le process hôte | Sandbox (classloader/process), permission gating — voir `06_Extensions.md` |
| Réseau (Ktor) | MITM, certificats invalides | Certificate pinning optionnel, TLS strict, validation des certificats par défaut |
| Stockage local | Accès non autorisé aux fichiers téléchargés par une autre app | Stockage dans répertoire privé de l'application (scoped storage Android) |
| Parsing HTML/JSON (Jsoup, sérialisation) | Contenu malformé déclenchant des exceptions ou des comportements inattendus | Parsing strict avec gestion d'exception systématique, jamais de `eval`/exécution de code dynamique provenant d'une réponse réseau |
| Dépôt d'extensions tiers ajouté par l'utilisateur | Distribution de plugin malveillant | Avertissement explicite, vérification de signature obligatoire avant chargement |

## 3. Principes de Sécurité par Conception

1. **Moindre privilège** : une extension n'obtient que les permissions explicitement déclarées et acceptées par l'utilisateur.
2. **Fail-safe par défaut** : en cas de doute (permission ambiguë, erreur de validation), l'accès est refusé, jamais autorisé silencieusement.
3. **Aucune exécution de code dynamique non vérifié** : pas de chargement de bytecode téléchargé à la volée sans vérification de signature, pas d'interprétation de scripts arbitraires (JS embarqué, etc.) dans le contexte du host.
4. **Isolation des erreurs** : un crash dans une extension ne doit jamais propager au process principal de l'application (try/catch englobant systématique au niveau de l'`ExtensionGateway`).

## 4. Vérification de Signature des Extensions

- Chaque package d'extension est signé par son auteur (clé publique référencée dans le manifeste du dépôt)
- Le host vérifie la signature avant tout chargement ; un échec de vérification bloque l'installation avec message explicite
- Les mises à jour doivent être signées par la même clé que la version initialement installée (évite un remplacement malveillant via un dépôt compromis)

## 5. Réseau Sécurisé

- TLS obligatoire pour toutes les communications du `core-network` et du `SourceHttpClient` partagé avec les extensions ; les connexions non chiffrées sont rejetées par défaut (option avancée de contournement strictement opt-in, avec avertissement)
- Aucune clé API ou secret applicatif stocké en clair dans le code source (utilisation de mécanismes de configuration sécurisés par plateforme)
- Validation systématique des réponses réseau avant traitement (taille maximale de réponse, type de contenu attendu)

## 6. Confidentialité des Données Utilisateur

- Aucune télémétrie envoyée par défaut sans consentement explicite (opt-in clair, jamais opt-out caché)
- Les données de bibliothèque, historique et progression restent strictement locales en v1 (pas de cloud actif, voir `08_Sync.md`)
- Les extensions n'ont accès à aucune donnée de bibliothèque, d'historique ou de progression d'autres sources : leur périmètre est strictement limité à leurs propres appels réseau et à leur cache dédié

## 7. Gestion des Secrets et Configuration

- Aucune information d'authentification utilisateur (si un compte tiers est requis par une extension) n'est gérée par le core de KingVerse : chaque extension gère ses propres identifiants dans son espace de stockage isolé, jamais partagé
- Build CI/CD : secrets de signature d'application gérés via variables d'environnement chiffrées, jamais committés

## 8. Tests de Sécurité

- Tests automatisés vérifiant qu'une extension de test "malveillante" (fixture interne) ne peut pas :
  - Accéder au système de fichiers hors de son répertoire dédié
  - Effectuer un appel réseau hors du `SourceHttpClient`
  - Accéder par réflexion aux classes internes du host
- Audit manuel périodique du code des modules `data-extension` et `core-network` (zones critiques)

## 9. Réponse aux Incidents

- Mécanisme de "kill switch" : possibilité de désactiver à distance une extension du dépôt officiel identifiée comme malveillante après publication (liste de révocation consultée au démarrage, fail-open si le contrôle est indisponible pour ne pas bloquer l'usage offline)
- Procédure de divulgation responsable documentée pour les chercheurs en sécurité signalant une faille

## 10. Document Suivant

➡️ `10_Performance.md` — Exigences et stratégies de performance.
