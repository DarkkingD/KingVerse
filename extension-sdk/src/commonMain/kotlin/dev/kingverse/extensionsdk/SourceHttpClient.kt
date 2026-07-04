package dev.kingverse.extensionsdk

/** Réponse HTTP minimale exposée à une extension — jamais le client HTTP brut lui-même. */
data class HttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap(),
)

/**
 * Façade réseau contrôlée (06_Extensions.md §5). Seul point d'accès réseau autorisé pour
 * une extension déclarant la permission [Permission.NETWORK] — jamais d'accès socket direct.
 * L'implémentation host applique journalisation, rate-limiting par source et respect de
 * `robots.txt` ; une extension ne peut jamais contourner ces garanties.
 */
interface SourceHttpClient {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResponse
}
