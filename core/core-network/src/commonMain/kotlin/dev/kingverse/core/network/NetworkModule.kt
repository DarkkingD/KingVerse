package dev.kingverse.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import org.koin.dsl.module

/**
 * Module Koin de `core-network`. Le [HttpClient] Ktor est un singleton pour toute la durée
 * de vie du process (connexions réutilisées) — jamais recréé par requête.
 */
val networkModule = module {
    single {
        HttpClient {
            expectSuccess = false
            install(HttpTimeout) {
                requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
                connectTimeoutMillis = REQUEST_TIMEOUT_MILLIS
            }
        }
    }
    single { ExtensionHttpClient(get()) }
}

private const val REQUEST_TIMEOUT_MILLIS = 8_000L
