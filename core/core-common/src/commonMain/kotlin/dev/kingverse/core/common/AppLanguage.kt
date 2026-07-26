package dev.kingverse.core.common

/**
 * Langue d'affichage de l'interface (i18n, 01_PRD.md §5 : "Architecture i18n dès la v1
 * ... FR/EN au lancement"). Vit dans `core-common` (pas `core-ui` ni `domain-reader`)
 * pour rester atteignable à la fois par [dev.kingverse.domain.reader.ReadingSettings]
 * (qui la persiste, même pragmatisme que `AppThemeMode`) et par les modules `feature-*`
 * (qui l'utilisent pour choisir la bonne chaîne localisée), sans créer de dépendance
 * croisée entre ces deux couches.
 */
enum class AppLanguage { FR, EN }
