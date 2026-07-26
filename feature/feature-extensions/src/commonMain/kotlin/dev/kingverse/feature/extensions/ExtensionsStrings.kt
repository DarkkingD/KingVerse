package dev.kingverse.feature.extensions

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized
import dev.kingverse.domain.extension.ExtensionStatus

/** Chaînes de l'écran Extensions (i18n, 01_PRD.md §5) — voir le KDoc de [dev.kingverse.core.common.Localized]. */
object ExtensionsStrings {
    val title = Localized("Extensions", "Extensions")
    val fromFile = Localized("Depuis un fichier", "From a file")
    val catalog = Localized("Catalogue", "Catalog")
    val installed = Localized("Installées", "Installed")
    val ok = Localized("OK", "OK")
    val install = Localized("Installer", "Install")

    fun versionApi(language: AppLanguage, version: String, apiVersion: Int): String = when (language) {
        AppLanguage.FR -> "v$version · API $apiVersion"
        AppLanguage.EN -> "v$version · API $apiVersion"
    }

    fun versionApiStatus(language: AppLanguage, version: String, apiVersion: Int, status: ExtensionStatus): String =
        "${versionApi(language, version, apiVersion)} · ${statusLabel(language, status)}"

    fun permissions(language: AppLanguage, names: String): String = when (language) {
        AppLanguage.FR -> "Permissions : $names"
        AppLanguage.EN -> "Permissions: $names"
    }

    fun statusLabel(language: AppLanguage, status: ExtensionStatus): String = when (status) {
        ExtensionStatus.ACTIVE -> Localized("Active", "Active")
        ExtensionStatus.DISABLED -> Localized("Désactivée", "Disabled")
        ExtensionStatus.ERROR -> Localized("Erreur", "Error")
    }(language)
}
