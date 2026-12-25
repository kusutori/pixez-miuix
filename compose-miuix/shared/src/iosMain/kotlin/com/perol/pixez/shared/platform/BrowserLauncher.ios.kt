package com.perol.pixez.shared.platform

import io.github.aakira.napier.Napier
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual fun openBrowser(url: String) {
    if (!isBrowserUrlAllowed(url)) {
        Napier.w("openBrowser 拒绝非白名单 scheme: ${url.take(64)}")
        return
    }
    val nsUrl = NSURL.URLWithString(url) ?: run {
        Napier.e("无法解析 URL: $url")
        return
    }
    dispatch_async(dispatch_get_main_queue()) {
        UIApplication.sharedApplication.openURL(
            url = nsUrl,
            options = emptyMap<Any?, Any>(),
            completionHandler = null,
        )
    }
}

actual fun openDefaultAppSettings() {
    val nsUrl = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
    dispatch_async(dispatch_get_main_queue()) {
        UIApplication.sharedApplication.openURL(
            url = nsUrl,
            options = emptyMap<Any?, Any>(),
            completionHandler = null,
        )
    }
}
