package com.perol.pixez.shared.platform

expect object PlatformDownloadKeeper {
    fun acquire(taskId: Long)
    fun release(taskId: Long)
}
