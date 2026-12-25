package com.perol.pixez.shared.platform

import platform.Foundation.NSRecursiveLock

actual class PlatformLock actual constructor() {
    @PublishedApi
    internal val nativeLock = NSRecursiveLock()
}

actual inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T {
    lock.nativeLock.lock()
    try {
        return block()
    } finally {
        lock.nativeLock.unlock()
    }
}
