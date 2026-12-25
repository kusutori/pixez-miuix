package com.perol.pixez.shared.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig

actual fun createPlatformHttpClient(
    modeProvider: (isOauthHost: Boolean) -> String?,
    followRedirects: Boolean,
    block: HttpClientConfig<*>.() -> Unit,
): HttpClient = createJvmHttpClient(
    hasProxyProvider = { false },
    modeProvider = modeProvider,
    followRedirects = followRedirects,
    block = block,
)
