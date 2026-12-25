package com.perol.pixez.shared.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.JavaScriptCore.JSContext

actual object WebViewJsNameEvaluator : JsNameEvaluator {
    actual override suspend fun eval(
        illustJson: String,
        script: String,
        index: Int,
        mime: String,
    ): String? {
        val invocation = JsEvalEngine.buildInvocation(script, illustJson, index, mime)
        return withContext(Dispatchers.Default) {
            runCatching {
                val context = JSContext()
                val wrapped = "JSON.stringify($invocation)"
                val raw = context.evaluateScript(wrapped)?.toString()
                JsEvalEngine.decodeEvaluateJavascriptResult(raw)
            }.getOrNull()
        }
    }
}
