package dev.kingverse.darkking1.utils

/**
 * Petits utilitaires partagés par toutes les sources de darkking1.
 * Rien ici ne dépend de extension-sdk : uniquement du Kotlin pur, réutilisable
 * tel quel dans n'importe quelle des classes de sources/.
 */
object HttpUtils {

    /**
     * Construit une query string à partir d'une map, en encodant chaque valeur.
     * Exemple : buildQuery(mapOf("q" to "one piece", "page" to "2"))
     *  -> "q=one+piece&page=2"
     */
    fun buildQuery(params: Map<String, String>): String =
        params.entries.joinToString("&") { (key, value) ->
            "${encode(key)}=${encode(value)}"
        }

    fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8")

    /**
     * Résout une URL potentiellement relative (ex. "/uploads/cover.jpg") par rapport
     * à un domaine de base. Beaucoup de thèmes WordPress (Madara, etc.) renvoient des
     * chemins relatifs pour les images de couverture.
     */
    fun resolve(baseUrl: String, maybeRelative: String): String {
        if (maybeRelative.startsWith("http://") || maybeRelative.startsWith("https://")) {
            return maybeRelative
        }
        val base = baseUrl.trimEnd('/')
        val path = maybeRelative.trimStart('/')
        return "$base/$path"
    }

    /**
     * Transforme un titre en slug (souvent utilisé par les sites Madara/WordPress
     * pour construire une URL de série, ex. "One Piece" -> "one-piece").
     */
    fun slugify(title: String): String =
        title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
}
