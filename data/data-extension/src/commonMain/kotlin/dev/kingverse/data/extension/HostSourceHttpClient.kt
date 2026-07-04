package dev.kingverse.data.extension

import dev.kingverse.extensionsdk.HttpResponse
import dev.kingverse.extensionsdk.SourceHttpClient

/**
 * Implémentation host du [SourceHttpClient] (06_Extensions.md §5).
 * Applique le rate-limiting et le permission gating avant tout appel ; une extension ne
 * peut jamais contourner ces garanties puisqu'elle ne reçoit qu'une instance de cette
 * façade, jamais d'accès réseau direct.
 *
 * Le fetch réel est délégué à [delegate] (Ktor en Phase 2, voir `core-network`) ; en
 * Phase 1, seule [ReferenceContentSource] consomme cette façade et le fait via des
 * fixtures locales, donc [delegate] peut rester une implémentation triviale.
 */
class HostSourceHttpClient(
    private val extensionId: String,
    private val permissionGate: PermissionGate,
    private val rateLimiter: RateLimiter,
    private val nowProvider: () -> Long,
    private val delegate: suspend (url: String, headers: Map<String, String>) -> HttpResponse,
) : SourceHttpClient {

    override suspend fun get(url: String, headers: Map<String, String>): HttpResponse {
        permissionGate.check(extensionId, dev.kingverse.extensionsdk.Permission.NETWORK)

        if (!rateLimiter.tryAcquire(nowProvider())) {
            return HttpResponse(statusCode = RATE_LIMITED_STATUS, body = "", headers = emptyMap())
        }

        return delegate(url, headers)
    }

    private companion object {
        const val RATE_LIMITED_STATUS = 429
    }
}
