package com.perol.pixez.shared.platform

actual class PlatformLock actual constructor()

actual inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T =
    synchronized(lock, block)
