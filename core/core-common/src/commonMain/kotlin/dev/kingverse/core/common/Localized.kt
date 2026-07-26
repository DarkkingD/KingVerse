package dev.kingverse.core.common

/**
 * Paire de chaînes FR/EN (i18n, 01_PRD.md §5). Volontairement minimal — pas de
 * pluralisation ni de format ICU, aucun des textes de l'app n'en a besoin aujourd'hui —
 * plutôt qu'un système de ressources typées complet (`Res.string.xxx`) qui exigerait de
 * reconfigurer la génération de ressources Compose sur chaque module `feature-*`.
 *
 * Chaque module `feature-*` déclare son propre objet `XxxStrings` regroupant ses
 * [Localized] (voir `LibraryStrings`, `ReaderStrings`, etc.) ; l'écran appelle
 * `XxxStrings.title(lang)` avec la langue courante lue depuis `LocalAppLanguage.current`
 * (`core-ui`).
 */
data class Localized(val fr: String, val en: String) {
    operator fun invoke(language: AppLanguage): String = when (language) {
        AppLanguage.FR -> fr
        AppLanguage.EN -> en
    }
}
