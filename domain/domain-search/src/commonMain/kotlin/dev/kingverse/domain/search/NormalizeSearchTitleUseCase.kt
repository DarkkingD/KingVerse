package dev.kingverse.domain.search

/**
 * Normalise un titre pour le regroupement des doublons probables entre sources
 * (01_PRD.md US-A1). Règle : minuscules, accents retirés, ponctuation supprimée,
 * espaces multiples réduits à un seul, bords coupés — deux titres qui ne diffèrent que
 * par la casse, les accents ou la ponctuation sont donc considérés identiques.
 *
 * Implémentation en JVM pur (`java.text.Normalizer`), sans `expect`/`actual` : ce
 * projet ne cible que des plateformes JVM (Android + Desktop), comme déjà noté pour
 * `PackageSignatureVerifier` dans `data-extension`.
 */
class NormalizeSearchTitleUseCase {
    operator fun invoke(title: String): String {
        val decomposed = java.text.Normalizer.normalize(title, java.text.Normalizer.Form.NFD)
        val withoutDiacritics = DIACRITIC_MARK_REGEX.replace(decomposed, "")
        val alphanumericOnly = NON_ALPHANUMERIC_REGEX.replace(withoutDiacritics, " ")
        return WHITESPACE_REGEX.replace(alphanumericOnly, " ").trim().lowercase()
    }

    private companion object {
        val DIACRITIC_MARK_REGEX = Regex("\\p{Mn}+")
        val NON_ALPHANUMERIC_REGEX = Regex("[^\\p{L}\\p{N}]+")
        val WHITESPACE_REGEX = Regex("\\s+")
    }
}
