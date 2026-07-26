package dev.kingverse.core.network

/**
 * Parseur minimal de robots.txt (06_Extensions.md §5 : *"l'implémentation host... respecte
 * robots.txt"*) — ne gère que le groupe `User-agent: *`, pas de règles par bot nommé.
 * Suffisant pour honorer l'intention générale du fichier sans la complexité d'un parseur
 * conforme à la RFC pour un simple client d'extension.
 *
 * Règle appliquée : la règle (Allow/Disallow) au préfixe le plus long qui matche le chemin
 * l'emporte (comportement standard documenté par Google/RFC 9309), une entrée `Disallow:`
 * vide signifiant "tout autorisé".
 */
internal class RobotsRules private constructor(private val rules: List<Rule>) {

    fun isAllowed(path: String): Boolean {
        val bestMatch = rules
            .filter { rule -> path.startsWith(rule.pathPrefix) }
            .maxByOrNull { rule -> rule.pathPrefix.length }
        return bestMatch?.allowed ?: true
    }

    private data class Rule(val pathPrefix: String, val allowed: Boolean)

    companion object {
        fun parse(content: String): RobotsRules {
            val rules = mutableListOf<Rule>()
            var inWildcardGroup = false
            for (rawLine in content.lineSequence()) {
                val line = rawLine.substringBefore('#').trim()
                if (line.isEmpty()) continue
                val separatorIndex = line.indexOf(':')
                if (separatorIndex <= 0) continue
                val key = line.substring(0, separatorIndex).trim().lowercase()
                val value = line.substring(separatorIndex + 1).trim()

                when (key) {
                    "user-agent" -> inWildcardGroup = value == "*"
                    "disallow" -> if (inWildcardGroup && value.isNotEmpty()) rules += Rule(value, allowed = false)
                    "allow" -> if (inWildcardGroup && value.isNotEmpty()) rules += Rule(value, allowed = true)
                }
            }
            return RobotsRules(rules)
        }
    }
}
