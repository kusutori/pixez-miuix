package com.perol.pixez.shared

import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.perol.pixez.shared.data.local.IosDriverFactory
import com.perol.pixez.shared.data.settings.IosSettingsFactory
import com.perol.pixez.shared.navigation.DeepLinkParser
import com.perol.pixez.shared.platform.IllustClipboard
import com.perol.pixez.shared.platform.writeIosCrashLog
import com.perol.pixez.shared.ui.navigation.RootComponent
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi

object PixEzIosBridge {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val lifecycle = LifecycleRegistry()
    private var lastHandledClipboardText: String? = null
    private var crashHookInstalled = false

    val dependencies: AppDependencies by lazy {
        installCrashHookIfNeeded()
        AppDependencies(
            driverFactory = IosDriverFactory(),
            settingsFactory = IosSettingsFactory(),
        ).also { deps ->
            deps.warmupAsync(appScope)
        }
    }

    val rootComponent: RootComponent by lazy {
        lifecycle.resume()
        RootComponent(
            componentContext = DefaultComponentContext(lifecycle),
            settingsRepository = dependencies.settingsRepository,
        )
    }

    @OptIn(ExperimentalNativeApi::class)
    private fun installCrashHookIfNeeded() {
        if (crashHookInstalled) return
        crashHookInstalled = true
        runCatching {
            val previous = kotlin.native.getUnhandledExceptionHook()
            kotlin.native.setUnhandledExceptionHook { throwable ->
                writeIosCrashLog(throwable)
                previous?.invoke(throwable)
            }
        }
    }

    fun handleIncomingUrl(url: String) {
        val text = url.trim()
        if (text.isEmpty()) return
        try {
            DeepLinkParser.dispatchText(
                raw = text,
                rootComponent = rootComponent,
                onOAuthCode = { code ->
                    appScope.launch {
                        try {
                            Napier.i("iOS 收到 OAuth 回调 code，开始登录")
                            dependencies.accountRepository.loginWithCode(code)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Napier.e("iOS OAuth 回调登录失败", e)
                        }
                    }
                },
            )
        } catch (e: Throwable) {
            Napier.w("iOS 解析外部 URL 失败", e)
        }
    }

    fun onEnterForeground() {
        appScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { IllustClipboard().getText()?.trim() }.getOrNull()
            }
            if (!text.isNullOrBlank() && text != lastHandledClipboardText && DeepLinkParser.looksLikeLink(text)) {
                lastHandledClipboardText = text
                runCatching {
                    DeepLinkParser.dispatchTextFromClipboard(
                        raw = text,
                        rootComponent = rootComponent,
                        onConfirmOAuthCode = rootComponent::requestClipboardOAuthConfirmation,
                    )
                }.onFailure { Napier.w("iOS 解析剪贴板链接失败", it) }
            }
        }
    }
}

fun MainViewController(): UIViewController = ComposeUIViewController {
    App(
        dependencies = PixEzIosBridge.dependencies,
        rootComponent = PixEzIosBridge.rootComponent,
    )
}
