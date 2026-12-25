package com.perol.pixez.shared.platform

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

internal fun iosDocumentsDirectory(): Path {
    val urls = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
    val pathStr = (urls.firstOrNull() as? NSURL)?.path
    return pathStr?.toPath() ?: FileSystem.SYSTEM_TEMPORARY_DIRECTORY
}

internal fun iosCachesDirectory(): Path {
    val urls = NSFileManager.defaultManager.URLsForDirectory(NSCachesDirectory, NSUserDomainMask)
    val pathStr = (urls.firstOrNull() as? NSURL)?.path
    return pathStr?.toPath() ?: FileSystem.SYSTEM_TEMPORARY_DIRECTORY
}

actual fun getAppCacheDirectory(): Path = iosCachesDirectory()

actual fun getDefaultPictureDirectory(): String = (iosDocumentsDirectory() / "PixEz").toString()

actual val isDebugBuild: Boolean = false
