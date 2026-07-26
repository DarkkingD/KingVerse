package dev.kingverse.darkking1.utils

import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Les sites de scan français affichent presque toujours des dates relatives
 * ("il y a 2 jours", "hier", "5 minutes") plutôt que des timestamps. Ce parseur
 * best-effort couvre les formats les plus courants — à étendre au cas par cas
 * selon ce que renvoie réellement chaque site (voir TODO dans chaque source).
 */
object DateParser {

    private val relativeRegex = Regex(
        """il y a\s+(\d+)\s*(seconde|minute|heure|jour|semaine|mois|an)s?""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Retourne un epoch millis approximatif, ou null si le format n'est pas reconnu
     * (dans ce cas, l'appelant peut simplement laisser publishedAtEpochMillis = null).
     */
    fun parseFrenchRelative(text: String): Long? {
        val normalized = text.trim().lowercase()

        if (normalized == "aujourd'hui" || normalized == "aujourd’hui") {
            return LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        }
        if (normalized == "hier") {
            return LocalDate.now(ZoneOffset.UTC).minusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        }

        val match = relativeRegex.find(normalized) ?: return null
        val amount = match.groupValues[1].toLongOrNull() ?: return null
        val unit = match.groupValues[2]

        val nowMillis = System.currentTimeMillis()
        val unitMillis = when (unit) {
            "seconde" -> 1_000L
            "minute" -> 60_000L
            "heure" -> 3_600_000L
            "jour" -> 86_400_000L
            "semaine" -> 7 * 86_400_000L
            "mois" -> 30L * 86_400_000L
            "an" -> 365L * 86_400_000L
            else -> return null
        }
        return nowMillis - (amount * unitMillis)
    }
}
