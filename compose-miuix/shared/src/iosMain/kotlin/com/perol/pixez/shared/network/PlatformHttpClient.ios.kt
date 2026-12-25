package com.perol.pixez.shared.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.darwin.Darwin

actual fun createPlatformHttpClient(
    modeProvider: (isOauthHost: Boolean) -> String?,
    followRedirects: Boolean,
    block: HttpClientConfig<*>.() -> Unit,
): HttpClient = HttpClient(Darwin) {
    this.followRedirects = followRedirects
    engine {
        configureRequest {
            setAllowsCellularAccess(true)
        }
        configureSession {
            HTTPMaximumConnectionsPerHost = HttpEngineDefaults.HTTP_DISPATCHER_MAX_REQUESTS_PER_HOST.toLong()
        }
    }
    block()
}
