package com.perol.pixez.shared.platform

internal actual suspend fun scanUpdateDirectory(): List<UpdateFileEntry> = emptyList()

internal actual suspend fun downloadUpdateFile(
    downloadUrl: String,
    fileName: String,
    onProgress: (downloaded: Long, total: Long) -> Unit,
): Result<String> = Result.failure(UnsupportedOperationException("iOS 不支持应用内下载安装包"))

actual fun sha256HexOfFile(path: String): String? = null

actual fun deleteUpdateFile(path: String): Boolean = false

internal actual fun updateDownloadForegroundStart() = Unit

internal actual fun updateDownloadForegroundProgress(downloaded: Long, total: Long) = Unit

internal actual fun updateDownloadForegroundStop() = Unit
