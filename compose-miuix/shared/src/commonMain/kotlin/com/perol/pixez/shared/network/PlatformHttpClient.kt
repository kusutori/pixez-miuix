package com.perol.pixez.shared.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig

/**
 * 创建平台网络引擎 HttpClient：
 * - Android: OkHttp + DoH 熔断连接池。
 * - iOS: Darwin (NSURLSession)，直接复用系统网络与代理配置。
 */
expect fun createPlatformHttpClient(
    modeProvider: (isOauthHost: Boolean) -> String? = { null },
    followRedirects: Boolean = true,
    block: HttpClientConfig<*>.() -> Unit = {},
): HttpClient
