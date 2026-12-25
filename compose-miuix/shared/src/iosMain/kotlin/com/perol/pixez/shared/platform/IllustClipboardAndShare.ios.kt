package com.perol.pixez.shared.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
internal fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
    }
}

internal fun findTopIosViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val keyWindow = scenes
        .mapNotNull { it as? UIWindowScene }
        .flatMap { it.windows }
        .mapNotNull { it as? UIWindow }
        .firstOrNull { it.isKeyWindow() }
        ?: UIApplication.sharedApplication.keyWindow
    var top = keyWindow?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}

actual class IllustClipboard actual constructor() {
    actual fun copy(text: String) {
        UIPasteboard.generalPasteboard.string = text
    }

    actual fun copyImage(imageBytes: ByteArray) {
        val image = UIImage.imageWithData(imageBytes.toNSData()) ?: return
        UIPasteboard.generalPasteboard.image = image
    }

    actual fun getText(): String? = UIPasteboard.generalPasteboard.string
}

actual class IllustShare actual constructor() {
    actual fun share(text: String, subject: String?) {
        dispatch_async(dispatch_get_main_queue()) {
            val controller = findTopIosViewController() ?: return@dispatch_async
            val activityVC = UIActivityViewController(
                activityItems = listOf(text),
                applicationActivities = null,
            )
            activityVC.popoverPresentationController?.sourceView = controller.view
            controller.presentViewController(activityVC, animated = true, completion = null)
        }
    }
}
