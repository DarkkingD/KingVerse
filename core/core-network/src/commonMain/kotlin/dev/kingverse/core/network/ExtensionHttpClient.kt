package dev.kingverse.core.network

import dev.kingverse.extensionsdk.HttpResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Seule implémentation réseau réelle de `SourceHttpClient` (façade exposée aux extensions,
 * voir `HostSourceHttpClient` dans data-extension — permission gating et rate-limiting déjà
 * appliqués en amont par cette dernière, avant que [fetch] ne soit jamais atteint).
 *
 * Deux garanties tenues ici :
 * 1. [fetch] ne lève jamais d'exception — une panne réseau (DNS, timeout, connexion
 *    refusée) devient `HttpResponse(statusCode = 0)` plutôt qu'une exception nonremontée,
 *    car `SourceHttpClient.get()` n'a pas vocation à pouvoir faire échouer tout le
 *    `ContentSource` appelant (ex. `ReferenceContentSource`, qui ignore volontairement la
 *    réponse de son propre appel de validation du sandbox).
 * 2. Respect de robots.txt par host (mis en cache en mémoire pour la durée de vie du
 *    process) avant toute requête — un chemin interdit renvoie `HttpResponse(403)` sans
 *    jamais atteindre le réseau.
 */
class ExtensionHttpClient(private val engineClient: HttpClient) {

    private val robotsCache = mutableMapOf<String, RobotsRules?>()
    private val robotsMutex = Mutex()

    suspend fun fetch(url: String, headers: Map<String, String>): HttpResponse {
        val parsed = runCatching { Url(url) }.getOrNull()
            ?: return HttpResponse(statusCode = NO_RESPONSE_STATUS, body = "")

        if (!isAllowedByRobots(parsed)) {
            return HttpResponse(
                statusCode = BLOCKED_BY_ROBOTS_STATUS,
                body = "Requête bloquée par le robots.txt de ${parsed.host}",
            )
        }

        return try {
            val response = engineClient.get(url) {
                headers.forEach { (key, value) -> header(key, value) }
                header("User-Agent", USER_AGENT)
            }
            HttpResponse(
                statusCode = response.status.value,
                body = response.bodyAsText(),
                headers = response.headers.entries().associate { (key, values) -> key to values.joinToString(",") },
            )
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            HttpResponse(statusCode = NO_RESPONSE_STATUS, body = "")
        }
    }

    private suspend fun isAllowedByRobots(url: Url): Boolean {
        val origin = "${url.protocol.name}://${url.host}:${url.port}"
        val rules = robotsMutex.withLock {
            robotsCache.getOrPut(origin) { fetchRobotsRules(origin) }
        }
        return rules?.isAllowed(url.encodedPath) ?: true
    }

    private suspend fun fetchRobotsRules(origin: String): RobotsRules? = try {
        val response = engineClient.get("$origin/robots.txt") { header("User-Agent", USER_AGENT) }
        if (response.status.value in HTTP_OK_RANGE) RobotsRules.parse(response.bodyAsText()) else null
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        null
    }

    private companion object {
        const val NO_RESPONSE_STATUS = 0
        const val BLOCKED_BY_ROBOTS_STATUS = 403
        const val USER_AGENT = "KingVerseBot/1.0 (+https://kingverse.dev; extension client)"
        val HTTP_OK_RANGE = 200..299
    }
}
