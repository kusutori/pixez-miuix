package com.perol.pixez.shared.platform

import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

actual object WebViewJsNameEvaluator : JsNameEvaluator {

    actual override suspend fun eval(illustJson: String, script: String, index: Int, mime: String): String? {
        val context = BrowserLauncherContext.applicationContext ?: return null
        val invocation = JsEvalEngine.buildInvocation(script, illustJson, index, mime)
        return withContext(Dispatchers.Main.immediate) {
            var webView: WebView? = null
            try {
                withTimeoutOrNull(JsEvalEngine.EVAL_TIMEOUT_MS) {
                    suspendCancellableCoroutine<String?> { continuation ->
                        val view = WebView(context)
                        webView = view
                        view.settings.javaScriptEnabled = true
                        view.evaluateJavascript(invocation) { raw ->
                            if (continuation.isActive) {
                                continuation.resume(JsEvalEngine.decodeEvaluateJavascriptResult(raw))
                            }
                        }
                    }
                }
            } finally {
                runCatching { webView?.destroy() }
            }
        }
    }
}

